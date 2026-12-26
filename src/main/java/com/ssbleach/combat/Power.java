package com.ssbleach.combat;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import net.minecraft.world.entity.player.Player;

/** How much a soul's rank strengthens the add-on's powers. */
public final class Power {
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

    /** +25% for each rank above Dormant. */
    static float scaleFor(int steps) {
        return 1f + 0.25f * clampSteps(steps);
    }
}
