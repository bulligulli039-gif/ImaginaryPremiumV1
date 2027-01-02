package me.imaginary.premium;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class ImaginaryListener implements Listener {
    private static final String FAKE_ITEM_KEY = "imaginary_fake_drop";
    private final ImaginaryPremiumV1 plugin;
    private final NPCManager npcManager;
    private final ConversationManager conversationManager;
    private final AIService aiService;

    public ImaginaryListener(ImaginaryPremiumV1 p, NPCManager n, ChatManager ch, ConversationManager cm, AIService ai) {
        plugin = p; npcManager = n; conversationManager = cm; aiService = ai;
    }

    @EventHandler
    public void onOwnerChat(AsyncChatEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        String msg = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (!npcManager.hasNPC(event.getPlayer()) || !plugin.getConfig().getBoolean("chat.enabled", true)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player owner = Bukkit.getPlayer(id);
            if (owner == null || !npcManager.hasNPC(owner)) return;
            String low = msg.toLowerCase(java.util.Locale.ROOT).trim();

            if (has(low, "stop", "wait here", "ruk ja", "yahin ruk", "mat aana")) {
                tell(owner, npcManager.stop(owner) ? "Theek hai, yahin rukta hoon." : "Abhi ruk nahi pa raha."); return;
            }
            if (has(low, "follow me", "mere peeche", "follow karo", "mere sath aa", "follow kar")) {
                tell(owner, npcManager.follow(owner) ? "Theek hai, tumhare peeche aa raha hoon." : "Pehle mujhe spawn karo."); return;
            }
            if (has(low, "come here", "idhar aa", "mere paas aa", "yahan aa", "come to me")) {
                tell(owner, npcManager.comeHere(owner) ? "Aa raha hoon!" : "Pehle mujhe spawn karo."); return;
            }
            if (has(low, "look at me", "meri taraf dekho", "mujhe dekho", "idhar dekh")) {
                tell(owner, npcManager.lookAtOwner(owner) ? "Haan, tumhari taraf dekh raha hoon." : "Pehle mujhe spawn karo."); return;
            }
            if (has(low, "cut wood", "chop wood", "wood kaat", "लकड़ी काट", "lakdi kaat", "lakdi kato")) {
                tell(owner, npcManager.startWoodcut(owner) ? "Theek hai, paas ka tree dhoondh kar ek log kaat raha hoon." : "Paas mein koi log block nahi mila."); return;
            }
            if (!plugin.getConfig().getBoolean("ai.enabled", true)) {
                tell(owner, conversationManager.reply(msg)); return;
            }
            tell(owner, "Soch raha hoon...");
            String npcName = npcManager.getNPC(owner) != null ? npcManager.getNPC(owner).getName() : "NPC";
            aiService.reply(msg, npcName).thenAccept(reply -> Bukkit.getScheduler().runTask(plugin, () -> {
                Player online = Bukkit.getPlayer(id);
                if (online != null && npcManager.hasNPC(online)) tell(online, reply);
            }));
        });
    }

    private void tell(Player player, String message) {
        NPC npc = npcManager.getNPC(player);
        String npcName = npc != null ? npc.getName() : "NPC";
        player.sendMessage("§8[§b" + npcName + "§8] §f" + message);
    }
    private boolean has(String s, String... words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }
    @EventHandler public void onOwnerQuit(PlayerQuitEvent e) { npcManager.remove(e.getPlayer()); }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> npcManager.hideFrom(event.getPlayer()));
    }

    public void dropFakeItem(Player owner, ItemStack stack) {
        if (!npcManager.hasNPC(owner) || stack == null || stack.getType().isAir()) return;
        NPC npc = npcManager.getNPC(owner);
        if (npc == null || !npc.isSpawned()) return;
        Item item = npc.getEntity().getWorld().dropItem(npc.getEntity().getLocation().clone().add(0, 1, 0), stack.clone());
        item.setMetadata(FAKE_ITEM_KEY, new FixedMetadataValue(plugin, owner.getUniqueId().toString()));
        item.setPickupDelay(0); item.setGlowing(true);
    }

    @EventHandler
    public void onFakeItemPickup(EntityPickupItemEvent e) {
        Item item = e.getItem();
        if (!item.hasMetadata(FAKE_ITEM_KEY) || !(e.getEntity() instanceof Player p)) return;
        e.setCancelled(true);
        ItemStack reward = item.getItemStack().clone();
        item.remove();
        if (ThreadLocalRandom.current().nextInt(100) == 0) {
            p.getInventory().addItem(reward).values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
            p.sendMessage("§aLucky! The NPC drop became a real item.");
        } else p.sendMessage("§7The CyberRider drop vanished.");
    }
}
