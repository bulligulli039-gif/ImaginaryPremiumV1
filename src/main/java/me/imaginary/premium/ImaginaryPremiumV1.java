package me.imaginary.premium;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ImaginaryPremiumV1 extends JavaPlugin {
    private NPCManager npcManager;
    private ChatManager chatManager;
    private ConversationManager conversationManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getServer().getPluginManager().getPlugin("Citizens") == null) {
            getLogger().severe("Citizens is required!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        npcManager = new NPCManager(this, new AppearanceManager());
        chatManager = new ChatManager();
        conversationManager = new ConversationManager();
        getServer().getPluginManager().registerEvents(
            new ImaginaryListener(this, npcManager, chatManager, conversationManager), this
        );
        getLogger().info("ImaginaryPremiumV1 enabled. Citizens integration ready.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        if (!player.hasPermission("imaginary.admin")) {
            player.sendMessage("§cYou don't have permission.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§b/imaginary spawn random");
            player.sendMessage("§b/imaginary spawn copy");
            player.sendMessage("§b/imaginary remove");
            player.sendMessage("§b/imaginary status");
            return true;
        }

        if (args[0].equalsIgnoreCase("spawn")) {
            String mode = args.length > 1 ? args[1] : "random";
            if (!mode.equalsIgnoreCase("random") && !mode.equalsIgnoreCase("copy")) {
                player.sendMessage("§cUse random or copy.");
                return true;
            }
            boolean success = npcManager.spawn(player, mode);
            player.sendMessage(success
                ? "§aImaginary NPC spawned in " + mode + " mode. It will follow you for up to 12 hours."
                : "§cNPC could not spawn. Check the server console.");
            return true;
        }

        if (args[0].equalsIgnoreCase("remove")) {
            npcManager.remove(player);
            player.sendMessage("§cImaginary NPC removed.");
            return true;
        }

        if (args[0].equalsIgnoreCase("status")) {
            player.sendMessage(npcManager.hasNPC(player)
                ? "§aYour Imaginary NPC is active."
                : "§eYou do not currently have an Imaginary NPC.");
            return true;
        }

        player.sendMessage("§cUnknown command. Use /imaginary.");
        return true;
    }

    public NPCManager getNPCManager() {
        return npcManager;
    }

    @Override
    public void onDisable() {
        if (npcManager != null) npcManager.removeAll();
        getLogger().info("ImaginaryPremiumV1 disabled.");
    }
}
