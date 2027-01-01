package me.imaginary.premium;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class ImaginaryPremiumV1 extends JavaPlugin {
    private NPCManager npcManager;
    private ImaginaryListener listener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getServer().getPluginManager().getPlugin("Citizens") == null) {
            getLogger().severe("Citizens is required!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        npcManager = new NPCManager(this, new AppearanceManager());
        listener = new ImaginaryListener(this, npcManager, new ChatManager(), new ConversationManager());
        getServer().getPluginManager().registerEvents(listener, this);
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
            player.sendMessage("§b/imaginary spawner copy");
            player.sendMessage("§b/imaginary drop");
            player.sendMessage("§b/imaginary remove");
            player.sendMessage("§b/imaginary status");
            return true;
        }

        if (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("spawner")) {
            String mode = args.length > 1 ? args[1] : "random";
            if (!mode.equalsIgnoreCase("random") && !mode.equalsIgnoreCase("copy")) {
                player.sendMessage("§cUse random or copy.");
                return true;
            }
            boolean success = npcManager.spawn(player, mode);
            player.sendMessage(success
                ? "§aImaginary NPC spawned in " + mode + " mode."
                : "§cNPC could not spawn. Check the server console.");
            return true;
        }

        if (args[0].equalsIgnoreCase("drop")) {
            if (!npcManager.hasNPC(player)) {
                player.sendMessage("§cSpawn your Imaginary NPC first.");
                return true;
            }
            Material[] drops = {Material.IRON_INGOT, Material.GOLD_INGOT, Material.EMERALD, Material.DIAMOND, Material.BREAD};
            Material selected = drops[java.util.concurrent.ThreadLocalRandom.current().nextInt(drops.length)];
            listener.dropFakeItem(player, new ItemStack(selected));
            player.sendMessage("§eYour Imaginary NPC dropped something nearby!");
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

    @Override
    public void onDisable() {
        if (npcManager != null) npcManager.removeAll();
        getLogger().info("ImaginaryPremiumV1 disabled.");
    }
}
