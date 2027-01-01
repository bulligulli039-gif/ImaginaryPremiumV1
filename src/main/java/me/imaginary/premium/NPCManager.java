package me.imaginary.premium;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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
    private final AppearanceManager appearance;
    private final ImaginaryPremiumV1 plugin;

    public NPCManager(ImaginaryPremiumV1 plugin, AppearanceManager appearance) {
        this.plugin = plugin;
        this.appearance = appearance;
    }

    public boolean spawn(Player player, String mode) {
        remove(player);
        String name = NameGenerator.generate();
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, name);

        if (mode.equalsIgnoreCase("copy")) appearance.applyCopy(npc, player);
        else appearance.applyRandom(npc);

        Location spawnAt = player.getLocation().clone().add(2, 0, 0);
        if (!npc.spawn(spawnAt)) {
            npc.destroy();
            NameGenerator.release(name);
            return false;
        }

        npcs.put(player.getUniqueId(), npc);
        startBehavior(player.getUniqueId(), npc);

        long hours = Math.max(1L, plugin.getConfig().getLong("npc.lifetime-hours", 12L));
        long lifetimeTicks = hours * 60L * 60L * 20L;
        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player owner = Bukkit.getPlayer(player.getUniqueId());
            if (owner != null) owner.sendMessage("§eYour Imaginary NPC session has ended.");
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
            double distance = npcLocation.distanceSquared(owner.getLocation());
            if (distance > 100) {
                npc.getNavigator().setTarget(owner.getLocation());
                return;
            }

            // Short wandering steps near the owner; the next cycle recentres on the owner.
            if (!npc.getNavigator().isNavigating()
                    && ThreadLocalRandom.current().nextInt(4) == 0) {
                double dx = ThreadLocalRandom.current().nextDouble(-4.0, 4.0);
                double dz = ThreadLocalRandom.current().nextDouble(-4.0, 4.0);
                Location destination = owner.getLocation().clone().add(dx, 0, dz);
                if (destination.getBlock().isPassable()
                        && destination.clone().add(0, 1, 0).getBlock().isPassable()) {
                    npc.getNavigator().setTarget(destination);
                }
            }
        }, 20L, 40L);
        behaviorTasks.put(ownerId, task);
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

        NPC npc = npcs.remove(ownerId);
        if (npc != null) {
            String name = npc.getName();
            npc.getNavigator().cancelNavigation();
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
            NameGenerator.release(name);
        }
    }

    public boolean hasNPC(Player player) {
        return npcs.containsKey(player.getUniqueId());
    }

    public void removeAll() {
        for (UUID id : npcs.keySet().toArray(new UUID[0])) removeById(id);
    }
}
