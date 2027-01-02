package me.imaginary.premium;

import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class ImaginaryPremiumV1 extends JavaPlugin {
 private NPCManager npcManager;
 private ImaginaryListener listener;
 private DuelManager duelManager;

 @Override public void onEnable(){
  saveDefaultConfig();
  if(getServer().getPluginManager().getPlugin("Citizens")==null){getLogger().severe("Citizens is required!");getServer().getPluginManager().disablePlugin(this);return;}
  npcManager=new NPCManager(this,new AppearanceManager());
  duelManager=new DuelManager(this,npcManager);
  listener=new ImaginaryListener(this,npcManager,new ChatManager(),new ConversationManager(),new AIService(this),duelManager);
  getServer().getPluginManager().registerEvents(listener,this);
  getLogger().info("ImaginaryPremiumV1 enabled with AI action planner and consent duels.");
 }

 @Override public boolean onCommand(CommandSender s,Command c,String label,String[] a){
  if(!(s instanceof Player p)){s.sendMessage("Only players can use this command.");return true;}
  if(!p.hasPermission("imaginary.admin")){p.sendMessage("§cYou don't have permission.");return true;}
  if(a.length==0){help(p);return true;}
  if(a[0].equalsIgnoreCase("duel")) {
   if(a.length>=3 && a[1].equalsIgnoreCase("accept")) {
    p.sendMessage(duelManager.accept(p,a[2])?"§aDuel accepted.":"§cNo matching pending duel from that player."); return true;
   }
   if(a.length>=2 && a[1].equalsIgnoreCase("decline")) {
    p.sendMessage(duelManager.decline(p)?"§7Duel declined.":"§cNo pending duel."); return true;
   }
   if(a.length>=2 && a[1].equalsIgnoreCase("end")) {
    p.sendMessage(duelManager.endFor(p)?"§7Duel ended.":"§cYou have no active or pending duel."); return true;
   }
   if(a.length>=2) {
    p.sendMessage(duelManager.challenge(p,a[1])?"§aDuel request sent.":"§cCould not send duel request. Spawn NPC and use an online player's exact username."); return true;
   }
   p.sendMessage("§e/imaginary duel <player> | accept <owner> | decline | end"); return true;
  }
  if(a[0].equalsIgnoreCase("spawn")||a[0].equalsIgnoreCase("spawner")){String mode=a.length>1?a[1]:"random";if(!mode.equalsIgnoreCase("random")&&!mode.equalsIgnoreCase("copy")){p.sendMessage("§cUse random or copy.");return true;}p.sendMessage(npcManager.spawn(p,mode)?"§aImaginary NPC spawned.":"§cNPC could not spawn; check console.");return true;}
  if(a[0].equalsIgnoreCase("drop")){if(!npcManager.hasNPC(p)){p.sendMessage("§cSpawn your NPC first.");return true;}Material[] d={Material.IRON_INGOT,Material.GOLD_INGOT,Material.EMERALD,Material.DIAMOND,Material.BREAD};listener.dropFakeItem(p,new ItemStack(d[java.util.concurrent.ThreadLocalRandom.current().nextInt(d.length)]));p.sendMessage("§eYour NPC dropped something nearby!");return true;}
  if(a[0].equalsIgnoreCase("remove")){duelManager.cancelForOwner(p.getUniqueId());npcManager.remove(p);p.sendMessage("§cImaginary NPC removed.");return true;}
  if(a[0].equalsIgnoreCase("status")){p.sendMessage(npcManager.hasNPC(p)?"§aYour NPC is active.":"§eNo active NPC.");return true;}
  help(p); return true;
 }
 private void help(Player p) {
  p.sendMessage("§b/imaginary spawn random|copy");
  p.sendMessage("§b/imaginary drop | remove | status");
  p.sendMessage("§b/imaginary duel <player> | accept <owner> | decline | end");
 }
 @Override public void onDisable(){if(duelManager!=null)duelManager.endAll();if(npcManager!=null)npcManager.removeAll();}
}
