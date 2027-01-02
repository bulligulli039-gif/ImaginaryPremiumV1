package me.imaginary.premium;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.Locale;
import java.util.UUID;

/** Stores each owner's PvP preset in config.yml; this does not attack players. */
public final class PvPTrainingManager {
    public enum Style { CPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED }
    public enum Difficulty { EASY, NORMAL, HARD, PRO }
    public record Session(Style style, Difficulty difficulty) {}

    private final JavaPlugin plugin;

    public PvPTrainingManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Session get(Player player) {
        String path = playerPath(player.getUniqueId());
        String styleText = plugin.getConfig().getString(path + ".style",
                plugin.getConfig().getString("pvp-training.default-style", "MIXED"));
        String difficultyText = plugin.getConfig().getString(path + ".difficulty",
                plugin.getConfig().getString("pvp-training.default-difficulty", "NORMAL"));
        try {
            return new Session(Style.valueOf(styleText.toUpperCase(Locale.ROOT)),
                    Difficulty.valueOf(difficultyText.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return new Session(Style.MIXED, Difficulty.NORMAL);
        }
    }

    public Session configure(Player player, String styleText, String difficultyText) {
        Style style = Style.valueOf(styleText.toUpperCase(Locale.ROOT));
        Difficulty difficulty = Difficulty.valueOf(difficultyText.toUpperCase(Locale.ROOT));
        String path = playerPath(player.getUniqueId());
        plugin.getConfig().set(path + ".style", style.name());
        plugin.getConfig().set(path + ".difficulty", difficulty.name());
        plugin.saveConfig();
        return new Session(style, difficulty);
    }

    private String playerPath(UUID uuid) {
        return "pvp-training.players." + uuid;
    }
}
