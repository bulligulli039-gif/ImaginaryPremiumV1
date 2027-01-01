package me.imaginary.premium;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ImaginaryPremiumV1 extends JavaPlugin {
    private NPCManager npcManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getServer().getPluginManager().getPlugin("Citizens") == null) {
            getLogger().severe("Citizens is required!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        npcManager = new NPCManager(new AppearanceManager());
        getLogger().info("ImaginaryPremiumV1 Enabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Only players can use this command."); return true; }
        if (!player.hasPermission("imaginary.admin")) { player.sendMessage("§cYou don't have permission."); return true; }
        if (args.length == 0) {
            player.sendMessage("§b/imaginary spawn random");
            player.sendMessage("§b/imaginary spawn copy");
            player.sendMessage("§b/imaginary remove");
            return true;
        }
        if (args[0].equalsIgnoreCase("spawn")) {
            String mode = args.length > 1 ? args[1] : "random";
            if (!mode.equalsIgnoreCase("random") && !mode.equalsIgnoreCase("copy")) { player.sendMessage("§cUse random or copy."); return true; }
            boolean ok = npcManager.spawn(player, mode);
            player.sendMessage(ok ? "§aImaginary NPC spawned! Mode: " + mode : "§cNPC could not spawn.");
            return true;
        }
        if (args[0].equalsIgnoreCase("remove")) { npcManager.remove(player); player.sendMessage("§cImaginary NPC removed."); return true; }
        player.sendMessage("§cUnknown command.");
        return true;
    }

    @Override
    public void onDisable() {
        if (npcManager != null) npcManager.removeAll();
        getLogger().info("ImaginaryPremiumV1 Disabled!");
    }
}
