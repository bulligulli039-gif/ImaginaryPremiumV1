package me.imaginary.premium;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class ImaginaryListener implements Listener {
    private static final String FAKE_ITEM_KEY = "imaginary_fake_drop";
    private final ImaginaryPremiumV1 plugin;
    private final NPCManager npcManager;
    private final ConversationManager conversationManager;

    public ImaginaryListener(ImaginaryPremiumV1 plugin, NPCManager npcManager,
                             ChatManager chatManager, ConversationManager conversationManager) {
        this.plugin = plugin;
        this.npcManager = npcManager;
        this.conversationManager = conversationManager;
    }

    @EventHandler
    public void onOwnerChat(AsyncChatEvent event) {
        UUID ownerId = event.getPlayer().getUniqueId();
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (!npcManager.hasNPC(event.getPlayer())) return;

        Bukkit.getScheduler().runTask(plugin, () -> {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !npcManager.hasNPC(owner)) return;

            String lower = message.toLowerCase(java.util.Locale.ROOT);
            if (containsAny(lower, "cut wood", "chop wood", "wood काट", "लकड़ी काट", "lakdi kaat", "lakdi kato")) {
                if (npcManager.startWoodcut(owner)) {
                    owner.sendMessage("§8[§bCyberRider§8] §fTheek hai, paas ka tree dhoondh kar ek log kaat raha hoon.");
                } else {
                    owner.sendMessage("§8[§bCyberRider§8] §fYahan paas mein koi log block nahi mila.");
                }
                return;
            }
            if (containsAny(lower, "follow me", "mere peeche", "follow karo", "come here", "idhar aa")) {
                owner.sendMessage("§8[§bCyberRider§8] §fTheek hai, main tumhare paas aa raha hoon.");
                return;
            }

            owner.sendMessage("§8[§bCyberRider§8] §f" + conversationManager.reply(message));
        });
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    @EventHandler
    public void onOwnerQuit(PlayerQuitEvent event) {
        npcManager.remove(event.getPlayer());
    }

    public void dropFakeItem(Player owner, ItemStack stack) {
        if (!npcManager.hasNPC(owner) || stack == null || stack.getType().isAir()) return;
        NPC npc = npcManager.getNPC(owner);
        if (npc == null || !npc.isSpawned()) return;

        Item dropped = npc.getEntity().getWorld().dropItem(
            npc.getEntity().getLocation().clone().add(0, 1, 0), stack.clone()
        );
        dropped.setMetadata(FAKE_ITEM_KEY, new FixedMetadataValue(plugin, owner.getUniqueId().toString()));
        dropped.setPickupDelay(0);
        dropped.setGlowing(true);
    }

    @EventHandler
    public void onFakeItemPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        if (!item.hasMetadata(FAKE_ITEM_KEY) || !(event.getEntity() instanceof Player player)) return;

        event.setCancelled(true);
        ItemStack reward = item.getItemStack().clone();
        item.remove();

        if (ThreadLocalRandom.current().nextInt(100) == 0) {
            player.getInventory().addItem(reward).values().forEach(leftover ->
                player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            player.sendMessage("§aLucky! The CyberRider drop became a real item.");
        } else {
            player.sendMessage("§7The CyberRider drop vanished.");
        }
    }
}