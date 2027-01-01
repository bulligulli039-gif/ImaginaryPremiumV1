package me.imaginary.premium;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class NPCManager {
    private final Map<UUID, NPC> npcs = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> behaviorTasks = new HashMap<>();
    private final Map<UUID, Location> woodTargets = new HashMap<>();
    private final AppearanceManager appearance;
    private final ImaginaryPremiumV1 plugin;

    public NPCManager(ImaginaryPremiumV1 plugin, AppearanceManager appearance) {
        this.plugin = plugin;
        this.appearance = appearance;
    }

    public boolean spawn(Player player, String mode) {
        remove(player);
        String name = plugin.getConfig().getString("npc.name", "CyberRider");
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, name);

        if (mode.equalsIgnoreCase("copy")) appearance.applyCopy(npc, player);
        else appearance.applyRandom(npc);

        Location spawnAt = player.getLocation().clone().add(
            plugin.getConfig().getDouble("npc.spawn-offset.x", 2),
            plugin.getConfig().getDouble("npc.spawn-offset.y", 0),
            plugin.getConfig().getDouble("npc.spawn-offset.z", 0)
        );
        if (!npc.spawn(spawnAt)) {
            npc.destroy();
            return false;
        }

        npcs.put(player.getUniqueId(), npc);
        startBehavior(player.getUniqueId(), npc);

        long hours = Math.max(1L, plugin.getConfig().getLong("npc.lifetime-hours", 12L));
        long lifetimeTicks = hours * 60L * 60L * 20L;
        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player owner = Bukkit.getPlayer(player.getUniqueId());
            if (owner != null) owner.sendMessage("§eYour CyberRider session has ended.");
            removeById(player.getUniqueId());
        }, lifetimeTicks);
        expiryTasks.put(player.getUniqueId(), expiry);
        return true;
    }

    private void startBehavior(UUID ownerId, NPC npc) {
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !owner.isOnline() || !npc.isSpawned()) {
                removeById(ownerId);
                return;
            }

            Location npcLocation = npc.getEntity().getLocation();
            Location ownerLocation = owner.getLocation();
            if (!npcLocation.getWorld().equals(ownerLocation.getWorld())) {
                npc.getNavigator().setTarget(ownerLocation);
                return;
            }

            // Face the owner so the NPC does not stare in one direction.
            Location eye = owner.getEyeLocation();
            Location current = npc.getEntity().getLocation();
            org.bukkit.util.Vector direction = eye.toVector().subtract(current.clone().add(0, 1.6, 0).toVector());
            if (direction.lengthSquared() > 0.001) {
                org.bukkit.util.Vector flat = direction.clone().setY(0).normalize();
                float yaw = (float) Math.toDegrees(Math.atan2(-flat.getX(), flat.getZ()));
                float pitch = (float) -Math.toDegrees(Math.atan2(direction.getY(), Math.sqrt(direction.getX()*direction.getX()+direction.getZ()*direction.getZ())));
                npc.getEntity().setRotation(yaw, pitch);
            }

            Location woodTarget = woodTargets.get(ownerId);
            if (woodTarget != null) {
                if (!woodTarget.getWorld().equals(npcLocation.getWorld())
                        || woodTarget.getBlock().getType().isAir()) {
                    woodTargets.remove(ownerId);
                    owner.sendMessage("§7CyberRider: Abhi aas-paas kaatne layak lakdi nahi mili.");
                } else if (npcLocation.distanceSquared(woodTarget) <= 4.0) {
                    Block block = woodTarget.getBlock();
                    if (isLog(block.getType())) {
                        block.breakNaturally();
                        owner.sendMessage("§aCyberRider ne ek log block kaat diya.");
                    }
                    woodTargets.remove(ownerId);
                    npc.getNavigator().cancelNavigation();
                } else if (!npc.getNavigator().isNavigating()) {
                    npc.getNavigator().setTarget(woodTarget);
                }
                return;
            }

            double distance = npcLocation.distanceSquared(ownerLocation);
            if (distance > 16 && !npc.getNavigator().isNavigating()) {
                npc.getNavigator().setTarget(ownerLocation);
            } else if (distance < 4 && !npc.getNavigator().isNavigating()
                    && ThreadLocalRandom.current().nextInt(5) == 0) {
                double dx = ThreadLocalRandom.current().nextDouble(-2.5, 2.5);
                double dz = ThreadLocalRandom.current().nextDouble(-2.5, 2.5);
                Location destination = ownerLocation.clone().add(dx, 0, dz);
                if (destination.getBlock().isPassable()
                        && destination.clone().add(0, 1, 0).getBlock().isPassable()) {
                    npc.getNavigator().setTarget(destination);
                }
            }
        }, 10L, 10L);
        behaviorTasks.put(ownerId, task);
    }

    public boolean startWoodcut(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        Location origin = owner.getLocation();
        Block nearest = null;
        double best = Double.MAX_VALUE;
        for (int x = -8; x <= 8; x++) {
            for (int y = -3; y <= 5; y++) {
                for (int z = -8; z <= 8; z++) {
                    Block block = origin.clone().add(x, y, z).getBlock();
                    if (!isLog(block.getType())) continue;
                    double distance = block.getLocation().distanceSquared(npc.getEntity().getLocation());
                    if (distance < best) {
                        best = distance;
                        nearest = block;
                    }
                }
            }
        }
        if (nearest == null) return false;
        woodTargets.put(owner.getUniqueId(), nearest.getLocation());
        npc.getNavigator().setTarget(nearest.getLocation());
        return true;
    }

    private boolean isLog(Material material) {
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD") || name.equals("CRIMSON_STEM")
            || name.equals("WARPED_STEM") || name.equals("BAMBOO_BLOCK");
    }

    public NPC getNPC(Player player) {
        return npcs.get(player.getUniqueId());
    }

    public void remove(Player player) {
        removeById(player.getUniqueId());
    }

    public void removeById(UUID ownerId) {
        BukkitTask expiry = expiryTasks.remove(ownerId);
        if (expiry != null) expiry.cancel();
        BukkitTask behavior = behaviorTasks.remove(ownerId);
        if (behavior != null) behavior.cancel();
        woodTargets.remove(ownerId);

        NPC npc = npcs.remove(ownerId);
        if (npc != null) {
            npc.getNavigator().cancelNavigation();
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
        }
    }

    public boolean hasNPC(Player player) {
        return npcs.containsKey(player.getUniqueId());
    }

    public void removeAll() {
        for (UUID id : npcs.keySet().toArray(new UUID[0])) removeById(id);
    }
}