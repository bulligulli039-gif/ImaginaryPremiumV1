package me.imaginary.premium;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
public class ImaginaryPremiumV1 extends JavaPlugin {
 private NPCManager npcManager; private ImaginaryListener listener; private PvPTrainingManager pvpTraining;
 @Override public void onEnable(){
  saveDefaultConfig();
  if(getServer().getPluginManager().getPlugin("Citizens")==null){getLogger().severe("Citizens is required!");getServer().getPluginManager().disablePlugin(this);return;}
  npcManager=new NPCManager(this,new AppearanceManager());
  pvpTraining=new PvPTrainingManager();
  listener=new ImaginaryListener(this,npcManager,new ChatManager(),new ConversationManager(),new AIService(this));
  getServer().getPluginManager().registerEvents(listener,this);
  getLogger().info("ImaginaryPremiumV1 enabled with AI action planner.");
 }
 @Override public boolean onCommand(CommandSender s,Command c,String label,String[] a){
  if(!(s instanceof Player p)){s.sendMessage("Only players can use this command.");return true;}
  if(!p.hasPermission("imaginary.admin")){p.sendMessage("§cYou don't have permission.");return true;}
  if(a.length==0){p.sendMessage("§b/imaginary spawn random|copy, /imaginary drop, /imaginary remove, /imaginary status");return true;}
  if(a[0].equalsIgnoreCase("pvp")){ handlePvpCommand(p,a); return true; }
  if(a[0].equalsIgnoreCase("spawn")||a[0].equalsIgnoreCase("spawner")){String mode=a.length>1?a[1]:"random";if(!mode.equalsIgnoreCase("random")&&!mode.equalsIgnoreCase("copy")){p.sendMessage("§cUse random or copy.");return true;}p.sendMessage(npcManager.spawn(p,mode)?"§aImaginary NPC spawned.":"§cNPC could not spawn; check console.");return true;}
  if(a[0].equalsIgnoreCase("drop")){if(!npcManager.hasNPC(p)){p.sendMessage("§cSpawn your NPC first.");return true;}Material[] d={Material.IRON_INGOT,Material.GOLD_INGOT,Material.EMERALD,Material.DIAMOND,Material.BREAD};listener.dropFakeItem(p,new ItemStack(d[java.util.concurrent.ThreadLocalRandom.current().nextInt(d.length)]));p.sendMessage("§eYour NPC dropped something nearby!");return true;}
  if(a[0].equalsIgnoreCase("remove")){npcManager.remove(p);p.sendMessage("§cImaginary NPC removed.");return true;}
  if(a[0].equalsIgnoreCase("status")){p.sendMessage(npcManager.hasNPC(p)?"§aYour NPC is active.":"§eNo active NPC.");return true;}
  p.sendMessage("§cUnknown command. Use /imaginary.");return true;
 }

 private void handlePvpCommand(Player p,String[] a){
  if(!getConfig().getBoolean("pvp-training.enabled",true)){p.sendMessage("§cPvP training disabled.");return;}
  if(a.length==1||a[1].equalsIgnoreCase("help")){
   p.sendMessage("§6PvP Training commands:");
   p.sendMessage("§e/imaginary pvp modes");
   p.sendMessage("§e/imaginary pvp set <style> <difficulty>");
   p.sendMessage("§e/imaginary pvp status");
   p.sendMessage("§7Styles: CPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED");
   p.sendMessage("§7Difficulty: EASY, NORMAL, HARD, PRO");
   return;
  }
  if(a[1].equalsIgnoreCase("modes")){
   p.sendMessage("§bStyles: §fCPVP, PEARL, SWORD, AXE, SHIELD, BOW, CROSSBOW, MACE, MIXED");
   p.sendMessage("§bDifficulty: §fEASY, NORMAL, HARD, PRO");
   return;
  }
  if(a[1].equalsIgnoreCase("status")){
   PvPTrainingManager.Session s=pvpTraining.get(p);
   p.sendMessage("§aTraining preset: §f"+s.style()+" §7| §f"+s.difficulty());
   p.sendMessage("§7Preset saved for this online session.");
   return;
  }
  if(a[1].equalsIgnoreCase("set")){
   if(a.length<4){p.sendMessage("§cUse: /imaginary pvp set <style> <difficulty>");return;}
   try{
    PvPTrainingManager.Session s=pvpTraining.configure(p,a[2],a[3]);
    p.sendMessage("§aPvP training preset set: §f"+s.style()+" §7| §f"+s.difficulty());
    p.sendMessage("§eTraining mechanics are the next implementation stage; this command only selects the preset.");
   }catch(IllegalArgumentException ex){p.sendMessage("§cInvalid style or difficulty. Use /imaginary pvp modes");}
   return;
  }
  p.sendMessage("§cUse /imaginary pvp help");
 }
 @Override public void onDisable(){if(npcManager!=null)npcManager.removeAll();}

}
