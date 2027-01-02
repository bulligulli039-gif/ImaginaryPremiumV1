package me.imaginary.premium;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.*;

public final class AIService {
 private final ImaginaryPremiumV1 plugin;
 private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
 public AIService(ImaginaryPremiumV1 plugin){this.plugin=plugin;}

 public CompletableFuture<String> reply(String message){ return reply(message, "NPC"); }
 public CompletableFuture<String> reply(String message, String npcName){
  return CompletableFuture.supplyAsync(()->request(message,npcName));
 }

 /** Gemini chooses only from the plugin's allow-listed actions; server code validates again. */
 public CompletableFuture<AIIntentParser.Intent> plan(String message, String npcName) {
  String prompt = "Interpret the Minecraft owner's request and return ONLY one JSON object with keys action,target,reply. " +
    "Allowed action values: STOP,FOLLOW,COME,LOOK,WOODCUT,MINE_ORE,FARM_CROPS,BUILD_HOUSE,BUILD_TRAP,CRAFT_BASIC,DEFEND,DUEL,CHAT. " +
    "Use DUEL only when the owner explicitly asks their companion to duel/challenge a named online player; put that exact Minecraft username in target. " +
    "Never invent a username. For ordinary conversation use CHAT. Keep reply short in the user's language. " +
    "Request: " + message;
  return reply(prompt,npcName).thenApply(AIIntentParser::fromAI);
 }

 private String request(String message,String npcName){
  if(!plugin.getConfig().getBoolean("ai.enabled",true)) return "AI chat abhi disabled hai.";
  String key=plugin.getConfig().getString("ai.api-key","").trim();
  if(key.isEmpty()||key.startsWith("PASTE_")) return "AI API key set nahi hai. Admin config.yml mein key add kare.";
  String provider=plugin.getConfig().getString("ai.provider","gemini").trim().toLowerCase();
  try{
   String system="You are "+npcName+", a friendly Minecraft companion NPC. Follow the user's exact output-format request. Never claim you performed a Minecraft action unless the plugin confirms it.";
   String model=plugin.getConfig().getString("ai.model","gemini-2.5-flash").trim();
   HttpRequest req;
   if(provider.equals("gemini")){
    String url="https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent?key="+URLEncoder.encode(key,StandardCharsets.UTF_8);
    String body="{\"system_instruction\":{\"parts\":[{\"text\":\""+esc(system)+"\"}]},\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\""+esc(message)+"\"}]}]}";
    req=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(35)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
   }else if(provider.equals("openai")){
    String body="{\"model\":\""+esc(model)+"\",\"messages\":[{\"role\":\"system\",\"content\":\""+esc(system)+"\"},{\"role\":\"user\",\"content\":\""+esc(message)+"\"}]}";
    req=HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions")).timeout(Duration.ofSeconds(35)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
   }else return "Unknown AI provider. config.yml mein gemini ya openai set karo.";
   HttpResponse<String> res=client.send(req,HttpResponse.BodyHandlers.ofString());
   if(res.statusCode()<200||res.statusCode()>=300){ plugin.getLogger().warning("AI API HTTP "+res.statusCode()+" ("+provider+")"); return "AI service se connect nahi ho pa raha. Provider, model aur API key check karo."; }
   String result=provider.equals("gemini")?extractGemini(res.body()):extractOpenAI(res.body());
   return result==null?"AI reply read nahi ho paya.":result;
  }catch(Exception e){ plugin.getLogger().warning("AI request failed: "+e.getClass().getSimpleName()); return "AI connection fail hua. Internet aur API key check karo."; }
 }
 private static String extractGemini(String json){ Matcher m=Pattern.compile("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json); return m.find()?unesc(m.group(1)):null; }
 private static String extractOpenAI(String json){ Matcher m=Pattern.compile("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json); return m.find()?unesc(m.group(1)):null; }
 private static String esc(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");}
 private static String unesc(String s){ StringBuilder b=new StringBuilder(); boolean e=false; for(char c:s.toCharArray()){if(e){switch(c){case 'n'->b.append('\n');case 'r'->b.append('\r');case 't'->b.append('\t');default->b.append(c);}e=false;}else if(c=='\\')e=true;else b.append(c);} return b.toString(); }
}
