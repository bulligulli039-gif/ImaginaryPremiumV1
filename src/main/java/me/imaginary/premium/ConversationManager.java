package me.imaginary.premium;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class ConversationManager {
    public String reply(String message) {
        String text = message.toLowerCase(Locale.ROOT).trim();

        if (containsAny(text, "hello", "hi", "hey", "namaste", "hlo", "नमस्ते", "हाय"))
            return choose("Hey! Kya haal hai?", "Namaste! Aaj server par kya karne wale hain?", "Yo! Main ready hoon.");
        if (containsAny(text, "kaise ho", "how are you", "kya haal", "कैसे हो"))
            return choose("Main badhiya hoon! Tum sunao?", "Sab mast. Aaj kya adventure karein?", "Ekdam ready! Kya plan hai?");
        if (containsAny(text, "wood", "tree", "लकड़ी", "पेड़", "lakdi"))
            return "Paas ke log blocks milen to main ek log kaat sakta hoon. Mujhe bolo: 'lakdi kaat'.";
        if (containsAny(text, "mining", "mine", "ore", "खदान"))
            return "Mining ke liye main abhi automatic cave mining nahi kar sakta, lekin tumhare saath chal sakta hoon.";
        if (containsAny(text, "pvp", "fight", "battle", "duel"))
            return "PVP ka mood hai? Main abhi combat AI nahi hoon, par tumhare saath aa sakta hoon.";
        if (containsAny(text, "build", "house", "base", "ghar"))
            return "Building ka idea batao. Main abhi blocks place nahi kar sakta.";
        if (containsAny(text, "follow", "peeche", "saath chalo", "come here"))
            return "Main tumhare paas rehne ki koshish karunga.";
        if (containsAny(text, "help", "madad"))
            return "Main follow kar sakta hoon, paas ka ek log kaat sakta hoon aur chat kar sakta hoon.";
        if (containsAny(text, "bye", "good night", "gn", "alvida"))
            return "Theek hai, phir milte hain!";
        if (containsAny(text, "thanks", "thank you", "shukriya", "धन्यवाद"))
            return choose("Koi baat nahi!", "Anytime!", "Arey, welcome!");
        return choose("Achha, samjha. Thoda aur detail batao.", "Hmm, iske baare mein aur batao.", "Theek hai. Ab next kya karna hai?", "Interesting! Tumhara kya plan hai?");
    }

    private String choose(String... replies) {
        return replies[ThreadLocalRandom.current().nextInt(replies.length)];
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }
}