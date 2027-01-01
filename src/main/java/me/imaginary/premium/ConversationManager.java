package me.imaginary.premium;

import java.util.Locale;

public class ConversationManager {
    public String reply(String message) {
        String text = message.toLowerCase(Locale.ROOT);
        if (text.contains("hello") || text.contains("hi") || text.contains("namaste") || text.contains("hey")) return "Are bhai! Kaisa chal raha hai?";
        if (text.contains("mining") || text.contains("mine")) return "Chal bhai, mining karte hain!";
        if (text.contains("pvp") || text.contains("fight")) return "PVP ka mood hai? Main ready hoon!";
        if (text.contains("bye") || text.contains("good night")) return "Theek hai bhai, phir milte hain!";
        return "Achha bhai, aur bata!";
    }
}
