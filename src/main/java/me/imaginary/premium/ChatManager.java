package me.imaginary.premium;

import org.bukkit.entity.Player;
import java.util.concurrent.ThreadLocalRandom;

public class ChatManager {
    private final String[] greetings = {"Are bhai! Kaisa hai?","Oye bhai! Kya haal hai?","Hello bhai! Kya scene hai?","Aur bhai, sab badhiya?"};
    public void sendMessage(Player player, String npcName) {
        String msg = greetings[ThreadLocalRandom.current().nextInt(greetings.length)];
        player.sendMessage("§8[§b" + npcName + "§8] §f" + msg);
    }
}
