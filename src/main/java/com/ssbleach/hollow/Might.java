package com.ssbleach.hollow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;

/**
 * How much of a blow a boss feels. The game won't let anything have more than 1024 health, so past that they're made of harder stuff instead.
 * What a boss loses when its weak spot breaks doesn't come through here: that stays worth going for.
 */
public final class Might {
    public static final float FISHER = 2.7f, SHIROTSUNO = 3, KAZOE = 3.3f, MERIDIAN = 3.4f, OMOSHI = 3.6f, TOI = 3.9f, HITOTSU = 3.35f, KUDAKI = 3.75f, MIRRORED = 1.6f;
    /** Each player after the first makes it this much harder again. */
    static final float FRIEND = 0.35f;
    static final double NEAR = 64;
    static final int MOST = 5;

    private Might() {
    }

    /** @return what to multiply a blow by */
    public static float felt(Mob boss, DamageSource s, float tough) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(boss.level() instanceof ServerLevel w)) {
            return 1;
        }
        long here = w.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(boss) < NEAR * NEAR).count();
        int n = (int) Math.max(1, Math.min(MOST, here));
        return Study.felt(boss, s, n) / com.ssbleach.rematch.Rematches.more(Math.max(1, com.ssbleach.rematch.Rematches.level(boss))) / (tough * (1 + FRIEND * (n - 1)));
    }
}
