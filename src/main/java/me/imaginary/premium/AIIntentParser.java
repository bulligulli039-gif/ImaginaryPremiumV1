package me.imaginary.premium;

import java.util.Locale;

/** Converts owner chat into a small, allow-listed set of NPC intents. */
public final class AIIntentParser {
    public enum Action { STOP, FOLLOW, COME, LOOK, WOODCUT, MINE_ORE, FARM_CROPS, UNSUPPORTED, CHAT }
    public record Intent(Action action, String unsupportedLabel) {}

    private AIIntentParser() {}

    public static Intent parse(String message) {
        String s = message.toLowerCase(Locale.ROOT).trim();
        if (contains(s, "stop", "wait here", "ruk ja", "yahin ruk", "mat aana", "रुक जा", "यहीं रुक")) return new Intent(Action.STOP, "");
        if (contains(s, "follow me", "mere peeche", "follow karo", "mere sath aa", "follow kar", "पीछे आओ")) return new Intent(Action.FOLLOW, "");
        if (contains(s, "come here", "idhar aa", "mere paas aa", "yahan aa", "come to me", "इधर आओ")) return new Intent(Action.COME, "");
        if (contains(s, "look at me", "meri taraf dekho", "mujhe dekho", "idhar dekh", "मेरी तरफ देखो")) return new Intent(Action.LOOK, "");
        if (contains(s, "cut wood", "chop wood", "wood kaat", "lakdi kaat", "lakdi kato", "लकड़ी काट")) return new Intent(Action.WOODCUT, "");
        if (contains(s, "mine ore", "mine", "mining", "ore mine", "pathar todo", "ore nikalo", "खनन करो")) return new Intent(Action.MINE_ORE, "");
        if (contains(s, "farm", "harvest", "crop kato", "fasal kato", "wheat kato", "farming", "फसल काट")) return new Intent(Action.FARM_CROPS, "");
        if (contains(s, "build", "make a house", "ghar banao", "trap", "pvp", "fight", "craft", "खेत बनाओ", "घर बनाओ")) {
            String label = contains(s, "trap") ? "trap building" : contains(s, "pvp", "fight") ? "PvP combat" : contains(s, "craft") ? "crafting" : "building";
            return new Intent(Action.UNSUPPORTED, label);
        }
        return new Intent(Action.CHAT, "");
    }

    private static boolean contains(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }
}
