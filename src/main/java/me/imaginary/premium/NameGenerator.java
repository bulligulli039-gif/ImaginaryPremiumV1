package me.imaginary.premium;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class NameGenerator {
    private static final Random RANDOM = new Random();
    private static final Set<String> USED_NAMES = new HashSet<>();
    private static final String[] PREFIXES = {"Cyber", "Shadow", "Dark", "Mystic", "Ghost", "Silent", "Neo", "Storm", "Frost", "Night", "Pixel", "Royal"};
    private static final String[] SUFFIXES = {"Rider", "Wolf", "Soul", "Nova", "Blade", "King", "Craft", "Hunter", "Star", "Legend", "Knight", "Fox"};

    private NameGenerator() {}

    public static synchronized String generate() {
        for (int i = 0; i < 2000; i++) {
            String base = PREFIXES[RANDOM.nextInt(PREFIXES.length)] + SUFFIXES[RANDOM.nextInt(SUFFIXES.length)];
            String name = base.substring(0, Math.min(base.length(), 13)) + (10 + RANDOM.nextInt(90));
            if (USED_NAMES.add(name)) return name;
        }
        return "NPC" + (10000 + RANDOM.nextInt(89999));
    }

    public static synchronized void release(String name) {
        USED_NAMES.remove(name);
    }
}
