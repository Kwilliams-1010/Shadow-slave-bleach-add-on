package com.ssbleach.magic;

import net.minecraft.server.level.ServerPlayer;

/** Lets the tests look inside. Left out of the jar. */
public final class SpellProbe {
    public static void learn(ServerPlayer sp, Spell s) { Spells.learn(sp, s); }
    public static void rest(ServerPlayer sp) { for (Spell s : Spell.values()) { Spells.tag(sp).remove("rest_" + s.id()); } Spells.sync(sp); }
    public static void casts(ServerPlayer sp, Spell s, int n) { Spells.tag(sp).putInt("casts_" + s.id(), n); Spells.sync(sp); }
    public static int casts(ServerPlayer sp, Spell s) { return Spells.casts(sp, s); }
    public static int resting(ServerPlayer sp, Spell s) { return Spells.resting(sp, s); }
    public static void forget(ServerPlayer sp) { com.ssbleach.realm.Realms.kept(sp).remove("ssbleach_spells"); Spells.sync(sp); }

    private SpellProbe() {
    }
}
