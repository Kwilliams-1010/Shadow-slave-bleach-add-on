package com.ssbleach.zanpakuto;

import static com.ssbleach.zanpakuto.Element.*;

/**
 * The six questions. The first four weigh the elements (2 points and 1 point per answer), the fifth picks the style
 * and the sixth the trait. The words are in the language file: quiz.ssbleach.q1, quiz.ssbleach.q1.a1 and so on.
 */
public final class Quiz {
    public static final int QUESTIONS = 6;
    public static final int ANSWERS = 4;

    private static final Element[][][] WEIGHTS = {
            {{FLAME, STORM}, {ICE, MOON}, {SHADOW, BLOOD}, {WIND, STONE}},
            {{STORM, WIND}, {STONE, ICE}, {MOON, SHADOW}, {BLOOD, FLAME}},
            {{FLAME, BLOOD}, {ICE, SHADOW}, {MOON, STONE}, {WIND, STORM}},
            {{SHADOW, MOON}, {STORM, FLAME}, {BLOOD, ICE}, {STONE, WIND}}};

    private Quiz() {
    }

    public static boolean valid(byte[] answers) {
        if (answers == null || answers.length != QUESTIONS) {
            return false;
        }
        for (byte a : answers) {
            if (a < 0 || a >= ANSWERS) {
                return false;
            }
        }
        return true;
    }

    /** The strongest element. A tie goes to whichever the seed favours, so it isn't always the same one. */
    static Element element(byte[] answers, long seed) {
        int[] points = new int[Element.values().length];
        for (int q = 0; q < WEIGHTS.length; q++) {
            Element[] w = WEIGHTS[q][answers[q]];
            points[w[0].ordinal()] += 2;
            points[w[1].ordinal()] += 1;
        }
        int start = (int) Math.floorMod(seed, (long) points.length);
        int best = start;
        for (int i = 1; i < points.length; i++) {
            int at = (start + i) % points.length;
            if (points[at] > points[best]) {
                best = at;
            }
        }
        return Element.values()[best];
    }

    /** Each answer suits two of them, and the seed says which. */
    static Style style(byte[] answers, long seed) {
        Style s = Style.values()[answers[4]];
        return (seed * 0x9E3779B97F4A7C15L >>> 40 & 1) == 0 ? s : s.twin();
    }

    static Trait trait(byte[] answers) {
        return Trait.values()[answers[5]];
    }
}
