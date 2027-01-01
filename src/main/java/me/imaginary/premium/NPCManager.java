package me.imaginary.premium;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NPCManager {
    private final Map<UUID, NPC> npcs = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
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

        boolean spawned = npc.spawn(player.getLocation().clone().add(2, 0, 0));
        if (!spawned) {
            npc.destroy();
            NameGenerator.release(name);
            return false;
        }

        npcs.put(player.getUniqueId(), npc);
        // Citizens navigator follows the assigned owner.
        npc.getNavigator().setTarget(player);

        long lifetimeTicks = Math.max(1L, plugin.getConfig().getLong("npc.lifetime-hours", 12L)) * 60L * 60L * 20L;
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player owner = Bukkit.getPlayer(player.getUniqueId());
            if (owner != null) owner.sendMessage("§eYour Imaginary NPC's 12-hour session has ended.");
            removeById(player.getUniqueId());
        }, lifetimeTicks);
        expiryTasks.put(player.getUniqueId(), task);
        return true;
    }

    public NPC getNPC(Player player) {
        return npcs.get(player.getUniqueId());
    }

    public void remove(Player player) {
        removeById(player.getUniqueId());
    }

    public void removeById(UUID ownerId) {
        BukkitTask task = expiryTasks.remove(ownerId);
        if (task != null) task.cancel();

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
        for (UUID ownerId : npcs.keySet().toArray(new UUID[0])) removeById(ownerId);
    }
}
