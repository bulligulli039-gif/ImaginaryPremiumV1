package me.imaginary.premium;

import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class ImaginaryPremiumV1 extends JavaPlugin {
    private NPCManager npcManager;
    private ImaginaryListener listener;
    private PvPTrainingManager pvpTraining;
    private DuelManager duelManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getServer().getPluginManager().getPlugin("Citizens") == null) {
            getLogger().severe("Citizens is required!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        npcManager = new NPCManager(this, new AppearanceManager());
        pvpTraining = new PvPTrainingManager(this);
        duelManager = new DuelManager(this);
        getServer().getPluginManager().registerEvents(duelManager, this);
        listener = new ImaginaryListener(this, npcManager, new ChatManager(),
                new ConversationManager(), new AIService(this));
        getServer().getPluginManager().registerEvents(listener, this);
        getLogger().info("ImaginaryPremiumV1 enabled with AI action planner.");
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
        if (args.length == 0 || args[0].equalsIgnoreCase("help")
                || args[0].equalsIgnoreCase("commands")) {
            sendHelp(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("duel")) {
            handleDuelCommand(player, args);
            return true;
        }
        if (args[0].equalsIgnoreCase("pvp")) {
            handlePvpCommand(player, args);
            return true;
        }
        if (args[0].equalsIgnoreCase("spawn") || args[0].equalsIgnoreCase("spawner")) {
            String mode = args.length > 1 ? args[1] : "random";
            if (!mode.equalsIgnoreCase("random") && !mode.equalsIgnoreCase("copy")) {
                player.sendMessage("§cUse /imaginary spawn random or /imaginary spawn copy.");
                return true;
            }
            player.sendMessage(npcManager.spawn(player, mode)
                    ? "§aImaginary NPC spawned." : "§cNPC could not spawn; check console.");
            return true;
        }
        if (args[0].equalsIgnoreCase("inventory")) {
            player.sendMessage(npcManager.openInventory(player)
                    ? "§aOpened your NPC inventory." : "§cSpawn your NPC first.");
            return true;
        }
        if (args[0].equalsIgnoreCase("drop")) {
            if (!npcManager.hasNPC(player)) {
                player.sendMessage("§cSpawn your NPC first.");
                return true;
            }
            Material[] drops = {Material.IRON_INGOT, Material.GOLD_INGOT,
                    Material.EMERALD, Material.DIAMOND, Material.BREAD};
            listener.dropFakeItem(player, new ItemStack(
                    drops[java.util.concurrent.ThreadLocalRandom.current().nextInt(drops.length)]));
            player.sendMessage("§eYour NPC dropped something nearby!");
            return true;
        }
        if (args[0].equalsIgnoreCase("remove")) {
            npcManager.remove(player);
            player.sendMessage("§cImaginary NPC removed.");
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            player.sendMessage(npcManager.hasNPC(player)
                    ? "§aYour NPC is active." : "§eNo active NPC.");
            return true;
        }
        player.sendMessage("§cUnknown command. Use /imaginary help.");
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6§lImaginaryPremiumV1 Commands");
        player.sendMessage("§e/imaginary spawn random §7- Spawn a random companion");
        player.sendMessage("§e/imaginary spawn copy §7- Copy your appearance");
        player.sendMessage("§e/imaginary status §7- Check your NPC");
        player.sendMessage("§e/imaginary inventory §7- Open NPC storage");
        player.sendMessage("§e/imaginary drop §7- Make your NPC drop a sample item");
        player.sendMessage("§e/imaginary remove §7- Remove your NPC");
        player.sendMessage("§e/imaginary duel <player> §7- Invite a player to a duel");
        player.sendMessage("§e/imaginary duel accept|deny|end §7- Manage duel consent");
        player.sendMessage("§e/imaginary pvp help §7- PvP training preset commands");
        player.sendMessage("§8NPC actions depend on enabled features and available blocks.");
    }

    private void handleDuelCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§e/imaginary duel <player|accept|deny|end>");
            return;
        }
        String sub = args[1].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("accept")) { if (!duelManager.accept(player)) player.sendMessage("§cNo valid duel invitation to accept."); return; }
        if (sub.equals("deny")) { if (!duelManager.deny(player)) player.sendMessage("§cNo duel invitation to decline."); return; }
        if (sub.equals("end")) { if (!duelManager.end(player)) player.sendMessage("§cYou are not in a duel session."); return; }
        Player target = getServer().getPlayerExact(args[1]);
        if (target == null) { player.sendMessage("§cPlayer not found or not online."); return; }
        if (!duelManager.invite(player, target)) player.sendMessage("§cCannot send invite. Check that neither player is already in a duel.");
    }

    private void handlePvpCommand(Player player, String[] args) {
        if (!getConfig().getBoolean("pvp-training.enabled", true)) {
            player.sendMessage("§cPvP training disabled.");
            return;
        }
        if (args.length == 1 || args[1].equalsIgnoreCase("help")) {
            player.sendMessage("§6PvP Training commands:");
            player.sendMessage("§e/imaginary pvp modes");
            player.sendMessage("§e/imaginary pvp set <style> <difficulty>");
            player.sendMessage("§e/imaginary pvp status");
            player.sendMessage("§7Styles: CPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED");
            player.sendMessage("§7Difficulty: EASY, NORMAL, HARD, PRO");
            return;
        }
        if (args[1].equalsIgnoreCase("modes")) {
            player.sendMessage("§bStyles: §fCPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED");
            player.sendMessage("§bDifficulty: §fEASY, NORMAL, HARD, PRO");
            return;
        }
        if (args[1].equalsIgnoreCase("status")) {
            PvPTrainingManager.Session session = pvpTraining.get(player);
            player.sendMessage("§aTraining preset: §f" + session.style()
                    + " §7| §f" + session.difficulty());
            player.sendMessage("§7Preset is saved in config.yml.");
            return;
        }
        if (args[1].equalsIgnoreCase("set")) {
            if (args.length < 4) {
                player.sendMessage("§cUse: /imaginary pvp set <style> <difficulty>");
                return;
            }
            try {
                PvPTrainingManager.Session session =
                        pvpTraining.configure(player, args[2], args[3]);
                player.sendMessage("§aPvP training preset saved: §f" + session.style()
                        + " §7| §f" + session.difficulty());
                player.sendMessage("§eThis selects a preset only; combat training mechanics are not implemented yet.");
            } catch (IllegalArgumentException ex) {
                player.sendMessage("§cInvalid style or difficulty. Use /imaginary pvp modes.");
            }
            return;
        }
        player.sendMessage("§cUse /imaginary pvp help.");
    }

    @Override
    public void onDisable() {
        if (npcManager != null) {
            npcManager.removeAll();
        }
    }
}
