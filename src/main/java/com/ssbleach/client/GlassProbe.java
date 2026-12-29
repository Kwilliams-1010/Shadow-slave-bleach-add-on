package com.ssbleach.client;

/** Lets a test look at one page of the glass. Left out of the finished jar. */
public final class GlassProbe {
    private GlassProbe() {
    }

    public static void pick(int boss, int level) {
        GlassScreen.pick(boss, level);
    }

    public static float sky() {
        return Domain.strength();
    }
}
