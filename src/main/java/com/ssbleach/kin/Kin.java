package com.ssbleach.kin;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What somebody is, apart from which Aspect they have. Saved by name, so the order can change. */
public enum Kin {
    NONE(0xAAAAAA), REAPER(0x8FC8FF), HOLLOW(0x9BE8B0), UNMASKED(0x7C9CFF), WAKEFUL(0xFFC2D2), KEEPSAKER(0xFFD27A), BEARER(0xFFBE5C);

    /** How many of them anybody can simply choose. A Maskbearer has to earn it. */
    public static final int OPEN = 5;

    /** Three deeds for each, and how many times each has to be done. */
    private static final int[][] DEEDS = {{0, 0, 0}, {15, 5, 1}, {20, 15, 2}, {3, 15, 1}, {40, 5, 15}, {1, 20, 300}, {10, 30, 1}};
    public final int color;

    Kin(int color) {
        this.color = color;
    }

    public static Kin named(String s) {
        for (Kin k : values()) {
            if (k.name().equalsIgnoreCase(s)) {
                return k;
            }
        }
        return NONE;
    }

    public static Kin at(int i) {
        return i > 0 && i < values().length ? values()[i] : NONE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return "kin.ssbleach." + id();
    }

    public Component title() {
        return Component.translatable(key()).withStyle(s -> s.withColor(color));
    }

    public int needs(int deed) {
        return DEEDS[ordinal()][deed];
    }

    /** What the quiz thinks you are, from its first six answers. Only ever a suggestion. */
    public static Kin suggest(byte[] a) {
        int[] p = new int[values().length];
        Kin[][] by = {{REAPER, WAKEFUL, HOLLOW, KEEPSAKER}, {HOLLOW, UNMASKED, WAKEFUL, REAPER}, {UNMASKED, WAKEFUL, REAPER, KEEPSAKER}, {HOLLOW, KEEPSAKER, UNMASKED, REAPER}, {WAKEFUL, HOLLOW, KEEPSAKER, UNMASKED}, {HOLLOW, KEEPSAKER, REAPER, WAKEFUL}};
        int best = 1;
        for (int q = 0; q < Math.min(a.length, by.length); q++) {
            p[by[q][Math.floorMod(a[q], 4)].ordinal()]++;
        }
        for (int i = 2; i < p.length; i++) {
            best = p[i] > p[best] ? i : best;
        }
        return values()[best];
    }
}
