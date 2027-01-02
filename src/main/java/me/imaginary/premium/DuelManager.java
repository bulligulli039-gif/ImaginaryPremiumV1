package me.imaginary.premium;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Consent-based duel invitations and session tracking. It never forces PvP damage. */
public final class DuelManager implements Listener {
    private final JavaPlugin plugin;
    private final Map<UUID, UUID> invitations = new HashMap<>();
    private final Map<UUID, UUID> duels = new HashMap<>();

    public DuelManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean invite(Player challenger, Player target) {
        if (challenger.equals(target) || duels.containsKey(challenger.getUniqueId())
                || duels.containsKey(target.getUniqueId())) return false;
        invitations.put(target.getUniqueId(), challenger.getUniqueId());
        challenger.sendMessage("§aDuel invitation sent to " + target.getName() + ".");
        target.sendMessage("§e" + challenger.getName()
                + " invited you to a duel. Use /imaginary duel accept or /imaginary duel deny.");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (challenger.getUniqueId().equals(invitations.get(target.getUniqueId()))) {
                invitations.remove(target.getUniqueId());
                if (challenger.isOnline()) challenger.sendMessage("§7Duel invitation expired.");
                if (target.isOnline()) target.sendMessage("§7Duel invitation expired.");
            }
        }, 20L * 60L);
        return true;
    }

    public boolean accept(Player target) {
        UUID challengerId = invitations.remove(target.getUniqueId());
        if (challengerId == null) return false;
        Player challenger = Bukkit.getPlayer(challengerId);
        if (challenger == null || !challenger.isOnline()
                || duels.containsKey(challengerId) || duels.containsKey(target.getUniqueId())) {
            target.sendMessage("§cThat duel invitation is no longer valid.");
            return false;
        }
        duels.put(challengerId, target.getUniqueId());
        duels.put(target.getUniqueId(), challengerId);
        challenger.sendMessage("§a" + target.getName() + " accepted. Duel session started.");
        target.sendMessage("§aDuel session started with " + challenger.getName() + ".");
        return true;
    }

    public boolean deny(Player target) {
        UUID challengerId = invitations.remove(target.getUniqueId());
        if (challengerId == null) return false;
        Player challenger = Bukkit.getPlayer(challengerId);
        target.sendMessage("§7Duel invitation declined.");
        if (challenger != null) challenger.sendMessage("§7" + target.getName() + " declined your duel.");
        return true;
    }

    public boolean end(Player player) {
        UUID opponentId = duels.remove(player.getUniqueId());
        if (opponentId == null) return false;
        duels.remove(opponentId);
        player.sendMessage("§eDuel session ended.");
        Player opponent = Bukkit.getPlayer(opponentId);
        if (opponent != null) opponent.sendMessage("§eDuel session ended.");
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        invitations.remove(id);
        UUID inviter = invitations.entrySet().stream()
                .filter(entry -> entry.getValue().equals(id))
                .map(Map.Entry::getKey).findFirst().orElse(null);
        if (inviter != null) invitations.remove(inviter);
        UUID opponent = duels.remove(id);
        if (opponent != null) {
            duels.remove(opponent);
            Player other = Bukkit.getPlayer(opponent);
            if (other != null) other.sendMessage("§7Duel session ended because the opponent left.");
        }
    }
}
