package com.ssbleach.combat;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import net.minecraft.world.entity.player.Player;

/** How much a soul's rank strengthens the add-on's powers. */
public final class Power {
    /** How strong all of it is: turn this and every Aspect, release, art and race power turns with it. */
    public static final float STRENGTH = 1.5f;

    private Power() {
    }

    /** 0 at Dormant (or lower), 1 at Awakened, up to 6 at Divine and above. */
    public static int steps(Player p) {
        Rank r = PlayerSoulApi.rank(p);
        return clampSteps(r.ordinal() - Rank.SLEEPER.ordinal());
    }

    public static float scale(Player p) {
        return scaleFor(steps(p));
    }

    static int clampSteps(int steps) {
        return Math.max(0, Math.min(6, steps));
    }

    /** A quarter of what it is at Dormant, again, for each rank above that. */
    static float scaleFor(int steps) {
        return STRENGTH * (1f + 0.25f * clampSteps(steps));
    }
}
