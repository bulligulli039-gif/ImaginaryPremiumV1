package me.imaginary.premium;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Safe, allow-listed actions. AI output is validated before any action can run. */
public final class AIIntentParser {
    public enum Action { STOP, FOLLOW, COME, LOOK, WOODCUT, MINE_ORE, FARM_CROPS, BUILD_HOUSE, BUILD_TRAP, CRAFT_BASIC, DEFEND, DUEL, UNSUPPORTED, CHAT }
    public record Intent(Action action, String unsupportedLabel, String targetName, String replyText) {
        public Intent(Action action, String unsupportedLabel) { this(action, unsupportedLabel, "", ""); }
    }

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
        if (contains(s, "build a house", "make a house", "ghar banao", "house banao", "shelter banao", "घर बनाओ")) return new Intent(Action.BUILD_HOUSE, "");
        if (contains(s, "build trap", "trap banao", "trap lagao", "cobweb trap")) return new Intent(Action.BUILD_TRAP, "");
        if (contains(s, "craft", "make planks", "sticks banao", "crafting table", "item banao")) return new Intent(Action.CRAFT_BASIC, "");
        if (contains(s, "defend me", "protect me", "mobs se bachao", "mob ko maro", "attack mob", "mere liye fight")) return new Intent(Action.DEFEND, "");
        if (contains(s, "pvp", "fight player", "attack player", "duel")) return new Intent(Action.UNSUPPORTED, "duel start karne ke liye /imaginary duel <player> use karo");
        return new Intent(Action.CHAT, "");
    }

    /** Reads only known action names and a short Minecraft username from model JSON. */
    public static Intent fromAI(String json) {
        String action = field(json, "action").toUpperCase(Locale.ROOT);
        String target = field(json, "target").replaceAll("[^A-Za-z0-9_]", "");
        String reply = field(json, "reply");
        try {
            Action parsed = Action.valueOf(action);
            if (parsed == Action.UNSUPPORTED || parsed == Action.CHAT) return new Intent(Action.CHAT, "", "", reply);
            if (parsed == Action.DUEL && target.isBlank()) return new Intent(Action.CHAT, "", "", "Duel ke liye player ka exact username bolo.");
            return new Intent(parsed, "", target, reply);
        } catch (IllegalArgumentException ex) {
            return new Intent(Action.CHAT, "", "", reply);
        }
    }

    private static String field(String json, String key) {
        Matcher m = Pattern.compile("\\"" + key + "\\"\\s*:\\s*\\"((?:\\\\\\"|[^\\"])*)\\"", Pattern.CASE_INSENSITIVE).matcher(json);
        return m.find() ? m.group(1).replace("\\\"", "\"").replace("\\n", " ") : "";
    }
    private static boolean contains(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }
}
