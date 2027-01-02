package me.imaginary.premium;

import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stores per-owner PvP training selections. This is the safe setup layer;
 * it does not start attacks or alter real-player combat.
 */
public final class PvPTrainingManager {
    public enum Style {
        CPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED
    }
    public enum Difficulty { EASY, NORMAL, HARD, PRO }

    public record Session(Style style, Difficulty difficulty) {}

    private final Map<UUID, Session> sessions = new HashMap<>();

    public Session get(Player player) {
        return sessions.getOrDefault(player.getUniqueId(),
                new Session(Style.MIXED, Difficulty.NORMAL));
    }

    public Session configure(Player player, String styleText, String difficultyText) {
        Style style = Style.valueOf(styleText.toUpperCase(java.util.Locale.ROOT));
        Difficulty difficulty = Difficulty.valueOf(difficultyText.toUpperCase(java.util.Locale.ROOT));
        Session session = new Session(style, difficulty);
        sessions.put(player.getUniqueId(), session);
        return session;
    }

    public void clear(Player player) {
        sessions.remove(player.getUniqueId());
    }
}
