package me.imaginary.premium;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class NameGenerator {
    private static final Random RANDOM = new Random();
    private static final Set<String> USED_NAMES = new HashSet<>();
    private static final String[] PREFIXES = {"Shadow","Dark","Mystic","Ghost","Silent","Cyber","Neo","Storm","Frost","Night","Pixel","Royal"};
    private static final String[] SUFFIXES = {"X","Pro","Wolf","Soul","Nova","Blade","King","Craft","Rider","Hunter","Star","Legend"};

    private NameGenerator() {}

    public static synchronized String generate() {
        for (int i = 0; i < 1000; i++) {
            String name = PREFIXES[RANDOM.nextInt(PREFIXES.length)] + SUFFIXES[RANDOM.nextInt(SUFFIXES.length)];
            if (USED_NAMES.add(name)) return name;
        }
        return "Imaginary" + System.nanoTime();
    }

    public static synchronized void release(String name) {
        USED_NAMES.remove(name);
    }
}
