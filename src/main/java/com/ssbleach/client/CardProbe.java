package com.ssbleach.client;

/** Turns it off, to see what it saves. Left out of the jar. */
public final class CardProbe {
    private CardProbe() {
    }

    public static int at() {
        return Quality.level();
    }

    /** 1 low to 3 high. */
    public static void level(int l) {
        Quality.choose(Quality.Level.values()[l]);
    }

    public static void off(boolean yes) {
        Card.off = yes;
    }
}
