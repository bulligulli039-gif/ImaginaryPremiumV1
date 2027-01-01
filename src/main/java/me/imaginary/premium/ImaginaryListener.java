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
            owner.sendMessage("§8[§bImaginary§8] §f" + conversationManager.reply(message));
        });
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
            player.sendMessage("§aLucky! The Imaginary drop became a real item.");
        } else {
            player.sendMessage("§7The Imaginary drop vanished.");
        }
    }
}
