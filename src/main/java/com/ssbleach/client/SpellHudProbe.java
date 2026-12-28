package com.ssbleach.client;

/** Presses the key for the tests. Left out of the jar. */
public final class SpellHudProbe {
    public static void pick(com.ssbleach.magic.Spell s) {
        SpellHud.choose(s);
    }

    public static void hold(boolean down) {
        MoveHud.spells = true;
        ClientKin.ART.setDown(down);
    }

    private SpellHudProbe() {
    }
}
