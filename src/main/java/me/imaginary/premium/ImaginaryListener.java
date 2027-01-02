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
    private final NPCActionExecutor actionExecutor;

    public ImaginaryListener(ImaginaryPremiumV1 p, NPCManager n, ChatManager ch, ConversationManager cm, AIService ai) {
        plugin=p; npcManager=n; conversationManager=cm; aiService=ai; actionExecutor=new NPCActionExecutor(n);
    }

    @EventHandler
    public void onOwnerChat(AsyncChatEvent event) {
        UUID id=event.getPlayer().getUniqueId();
        String msg=PlainTextComponentSerializer.plainText().serialize(event.message());
        Bukkit.getScheduler().runTask(plugin,()->{
            Player owner=Bukkit.getPlayer(id);
            if(owner==null || !plugin.getConfig().getBoolean("chat.enabled",true) || !npcManager.hasNPC(owner)) return;
            AIIntentParser.Intent intent=AIIntentParser.parse(msg);
            if(intent.action()!=AIIntentParser.Action.CHAT) {
                NPCActionExecutor.Result result=actionExecutor.execute(owner,intent);
                if(!result.message().isBlank()) tell(owner,result.message());
                return;
            }
            if(!plugin.getConfig().getBoolean("ai.enabled",true)) { tell(owner,conversationManager.reply(msg)); return; }
            tell(owner,"Soch raha hoon...");
            NPC npc=npcManager.getNPC(owner);
            String npcName=npc!=null?npc.getName():"NPC";
            aiService.plan(msg,npcName).thenAccept(plan->Bukkit.getScheduler().runTask(plugin,()->{
                Player online=Bukkit.getPlayer(id);
                if(online!=null && npcManager.hasNPC(online)) {
                    if(plan.action()==AIIntentParser.Action.CHAT) tell(online,plan.replyText().isBlank()?"Samajh nahi aaya, dobara bolo.":plan.replyText());
                    else {
                        NPCActionExecutor.Result result=actionExecutor.execute(online,plan);
                        if(!result.message().isBlank()) tell(online,result.message());
                    }
                }
            }));
        });
    }

    private void tell(Player player,String message) {
        NPC npc=npcManager.getNPC(player);
        String npcName=npc!=null?npc.getName():"NPC";
        player.sendMessage("§8[§b"+npcName+"§8] §f"+message);
    }
    @EventHandler public void onOwnerQuit(PlayerQuitEvent e) { npcManager.remove(e.getPlayer()); }
    @EventHandler public void onPlayerJoin(PlayerJoinEvent e) { Bukkit.getScheduler().runTask(plugin,()->npcManager.hideFrom(e.getPlayer())); }

    public void dropFakeItem(Player owner,ItemStack stack) {
        if(!npcManager.hasNPC(owner)||stack==null||stack.getType().isAir()) return;
        NPC npc=npcManager.getNPC(owner);
        if(npc==null||!npc.isSpawned()) return;
        Item item=npc.getEntity().getWorld().dropItem(npc.getEntity().getLocation().clone().add(0,1,0),stack.clone());
        item.setMetadata(FAKE_ITEM_KEY,new FixedMetadataValue(plugin,owner.getUniqueId().toString()));
        item.setPickupDelay(0); item.setGlowing(true);
    }
    @EventHandler public void onFakeItemPickup(EntityPickupItemEvent e) {
        Item item=e.getItem();
        if(!item.hasMetadata(FAKE_ITEM_KEY)||!(e.getEntity() instanceof Player p)) return;
        e.setCancelled(true);
        ItemStack reward=item.getItemStack().clone(); item.remove();
        if(ThreadLocalRandom.current().nextInt(100)==0) {
            p.getInventory().addItem(reward).values().forEach(left->p.getWorld().dropItemNaturally(p.getLocation(),left));
            p.sendMessage("§aLucky! The NPC drop became a real item.");
        } else p.sendMessage("§7The NPC drop vanished.");
    }
}
