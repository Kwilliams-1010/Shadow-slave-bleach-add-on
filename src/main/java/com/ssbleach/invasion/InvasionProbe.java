package com.ssbleach.invasion;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Lets the tests in. Left out of the finished jar. */
public final class InvasionProbe {
    private InvasionProbe() {
    }

    public static int kinds() {
        return Invasion.Kind.values().length;
    }

    public static String name(int k) {
        return Invasion.Kind.values()[k].name();
    }

    public static String start(ServerPlayer sp, int kind, int tier, int warning) {
        return Invasions.start(sp, Invasion.Kind.values()[kind], tier, warning);
    }

    private static Invasion it() {
        return Invasions.all().isEmpty() ? null : Invasions.all().get(0);
    }

    public static boolean on() {
        return it() != null;
    }

    public static int wave() {
        return on() ? it().wave : -1;
    }

    public static int waves() {
        return on() ? it().waves : -1;
    }

    public static List<Mob> foes() {
        return on() ? List.copyOf(it().foes) : List.of();
    }

    /** Doesn't wait for the next one. */
    public static void hurry() {
        if (on()) {
            it().rest = Math.min(it().rest, 1);
        }
    }

    /** As if nobody had been there for a while. */
    public static void alone() {
        it().empty = Invasion.ALONE + 1;
    }

    public static void stop() {
        List.copyOf(Invasions.all()).forEach(Invasions::end);
    }

    public static CompoundTag tag(ServerPlayer sp) {
        return Invasions.tag(sp);
    }

    public static boolean roll(ServerPlayer sp, float luck) {
        return Invasions.roll(sp, luck);
    }

    public static void look(ServerPlayer sp) {
        Invasions.look(sp);
    }

    public static boolean allowed(int kind, int tier) {
        return Invasion.Kind.values()[kind].least <= tier;
    }

    /** The kinds that come up at this level, over many tries. */
    public static java.util.Set<String> seen(int tier) {
        java.util.Set<String> s = new java.util.TreeSet<>();
        var r = net.minecraft.util.RandomSource.create(5);
        for (int i = 0; i < 200; i++) {
            s.add(Invasions.kind(tier, r).name());
        }
        return s;
    }
}
