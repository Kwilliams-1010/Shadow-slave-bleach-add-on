package com.ssbleach.client;

/** Turns it off, to see what it saves. Left out of the jar. */
public final class CardProbe {
    private CardProbe() {
    }

    public static void off(boolean yes) {
        Card.off = yes;
    }
}
