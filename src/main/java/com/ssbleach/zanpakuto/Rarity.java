package com.ssbleach.zanpakuto;

import java.util.Locale;
import net.minecraft.world.item.ItemStack;

/**
 * How seldom a blade like this is born. It follows from the name, so blades from before there was such a thing have one as well.
 * It's for show: a rare blade shines and has scenes of its own, but it doesn't cut any deeper.
 */
public enum Rarity {
    STEADY(0xAEB6C2, 60), RADIANT(0x8FD0FF, 80), AGELESS(0xFFC861, 110);

    /** Out of a thousand. */
    static final int AGELESS_IN = 40, RADIANT_IN = 180;

    public final int color;
    /** How many ticks its scene runs. */
    public final int scene;

    Rarity(int color, int scene) {
        this.color = color;
        this.scene = scene;
    }

    public static Rarity of(Zanpakuto z) {
        long h = z.name().hashCode() * 0x9E3779B97F4A7C15L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        int roll = (int) Math.floorMod(h ^ h >>> 32, 1000L);
        return roll < AGELESS_IN ? AGELESS : roll < AGELESS_IN + RADIANT_IN ? RADIANT : STEADY;
    }

    /** A blade that was finished in the Falling Palace is never ordinary, however it was born. */
    public static Rarity of(ItemStack s) {
        Zanpakuto z = ZanpakutoItem.of(s);
        if (z == null) {
            return STEADY;
        }
        Rarity r = of(z);
        return r == STEADY && ZanpakutoItem.finished(s) ? RADIANT : r;
    }

    public String key() {
        return "zanpakuto.ssbleach.rarity." + name().toLowerCase(Locale.ROOT);
    }
}
