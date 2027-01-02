package me.imaginary.premium;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class NPCManager {
    private final Map<UUID, NPC> npcs = new HashMap<>();
    private final Map<UUID, Inventory> npcInventories = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> behaviorTasks = new HashMap<>();
    private final Map<UUID, Location> woodTargets = new HashMap<>();
    private final Map<UUID, Location> mineTargets = new HashMap<>();
    private final Map<UUID, Location> farmTargets = new HashMap<>();
    private final Set<UUID> stopped = new HashSet<>();
    private final AppearanceManager appearance;
    private final ImaginaryPremiumV1 plugin;

    public NPCManager(ImaginaryPremiumV1 plugin, AppearanceManager appearance) {
        this.plugin = plugin;
        this.appearance = appearance;
    }

    public UUID ownerOf(NPC npc) {
        if (npc == null) return null;
        for (Map.Entry<UUID, NPC> entry : npcs.entrySet()) if (entry.getValue().equals(npc)) return entry.getKey();
        return null;
    }

    public boolean spawn(Player player, String mode) {
        remove(player);
        String generatedName = NameGenerator.generate();
        String format = plugin.getConfig().getString("npc.name-format", "{name}");
        String name = format.replace("{name}", generatedName).replace("{player}", player.getName()).replace("{username}", player.getName());
        if (name.isBlank()) name = generatedName;
        if (name.length() > 16) name = name.substring(0, 16);
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, name);
        if (mode.equalsIgnoreCase("copy")) appearance.applyCopy(npc, player);
        else appearance.applyRandom(npc);
        Location spawnAt = player.getLocation().clone().add(
            plugin.getConfig().getDouble("npc.spawn-offset.x", 2),
            plugin.getConfig().getDouble("npc.spawn-offset.y", 0),
            plugin.getConfig().getDouble("npc.spawn-offset.z", 0));
        if (!npc.spawn(spawnAt)) { npc.destroy(); NameGenerator.release(generatedName); return false; }
        npcs.put(player.getUniqueId(), npc);
        npcInventories.put(player.getUniqueId(), Bukkit.createInventory(null, 27, "§8" + name + "'s Inventory"));
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.getUniqueId().equals(player.getUniqueId())) viewer.hideEntity(plugin, npc.getEntity());
        }
        startBehavior(player.getUniqueId(), npc);
        long hours = Math.max(1L, plugin.getConfig().getLong("npc.lifetime-hours", 12L));
        expiryTasks.put(player.getUniqueId(), Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player owner = Bukkit.getPlayer(player.getUniqueId());
            if (owner != null) owner.sendMessage("§eYour NPC session has ended.");
            removeById(player.getUniqueId());
        }, hours * 60L * 60L * 20L));
        return true;
    }

    private void startBehavior(UUID ownerId, NPC npc) {
        // Use Citizens pathfinding for natural walking movement.
        double speed = Math.max(0.5, Math.min(2.0, plugin.getConfig().getDouble("npc.movement-speed", 1.0)));
        npc.getNavigator().getLocalParameters().speedModifier((float) speed);
        int[] autonomousTick = {0};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !owner.isOnline() || !npc.isSpawned()) { removeById(ownerId); return; }
            Location npcLocation = npc.getEntity().getLocation();
            Location ownerLocation = owner.getLocation();
            if (!npcLocation.getWorld().equals(ownerLocation.getWorld())) {
                npc.getNavigator().cancelNavigation();
                stopped.add(ownerId);
                return;
            }
            faceOwner(npc, owner);
            if (handleTarget(owner, npc, woodTargets, "wood")) return;
            if (handleTarget(owner, npc, mineTargets, "mine")) return;
            if (handleTarget(owner, npc, farmTargets, "farm")) return;
            if (stopped.contains(ownerId) || !plugin.getConfig().getBoolean("npc.autonomous.enabled", true)) return;
            if (++autonomousTick[0] % 4 == 0 && plugin.getConfig().getBoolean("npc.autonomous.defend-owner", true)) {
                if (defendOwner(owner)) return;
            }
            double distance = npcLocation.distanceSquared(ownerLocation);
            double followDistance = plugin.getConfig().getDouble("npc.autonomous.follow-distance", 4.0);
            double wanderRadius = plugin.getConfig().getDouble("npc.autonomous.wander-radius", 5.0);
            if (distance > followDistance * followDistance && !npc.getNavigator().isNavigating()) {
                npc.getNavigator().setTarget(ownerLocation);
            } else if (distance < 4 && !npc.getNavigator().isNavigating() && ThreadLocalRandom.current().nextInt(5) == 0) {
                Location destination = ownerLocation.clone().add(
                    ThreadLocalRandom.current().nextDouble(-wanderRadius, wanderRadius), 0,
                    ThreadLocalRandom.current().nextDouble(-wanderRadius, wanderRadius));
                if (destination.getBlock().isPassable() && destination.clone().add(0, 1, 0).getBlock().isPassable())
                    npc.getNavigator().setTarget(destination);
            }
        }, 10L, 10L);
        behaviorTasks.put(ownerId, task);
    }

    private boolean handleTarget(Player owner, NPC npc, Map<UUID, Location> targets, String kind) {
        Location target = targets.get(owner.getUniqueId());
        if (target == null) return false;
        if (!target.getWorld().equals(npc.getEntity().getWorld()) || target.getBlock().getType().isAir()) {
            targets.remove(owner.getUniqueId()); owner.sendMessage("§7NPC: Target ab available nahi hai."); return true;
        }
        if (npc.getEntity().getLocation().distanceSquared(target) > 4.0) {
            if (!npc.getNavigator().isNavigating()) npc.getNavigator().setTarget(target);
            return true;
        }
        Block block = target.getBlock();
        Inventory bag = npcInventories.computeIfAbsent(owner.getUniqueId(), id -> Bukkit.createInventory(null, 27, "§8" + npc.getName() + "'s Inventory"));
        ItemStack tool = kind.equals("mine") ? findPickaxe(bag) : kind.equals("wood") ? findAxe(bag) : new ItemStack(Material.AIR);
        if (kind.equals("mine") && tool.getType().isAir()) {
            targets.remove(owner.getUniqueId()); npc.getNavigator().cancelNavigation();
            owner.sendMessage("§cNPC inventory mein pickaxe rakho: /imaginary inventory"); return true;
        }
        if ((kind.equals("wood") && isLog(block.getType())) || (kind.equals("mine") && isOre(block.getType()))
                || (kind.equals("farm") && isCrop(block.getType()) && block.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge())) {
            Material crop = block.getType();
            java.util.Collection<ItemStack> drops = tool.getType().isAir() ? block.getDrops() : block.getDrops(tool);
            block.setType(Material.AIR);
            for (ItemStack drop : drops) {
                Map<Integer, ItemStack> overflow = bag.addItem(drop.clone());
                overflow.values().forEach(left -> owner.getWorld().dropItemNaturally(block.getLocation(), left));
            }
            if (kind.equals("farm")) {
                block.setType(crop);
                if (block.getBlockData() instanceof Ageable replanted) { replanted.setAge(0); block.setBlockData(replanted); }
            }
            owner.sendMessage("§a" + npc.getName() + " ne task complete kiya. Drops NPC inventory mein hain.");
        }
        targets.remove(owner.getUniqueId()); npc.getNavigator().cancelNavigation(); return true;
    }

    private void faceOwner(NPC npc, Player owner) {
        Location current = npc.getEntity().getLocation();
        Vector direction = owner.getEyeLocation().toVector().subtract(current.clone().add(0, 1.6, 0).toVector());
        double horizontal = Math.sqrt(direction.getX() * direction.getX() + direction.getZ() * direction.getZ());
        if (direction.lengthSquared() > 0.001) {
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.getX(), direction.getZ()));
            float pitch = (float) -Math.toDegrees(Math.atan2(direction.getY(), horizontal));
            npc.getEntity().setRotation(yaw, pitch);
        }
    }

    public boolean stop(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        clearTargets(owner.getUniqueId()); stopped.add(owner.getUniqueId()); npc.getNavigator().cancelNavigation(); return true;
    }
    public boolean follow(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        stopped.remove(owner.getUniqueId()); clearTargets(owner.getUniqueId()); npc.getNavigator().setTarget(owner.getLocation()); return true;
    }
    public boolean comeHere(Player owner) { return follow(owner); }
    public boolean lookAtOwner(Player owner) {
        NPC npc = getNPC(owner); if (npc == null || !npc.isSpawned()) return false; faceOwner(npc, owner); return true;
    }
    public boolean startWoodcut(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.woodcut.enabled", true)) return false;
        NPC npc = getNPC(owner); if (npc == null || !npc.isSpawned()) return false;
        return setTarget(owner, woodTargets, findNearest(owner.getLocation(), npc.getEntity().getLocation(), "wood"));
    }
    public boolean startMining(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.mining.enabled", true)) return false;
        NPC npc = getNPC(owner); if (npc == null || !npc.isSpawned()) return false;
        return setTarget(owner, mineTargets, findNearest(owner.getLocation(), npc.getEntity().getLocation(), "mine"));
    }
    public boolean startFarming(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.farming.enabled", true)) return false;
        NPC npc = getNPC(owner); if (npc == null || !npc.isSpawned()) return false;
        return setTarget(owner, farmTargets, findNearest(owner.getLocation(), npc.getEntity().getLocation(), "farm"));
    }
    private boolean setTarget(Player owner, Map<UUID, Location> map, Location target) {
        if (target == null) return false;
        clearTargets(owner.getUniqueId()); stopped.remove(owner.getUniqueId()); map.put(owner.getUniqueId(), target);
        getNPC(owner).getNavigator().setTarget(target); return true;
    }
    private Location findNearest(Location origin, Location from, String kind) {
        Location best = null; double bestDistance = Double.MAX_VALUE;
        String configKey = kind.equals("wood") ? "actions.woodcut.radius" : kind.equals("mine") ? "actions.mining.radius" : "actions.farming.radius";
        int radius = Math.max(1, Math.min(16, plugin.getConfig().getInt(configKey, 8)));
        for (int x=-radius;x<=radius;x++) for(int y=-3;y<=5;y++) for(int z=-radius;z<=radius;z++) {
            Block block = origin.clone().add(x,y,z).getBlock();
            boolean valid = kind.equals("wood") ? isLog(block.getType()) : kind.equals("mine") ? isOre(block.getType())
                : isCrop(block.getType()) && block.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge();
            if (!valid) continue;
            double distance = block.getLocation().distanceSquared(from);
            if (distance < bestDistance) { bestDistance = distance; best = block.getLocation(); }
        }
        return best;
    }
    private void clearTargets(UUID id) { woodTargets.remove(id); mineTargets.remove(id); farmTargets.remove(id); }
    private boolean isLog(Material m) { String n=m.name(); return n.endsWith("_LOG") || n.endsWith("_WOOD") || n.equals("CRIMSON_STEM") || n.equals("WARPED_STEM") || n.equals("BAMBOO_BLOCK"); }
    private boolean isOre(Material m) { String n=m.name(); return n.endsWith("_ORE") || n.equals("ANCIENT_DEBRIS"); }
    private boolean isCrop(Material m) { return m == Material.WHEAT || m == Material.CARROTS || m == Material.POTATOES || m == Material.BEETROOTS; }

    public boolean buildHouse(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.house.enabled", true)) return false;
        NPC npc = getNPC(owner); if (npc == null || !npc.isSpawned()) return false;
        Material plank = firstPlank(owner); if (plank == null || count(owner, plank) < 32) return false;
        Location base = npc.getEntity().getLocation().getBlock().getLocation();
        if (!base.getWorld().equals(owner.getWorld())) return false;
        for (int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) for(int y=0;y<=2;y++)
            if (!base.clone().add(x,y,z).getBlock().isPassable()) return false;
        consume(owner, plank, 32);
        for (int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            base.clone().add(x,-1,z).getBlock().setType(plank); base.clone().add(x,2,z).getBlock().setType(plank);
            if (x==-1 || x==1 || z==-1 || z==1) for(int y=0;y<=1;y++) {
                if (x==0 && z==-1) continue; base.clone().add(x,y,z).getBlock().setType(plank);
            }
        }
        owner.sendMessage("§a" + npc.getName() + " ne 3x3 wooden shelter banaya."); return true;
    }
    public boolean buildTrap(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.trap.enabled", true)) return false;
        NPC npc=getNPC(owner); if(npc==null || !npc.isSpawned() || count(owner, Material.COBWEB)<4) return false;
        org.bukkit.entity.LivingEntity target = npc.getEntity().getWorld().getNearbyEntities(npc.getEntity().getLocation(),6,3,6)
            .stream().filter(e -> e instanceof org.bukkit.entity.Monster).map(e -> (org.bukkit.entity.LivingEntity)e)
            .min(java.util.Comparator.comparingDouble(e -> e.getLocation().distanceSquared(npc.getEntity().getLocation()))).orElse(null);
        if(target==null) return false;
        Location at=target.getLocation().getBlock().getLocation(); int placed=0; int[][] offsets={{1,0},{-1,0},{0,1},{0,-1}};
        for(int[] o:offsets) { Block b=at.clone().add(o[0],0,o[1]).getBlock(); if(b.isEmpty() && placed<4) { b.setType(Material.COBWEB); placed++; } }
        if(placed==0) return false; consume(owner,Material.COBWEB,placed);
        owner.sendMessage("§a"+npc.getName()+" ne nearby hostile mob ke around cobweb trap lagaya."); return true;
    }
    public boolean craftBasic(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.crafting.enabled", true)) return false;
        NPC npc=getNPC(owner); if(npc==null || !npc.isSpawned()) return false;
        Material log=null; for(Material m:Material.values()) if(m.name().endsWith("_LOG") && count(owner,m)>=1){log=m;break;}
        if(log!=null) { consume(owner,log,1); Material output=Material.matchMaterial(log.name().substring(0,log.name().length()-4)+"_PLANKS");
            if(output==null) output=Material.OAK_PLANKS; give(owner,new ItemStack(output,4)); owner.sendMessage("§a"+npc.getName()+" ne 1 log se 4 planks banaye."); return true; }
        Material plank=firstPlank(owner);
        if(plank!=null && count(owner,plank)>=4) { consume(owner,plank,4); give(owner,new ItemStack(Material.CRAFTING_TABLE,1)); owner.sendMessage("§a"+npc.getName()+" ne crafting table craft ki."); return true; }
        if(plank!=null && count(owner,plank)>=2) { consume(owner,plank,2); give(owner,new ItemStack(Material.STICK,4)); owner.sendMessage("§a"+npc.getName()+" ne 4 sticks craft kiye."); return true; }
        return false;
    }
    public boolean defendOwner(Player owner) {
        if (!plugin.getConfig().getBoolean("actions.defense.enabled", true)) return false;
        NPC npc=getNPC(owner); if(npc==null || !npc.isSpawned()) return false;
        org.bukkit.entity.LivingEntity target=npc.getEntity().getWorld().getNearbyEntities(owner.getLocation(),8,4,8)
            .stream().filter(e -> e instanceof org.bukkit.entity.Monster).map(e -> (org.bukkit.entity.LivingEntity)e)
            .min(java.util.Comparator.comparingDouble(e -> e.getLocation().distanceSquared(owner.getLocation()))).orElse(null);
        if(target==null) return false; target.damage(3.0,npc.getEntity()); owner.sendMessage("§a"+npc.getName()+" ne nearby hostile mob par attack kiya."); return true;
    }
    public boolean openInventory(Player owner) {
        if (!hasNPC(owner)) return false;
        Inventory bag = npcInventories.computeIfAbsent(owner.getUniqueId(), id -> Bukkit.createInventory(null, 27, "§8NPC Inventory"));
        owner.openInventory(bag);
        return true;
    }
    private ItemStack findPickaxe(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) if (item != null && item.getType().name().endsWith("_PICKAXE")) return item;
        return new ItemStack(Material.AIR);
    }
    private ItemStack findAxe(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) if (item != null && item.getType().name().endsWith("_AXE")) return item;
        return new ItemStack(Material.AIR);
    }
    private Material firstPlank(Player p) { for(Material m:Material.values()) if(m.name().endsWith("_PLANKS") && count(p,m)>0) return m; return null; }
    private int count(Player p, Material m) { int total=0; for(ItemStack it:p.getInventory().getStorageContents()) if(it!=null && it.getType()==m) total+=it.getAmount(); return total; }
    private void consume(Player p, Material m, int amount) {
        for(int i=0;i<p.getInventory().getStorageContents().length && amount>0;i++) { ItemStack it=p.getInventory().getItem(i);
            if(it==null || it.getType()!=m) continue; int take=Math.min(amount,it.getAmount()); it.setAmount(it.getAmount()-take); amount-=take;
            if(it.getAmount()<=0) p.getInventory().setItem(i,null); }
    }
    private void give(Player p, ItemStack item) { p.getInventory().addItem(item).values().forEach(left->p.getWorld().dropItemNaturally(p.getLocation(),left)); }
    public void hideFrom(Player viewer) {
        for (Map.Entry<UUID,NPC> entry : npcs.entrySet()) { NPC npc=entry.getValue();
            if (!entry.getKey().equals(viewer.getUniqueId()) && npc.isSpawned()) viewer.hideEntity(plugin,npc.getEntity()); }
    }
    public NPC getNPC(Player player) { return npcs.get(player.getUniqueId()); }
    public void remove(Player player) { removeById(player.getUniqueId()); }
    public void removeById(UUID id) {
        BukkitTask expiry=expiryTasks.remove(id); if(expiry!=null) expiry.cancel();
        BukkitTask behavior=behaviorTasks.remove(id); if(behavior!=null) behavior.cancel();
        clearTargets(id); stopped.remove(id); npcInventories.remove(id); NPC npc=npcs.remove(id);
        if(npc!=null) { NameGenerator.release(npc.getName()); npc.getNavigator().cancelNavigation(); if(npc.isSpawned()) npc.despawn(); npc.destroy(); }
    }
    public boolean hasNPC(Player player) { return npcs.containsKey(player.getUniqueId()); }
    public void removeAll() { for(UUID id:npcs.keySet().toArray(new UUID[0])) removeById(id); }
}
