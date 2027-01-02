package me.imaginary.premium;

import java.util.Locale;

/** Converts owner chat into a small, allow-listed set of NPC intents. */
public final class AIIntentParser {
    public enum Action { STOP, FOLLOW, COME, LOOK, WOODCUT, MINE_ORE, FARM_CROPS, BUILD_HOUSE, BUILD_TRAP, CRAFT_BASIC, DEFEND, UNSUPPORTED, CHAT }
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
        if (contains(s, "build a house", "make a house", "ghar banao", "house banao", "shelter banao", "घर बनाओ")) return new Intent(Action.BUILD_HOUSE, "");
        if (contains(s, "build trap", "trap banao", "trap lagao", "cobweb trap")) return new Intent(Action.BUILD_TRAP, "");
        if (contains(s, "craft", "make planks", "sticks banao", "crafting table", "item banao")) return new Intent(Action.CRAFT_BASIC, "");
        if (contains(s, "defend me", "protect me", "mobs se bachao", "mob ko maro", "attack mob", "mere liye fight")) return new Intent(Action.DEFEND, "");
        if (contains(s, "pvp", "fight player", "attack player")) return new Intent(Action.UNSUPPORTED, "player-versus-player combat (duel consent system not added yet)");

        return new Intent(Action.CHAT, "");
    }

    private static boolean contains(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }
}
