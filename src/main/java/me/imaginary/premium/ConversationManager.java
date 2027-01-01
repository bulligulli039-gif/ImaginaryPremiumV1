package me.imaginary.premium;

import java.util.Locale;

public class ConversationManager {
    public String reply(String message) {
        String text = message.toLowerCase(Locale.ROOT);
        if (containsAny(text, "hello", "hi", "hey", "namaste", "hlo", "नमस्ते", "हाय"))
            return "Are bhai! Kaisa chal raha hai?";
        if (containsAny(text, "mining", "mine", "ore", "mining", "खदान"))
            return "Chal bhai, mining karte hain! Koi achhi cave dhoondhte hain.";
        if (containsAny(text, "pvp", "fight", "battle", "duel"))
            return "PVP ka mood hai? Pehle gear check kar lete hain!";
        if (containsAny(text, "build", "house", "base"))
            return "Base ka idea mast hai. Isko thoda aur decorate karte hain!";
        if (containsAny(text, "help", "madad"))
            return "Bata bhai, kis cheez mein help chahiye?";
        if (containsAny(text, "bye", "good night", "gn", "alvida"))
            return "Theek hai bhai, phir milte hain!";
        return "Achha bhai, samajh gaya. Aur bata, ab kya plan hai?";
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }
}
