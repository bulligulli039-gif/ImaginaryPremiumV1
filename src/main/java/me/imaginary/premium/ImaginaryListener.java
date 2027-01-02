package me.imaginary.premium;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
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
    private final DuelManager duelManager;

    public ImaginaryListener(ImaginaryPremiumV1 p, NPCManager n, ChatManager ch, ConversationManager cm, AIService ai, DuelManager duels) {
        plugin=p; npcManager=n; conversationManager=cm; aiService=ai; duelManager=duels;
        actionExecutor=new NPCActionExecutor(n);
    }

    @EventHandler
    public void onOwnerChat(AsyncChatEvent event) {
        UUID id=event.getPlayer().getUniqueId();
        String msg=PlainTextComponentSerializer.plainText().serialize(event.message());
        Bukkit.getScheduler().runTask(plugin,()->{
            Player owner=Bukkit.getPlayer(id);
            if(owner==null || !plugin.getConfig().getBoolean("chat.enabled",true) || !npcManager.hasNPC(owner)) return;
            AIIntentParser.Intent intent=AIIntentParser.parse(msg);
            if(intent.action()!=AIIntentParser.Action.CHAT && intent.action()!=AIIntentParser.Action.UNSUPPORTED) {
                runIntent(owner,intent);
                return;
            }
            if(!plugin.getConfig().getBoolean("ai.enabled",true)) { tell(owner,conversationManager.reply(msg)); return; }
            tell(owner,"Soch raha hoon...");
            NPC npc=npcManager.getNPC(owner);
            String npcName=npc!=null?npc.getName():"NPC";
            aiService.plan(msg,npcName).thenAccept(plan->Bukkit.getScheduler().runTask(plugin,()->{
                Player online=Bukkit.getPlayer(id);
                if(online==null || !npcManager.hasNPC(online)) return;
                if(plan.action()==AIIntentParser.Action.CHAT) {
                    tell(online,plan.replyText().isBlank()?"Samajh nahi aaya, dobara bolo.":plan.replyText());
                } else runIntent(online,plan);
            }));
        });
    }

    private void runIntent(Player owner, AIIntentParser.Intent intent) {
        if(intent.action()==AIIntentParser.Action.DUEL) {
            boolean ok=duelManager.challenge(owner,intent.targetName());
            tell(owner,ok?"Duel request bhej diya. Opponent ke accept karne ka wait karo.":"Duel request nahi bhej paya. NPC, exact online username aur pending duel check karo.");
            return;
        }
        NPCActionExecutor.Result result=actionExecutor.execute(owner,intent);
        if(!result.message().isBlank()) tell(owner,result.message());
    }

    @EventHandler
    public void onNpcDuelDamage(EntityDamageByEntityEvent event) {
        if(event.getEntity() instanceof Player victim && CitizensAPI.getNPCRegistry().isNPC(victim)) {
            NPC npc=CitizensAPI.getNPCRegistry().getNPC(victim);
            if(event.getDamager() instanceof Player attacker) {
                if(!duelManager.canDamageNpc(npc,attacker)) event.setCancelled(true);
            } else event.setCancelled(true);
            return;
        }
        if(event.getDamager() instanceof Player attacker && CitizensAPI.getNPCRegistry().isNPC(attacker)) {
            NPC npc=CitizensAPI.getNPCRegistry().getNPC(attacker);
            if(!(event.getEntity() instanceof Player victim) || !duelManager.canDamagePlayer(npc,victim)) event.setCancelled(true);
        }
    }

    private void tell(Player player,String message) {
        NPC npc=npcManager.getNPC(player);
        String npcName=npc!=null?npc.getName():"NPC";
        player.sendMessage("§8[§b"+npcName+"§8] §f"+message);
    }
    @EventHandler public void onOwnerQuit(PlayerQuitEvent e) { duelManager.cancelForOwner(e.getPlayer().getUniqueId()); duelManager.endFor(e.getPlayer()); npcManager.remove(e.getPlayer()); }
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
