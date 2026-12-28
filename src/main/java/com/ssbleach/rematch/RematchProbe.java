package com.ssbleach.rematch;

import com.ssbleach.hollow.Hollow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Lets the tests in. Left out of the finished jar. */
public final class RematchProbe {
    private RematchProbe() {
    }

    public static CompoundTag tag(ServerPlayer sp) {
        return Rematches.tag(sp);
    }

    public static boolean start(ServerPlayer sp, int boss, int level) {
        return Rematches.start(sp, boss, level);
    }

    public static boolean twist(Hollow m, int which, int level) {
        return Twists.go(m, which, level);
    }

    public static int waiting() {
        return Twists.waiting();
    }

    public static void clear() {
        Twists.clear();
    }

    public static void apply(ServerPlayer sp) {
        Lessons.apply(sp);
    }

    public static void won(ServerPlayer sp, int boss, int level, int ticks) {
        Rematches.won(sp, boss, level, ticks);
    }

    public static int falls(Hollow m) {
        return m.getPersistentData().getCompound("ssbleach_rematch").getInt("falls");
    }
}
