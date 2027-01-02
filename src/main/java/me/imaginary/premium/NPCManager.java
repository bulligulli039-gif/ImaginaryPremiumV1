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
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class NPCManager {
    private final Map<UUID, NPC> npcs = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> behaviorTasks = new HashMap<>();
    private final Map<UUID, Location> woodTargets = new HashMap<>();
    private final Set<UUID> stopped = new HashSet<>();
    private final AppearanceManager appearance;
    private final ImaginaryPremiumV1 plugin;

    public NPCManager(ImaginaryPremiumV1 plugin, AppearanceManager appearance) {
        this.plugin = plugin;
        this.appearance = appearance;
    }

    public boolean spawn(Player player, String mode) {
        remove(player);
        String generatedName = NameGenerator.generate();
        String format = plugin.getConfig().getString("npc.name-format", "{name}");
        String name = format.replace("{name}", generatedName)
            .replace("{player}", player.getName())
            .replace("{username}", player.getName());
        if (name.isBlank()) name = generatedName;
        if (name.length() > 16) name = name.substring(0, 16);
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, name);
        if (mode.equalsIgnoreCase("copy")) appearance.applyCopy(npc, player);
        else appearance.applyRandom(npc);
        Location spawnAt = player.getLocation().clone().add(
            plugin.getConfig().getDouble("npc.spawn-offset.x", 2),
            plugin.getConfig().getDouble("npc.spawn-offset.y", 0),
            plugin.getConfig().getDouble("npc.spawn-offset.z", 0));
        if (!npc.spawn(spawnAt)) { npc.destroy(); return false; }
        npcs.put(player.getUniqueId(), npc);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.getUniqueId().equals(player.getUniqueId())) viewer.hideEntity(plugin, npc.getEntity());
        }
        startBehavior(player.getUniqueId(), npc);
        long hours = Math.max(1L, plugin.getConfig().getLong("npc.lifetime-hours", 12L));
        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player owner = Bukkit.getPlayer(player.getUniqueId());
            if (owner != null) owner.sendMessage("§eYour NPC session has ended.");
            removeById(player.getUniqueId());
        }, hours * 60L * 60L * 20L);
        expiryTasks.put(player.getUniqueId(), expiry);
        return true;
    }

    private void startBehavior(UUID ownerId, NPC npc) {
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !owner.isOnline() || !npc.isSpawned()) {
                removeById(ownerId); return;
            }
            Location npcLocation = npc.getEntity().getLocation();
            Location ownerLocation = owner.getLocation();
            if (!npcLocation.getWorld().equals(ownerLocation.getWorld())) {
                if (!stopped.contains(ownerId)) npc.getNavigator().setTarget(ownerLocation);
                return;
            }
            faceOwner(npc, owner);
            Location woodTarget = woodTargets.get(ownerId);
            if (woodTarget != null) {
                if (!woodTarget.getWorld().equals(npcLocation.getWorld()) || woodTarget.getBlock().getType().isAir()) {
                    woodTargets.remove(ownerId);
                    owner.sendMessage("§7NPC: Abhi paas mein kaatne layak lakdi nahi mili.");
                } else if (npcLocation.distanceSquared(woodTarget) <= 4.0) {
                    Block block = woodTarget.getBlock();
                    if (isLog(block.getType())) {
                        block.breakNaturally();
                        owner.sendMessage("§aNPC ne ek log block kaat diya.");
                    }
                    woodTargets.remove(ownerId);
                    npc.getNavigator().cancelNavigation();
                } else if (!npc.getNavigator().isNavigating()) npc.getNavigator().setTarget(woodTarget);
                return;
            }
            if (stopped.contains(ownerId)) return;
            if (!plugin.getConfig().getBoolean("npc.autonomous.enabled", true)) return;
            double distance = npcLocation.distanceSquared(ownerLocation);
            double followDistance = plugin.getConfig().getDouble("npc.autonomous.follow-distance", 4.0);
            double wanderRadius = plugin.getConfig().getDouble("npc.autonomous.wander-radius", 5.0);
            if (distance > followDistance * followDistance && !npc.getNavigator().isNavigating()) {
                npc.getNavigator().setTarget(ownerLocation);
            } else if (distance < 4 && !npc.getNavigator().isNavigating()
                    && ThreadLocalRandom.current().nextInt(5) == 0) {
                Location destination = ownerLocation.clone().add(
                    ThreadLocalRandom.current().nextDouble(-wanderRadius, wanderRadius), 0,
                    ThreadLocalRandom.current().nextDouble(-wanderRadius, wanderRadius));
                if (destination.getBlock().isPassable() && destination.clone().add(0, 1, 0).getBlock().isPassable())
                    npc.getNavigator().setTarget(destination);
            }
        }, 10L, 10L);
        behaviorTasks.put(ownerId, task);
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
        woodTargets.remove(owner.getUniqueId());
        stopped.add(owner.getUniqueId());
        npc.getNavigator().cancelNavigation();
        return true;
    }

    public boolean follow(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        stopped.remove(owner.getUniqueId());
        woodTargets.remove(owner.getUniqueId());
        npc.getNavigator().setTarget(owner.getLocation());
        return true;
    }

    public boolean comeHere(Player owner) {
        return follow(owner);
    }

    public boolean lookAtOwner(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        faceOwner(npc, owner);
        return true;
    }

    public boolean startWoodcut(Player owner) {
        NPC npc = getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        stopped.remove(owner.getUniqueId());
        Location origin = owner.getLocation();
        Block nearest = null;
        double best = Double.MAX_VALUE;
        for (int x = -8; x <= 8; x++) for (int y = -3; y <= 5; y++) for (int z = -8; z <= 8; z++) {
            Block block = origin.clone().add(x, y, z).getBlock();
            if (!isLog(block.getType())) continue;
            double distance = block.getLocation().distanceSquared(npc.getEntity().getLocation());
            if (distance < best) { best = distance; nearest = block; }
        }
        if (nearest == null) return false;
        woodTargets.put(owner.getUniqueId(), nearest.getLocation());
        npc.getNavigator().setTarget(nearest.getLocation());
        return true;
    }

    private boolean isLog(Material material) {
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD")
            || name.equals("CRIMSON_STEM") || name.equals("WARPED_STEM") || name.equals("BAMBOO_BLOCK");
    }

    public void hideFrom(Player viewer) {
        for (Map.Entry<UUID, NPC> entry : npcs.entrySet()) {
            NPC npc = entry.getValue();
            if (!entry.getKey().equals(viewer.getUniqueId()) && npc.isSpawned()) {
                viewer.hideEntity(plugin, npc.getEntity());
            }
        }
    }

    public NPC getNPC(Player player) { return npcs.get(player.getUniqueId()); }
    public void remove(Player player) { removeById(player.getUniqueId()); }

    public void removeById(UUID ownerId) {
        BukkitTask expiry = expiryTasks.remove(ownerId);
        if (expiry != null) expiry.cancel();
        BukkitTask behavior = behaviorTasks.remove(ownerId);
        if (behavior != null) behavior.cancel();
        woodTargets.remove(ownerId);
        stopped.remove(ownerId);
        NPC npc = npcs.remove(ownerId);
        if (npc != null) {
            npc.getNavigator().cancelNavigation();
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
        }
    }

    public boolean hasNPC(Player player) { return npcs.containsKey(player.getUniqueId()); }
    public void removeAll() {
        for (UUID id : npcs.keySet().toArray(new UUID[0])) removeById(id);
    }
}
