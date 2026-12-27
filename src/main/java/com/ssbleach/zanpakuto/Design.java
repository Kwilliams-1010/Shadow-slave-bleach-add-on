package com.ssbleach.zanpakuto;

import java.util.Random;

/**
 * How one blade looks beyond its element and style. It all follows from the blade's name, which nobody else in the
 * world has, so older blades have a design too and nothing extra is saved.
 *
 * @param grain    the pattern in the folded steel
 * @param carving  how the element's engraving is laid out along the blade
 * @param cut      the pattern engraved in the guard
 * @param weave    how the grip is wrapped
 * @param fittings colour of the guard, collar and pommel
 * @param wrap     colour of the grip
 * @param inlay    colour set into the engraving
 * @param arm      which of its style's two weapons it turns into when it's released
 * @param size     how long it is next to others of its kind, 1 being the middle
 */
public record Design(int grain, int carving, int cut, int weave, int fittings, int wrap, int inlay, int arm, float size) {
    public static final int GRAINS = 6, CARVINGS = 4, CUTS = 8, WEAVES = 6, ARMS = 2;
    public static final float SHORT = 0.88f, LONG = 1.14f;
    /** Gold, silver, copper, black iron, rose gold, old bronze, pale steel-blue. */
    private static final int[] METALS = {0xF2CE78, 0xEEF1F6, 0xDB8E62, 0x5C6070, 0xF0B4A8, 0xA98C5A, 0xB9CCE2};

    public static Design of(Zanpakuto z) {
        Random r = new Random(z.name().hashCode() * 0x9E3779B97F4A7C15L + z.color() + z.look() * 0xC2B2AE3D27D4EB4FL);
        r.nextInt();
        int metal = METALS[r.nextInt(METALS.length)];
        float[] c = hsv(z.color());
        // The grip is a neighbour of the blade's colour, its opposite, or a deep dark version of it.
        float turn = switch (r.nextInt(4)) {
            case 0 -> 0.5f;
            case 1 -> 0.09f + r.nextFloat() * 0.08f;
            case 2 -> -0.09f - r.nextFloat() * 0.08f;
            default -> 0;
        };
        int wrap = rgb(c[0] + turn, 0.35f + 0.5f * r.nextFloat(), 0.3f + 0.5f * r.nextFloat());
        int inlay = rgb(c[0] + (r.nextFloat() - 0.5f) * 0.16f + (r.nextInt(3) == 0 ? 0.5f : 0), Math.min(0.75f, c[1] * 0.8f + 0.15f), 1);
        return new Design(r.nextInt(GRAINS), r.nextInt(CARVINGS), r.nextInt(CUTS), r.nextInt(WEAVES), metal, wrap, inlay, r.nextInt(ARMS), SHORT + (LONG - SHORT) * r.nextFloat());
    }

    static float[] hsv(int rgb) {
        return java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
    }

    static int rgb(float h, float s, float v) {
        return java.awt.Color.HSBtoRGB(h, Math.max(0, Math.min(1, s)), Math.max(0, Math.min(1, v))) & 0xFFFFFF;
    }
}
