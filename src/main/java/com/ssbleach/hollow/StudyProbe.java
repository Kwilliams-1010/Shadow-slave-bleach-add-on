package com.ssbleach.hollow;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;

/** Lets the tests in. Left out of the finished jar. */
public final class StudyProbe {
    private StudyProbe() {
    }

    public static void teach(Mob m, ServerPlayer p, Study.Way w, float share) {
        Study.teach(m, p, w, share);
    }

    public static void forget(Mob m) {
        Study.forget(m);
    }

    public static Study.Way read(Mob m, ServerPlayer p) {
        return Study.read(m, p);
    }

    public static Study.Way way(DamageSource s) {
        return Study.way(s);
    }

    public static void answer(Mob m, ServerPlayer p, Study.Way w) {
        Study.answer(m, p, w);
    }
}
