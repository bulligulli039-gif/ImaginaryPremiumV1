package me.imaginary.premium;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class ImaginaryListener implements Listener {
    private final ImaginaryPremiumV1 plugin;
    private final NPCManager npcManager;
    private final ChatManager chatManager;
    private final ConversationManager conversationManager;

    public ImaginaryListener(ImaginaryPremiumV1 plugin, NPCManager npcManager,
                             ChatManager chatManager, ConversationManager conversationManager) {
        this.plugin = plugin;
        this.npcManager = npcManager;
        this.chatManager = chatManager;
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
            String reply = conversationManager.reply(message);
            owner.sendMessage("§8[§bImaginary§8] §f" + reply);
        });
    }

    @EventHandler
    public void onOwnerQuit(PlayerQuitEvent event) {
        // NPC belongs to the player session and is removed when they log out.
        npcManager.remove(event.getPlayer());
    }
}
