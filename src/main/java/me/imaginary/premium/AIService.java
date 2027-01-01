package me.imaginary.premium;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.*;

public final class AIService {
 private final ImaginaryPremiumV1 plugin;
 private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
 public AIService(ImaginaryPremiumV1 plugin){this.plugin=plugin;}
 public CompletableFuture<String> reply(String message){
  return CompletableFuture.supplyAsync(()->{
   String key=plugin.getConfig().getString("ai.api-key","").trim();
   if(key.isEmpty()||key.equals("PASTE_API_KEY_HERE")) return "AI API key set nahi hai. Admin config.yml mein key add kare.";
   try{
    String model=plugin.getConfig().getString("ai.model","gpt-4.1-mini");
    String system="You are CyberRider, a friendly Minecraft companion. Reply naturally in the player's language (Hindi, Hinglish or English). You can currently follow the owner and cut one nearby log when the plugin recognizes that command. Never claim you performed a Minecraft action unless the plugin confirms it. Be honest about unsupported actions.";
    String body="{\"model\":\""+esc(model)+"\",\"messages\":[{\"role\":\"system\",\"content\":\""+esc(system)+"\"},{\"role\":\"user\",\"content\":\""+esc(message)+"\"}]}";
    HttpRequest req=HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions")).timeout(Duration.ofSeconds(35)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
    HttpResponse<String> res=client.send(req,HttpResponse.BodyHandlers.ofString());
    if(res.statusCode()<200||res.statusCode()>=300){plugin.getLogger().warning("AI API HTTP "+res.statusCode());return "AI service se connect nahi ho pa raha. API key check karo.";}
    Matcher m=Pattern.compile("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(res.body());
    if(!m.find())return "AI reply read nahi ho paya.";
    return unesc(m.group(1));
   }catch(Exception e){plugin.getLogger().warning("AI request failed: "+e.getClass().getSimpleName());return "AI connection fail hua. Internet aur API key check karo.";}
  });
 }
 private static String esc(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");}
 private static String unesc(String s){StringBuilder b=new StringBuilder();boolean e=false;for(char c:s.toCharArray()){if(e){switch(c){case 'n'->b.append('\n');case 'r'->b.append('\r');case 't'->b.append('\t');default->b.append(c);}e=false;}else if(c=='\\')e=true;else b.append(c);}return b.toString();}
}