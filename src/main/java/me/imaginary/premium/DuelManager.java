package me.imaginary.premium;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One NPC-vs-player duel at a time per owner; target must explicitly accept. */
public final class DuelManager {
    private final ImaginaryPremiumV1 plugin;
    private final NPCManager npcs;
    private final Map<UUID, UUID> pendingByTarget = new HashMap<>();
    private final Map<UUID, UUID> activeByOwner = new HashMap<>();
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();

    public DuelManager(ImaginaryPremiumV1 plugin, NPCManager npcs) {
        this.plugin = plugin;
        this.npcs = npcs;
    }

    public boolean challenge(Player owner, String targetName) {
        if (!npcs.hasNPC(owner) || targetName == null || targetName.isBlank()) return false;
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || target.equals(owner) || target.getWorld() != owner.getWorld()) return false;
        if (activeByOwner.containsKey(owner.getUniqueId()) || pendingByTarget.containsValue(owner.getUniqueId())) return false;
        pendingByTarget.put(target.getUniqueId(), owner.getUniqueId());
        owner.sendMessage("§eDuel request sent to " + target.getName() + ".");
        target.sendMessage("§b" + owner.getName() + "'s NPC challenges you. Accept with §f/imaginary duel accept " + owner.getName() + "§b or decline.");
        return true;
    }

    public boolean accept(Player target, String ownerName) {
        Player owner = Bukkit.getPlayerExact(ownerName);
        if (owner == null || owner.equals(target)) return false;
        UUID challenger = pendingByTarget.get(target.getUniqueId());
        if (challenger == null || !challenger.equals(owner.getUniqueId()) || !npcs.hasNPC(owner)) return false;
        if (owner.getWorld() != target.getWorld()) return false;
        pendingByTarget.remove(target.getUniqueId());
        NPC npc = npcs.getNPC(owner);
        if (npc == null || !npc.isSpawned()) return false;
        activeByOwner.put(owner.getUniqueId(), target.getUniqueId());
        npc.setProtected(false);
        target.showEntity(plugin, npc.getEntity());
        npc.getNavigator().setTarget(target);
        owner.sendMessage("§a" + target.getName() + " accepted. Your NPC duel started!");
        target.sendMessage("§cDuel started against " + npc.getName() + ". Use /imaginary duel end to leave.");
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player currentTarget = Bukkit.getPlayer(target.getUniqueId());
            Player currentOwner = Bukkit.getPlayer(owner.getUniqueId());
            NPC currentNpc = npcs.getNPC(owner);
            if (currentTarget == null || currentOwner == null || currentNpc == null || !currentNpc.isSpawned()
                    || !currentTarget.getWorld().equals(currentNpc.getEntity().getWorld())
                    || currentTarget.getLocation().distanceSquared(currentNpc.getEntity().getLocation()) > 30 * 30) {
                end(owner.getUniqueId(), "Duel ended: player/NPC unavailable or too far.");
                return;
            }
            if (currentNpc.getEntity().getLocation().distanceSquared(currentTarget.getLocation()) <= 3.4 * 3.4) {
                currentTarget.damage(2.0, currentNpc.getEntity());
            } else if (!currentNpc.getNavigator().isNavigating()) {
                currentNpc.getNavigator().setTarget(currentTarget);
            }
        }, 20L, 20L);
        tasks.put(owner.getUniqueId(), task);
        return true;
    }

    public boolean decline(Player target) {
        UUID ownerId = pendingByTarget.remove(target.getUniqueId());
        if (ownerId == null) return false;
        Player owner = Bukkit.getPlayer(ownerId);
        if (owner != null) owner.sendMessage("§7" + target.getName() + " declined the duel.");
        target.sendMessage("§7Duel declined.");
        return true;
    }

    public boolean endFor(Player player) {
        UUID id = player.getUniqueId();
        if (activeByOwner.containsKey(id)) { end(id, "Duel ended."); return true; }
        for (Map.Entry<UUID, UUID> entry : activeByOwner.entrySet()) {
            if (entry.getValue().equals(id)) { end(entry.getKey(), "Duel ended by opponent."); return true; }
        }
        return decline(player);
    }

    public boolean canDamageNpc(NPC npc, Player attacker) {
        UUID ownerId = npcs.ownerOf(npc);
        return ownerId != null && attacker.getUniqueId().equals(activeByOwner.get(ownerId));
    }

    public boolean canDamagePlayer(NPC npc, Player victim) {
        UUID ownerId = npcs.ownerOf(npc);
        return ownerId != null && victim.getUniqueId().equals(activeByOwner.get(ownerId));
    }

    public void cancelForOwner(UUID ownerId) { end(ownerId, "Duel ended because NPC owner left."); }

    private void end(UUID ownerId, String message) {
        BukkitTask task = tasks.remove(ownerId);
        if (task != null) task.cancel();
        UUID targetId = activeByOwner.remove(ownerId);
        Player owner = Bukkit.getPlayer(ownerId);
        NPC npc = owner == null ? null : npcs.getNPC(owner);
        if (targetId != null) {
            Player target = Bukkit.getPlayer(targetId);
            if (target != null) {
                if (npc != null && npc.isSpawned()) target.hideEntity(plugin, npc.getEntity());
                target.sendMessage("§7" + message);
            }
        }
        if (owner != null) owner.sendMessage("§7" + message);
    }

    public void endAll() {
        for (UUID id : activeByOwner.keySet().toArray(new UUID[0])) end(id, "Duel ended: plugin shutting down.");
        pendingByTarget.clear();
    }
}
