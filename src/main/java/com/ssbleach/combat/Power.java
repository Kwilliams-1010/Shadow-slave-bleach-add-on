package com.ssbleach.combat;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import net.minecraft.world.entity.player.Player;

/** How much a soul's rank strengthens the add-on's powers. */
public final class Power {
    /** How strong all of it is at the start of the story, and how much each chapter adds. Every Aspect, release, art and race power turns with these. */
    public static final float START = 1.2f, CHAPTER = 0.1f;

    private Power() {
    }

    /** 0 at Dormant (or lower), 1 at Awakened, up to 6 at Divine and above. */
    public static int steps(Player p) {
        Rank r = PlayerSoulApi.rank(p);
        return clampSteps(r.ordinal() - Rank.SLEEPER.ordinal());
    }

    public static float scale(Player p) {
        return scaleFor(steps(p)) * (START + CHAPTER * com.ssbleach.realm.Ladder.chapter(p));
    }

    static int clampSteps(int steps) {
        return Math.max(0, Math.min(6, steps));
    }

    /** A quarter of what it is at Dormant, again, for each rank above that. */
    static float scaleFor(int steps) {
        return 1f + 0.25f * clampSteps(steps);
    }
}
