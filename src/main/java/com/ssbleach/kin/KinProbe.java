package com.ssbleach.kin;

import com.ssbleach.realm.Realms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Lets the tests reach what the races keep to themselves. */
public final class KinProbe {
    private KinProbe() {
    }

    public static void become(ServerPlayer sp, Kin k) {
        Kindred.become(sp, k);
    }

    public static void forget(ServerPlayer sp) {
        Kindred.forget(sp);
    }

    public static int look(ServerPlayer sp) {
        return Kindred.look(sp);
    }

    public static void rested(ServerPlayer sp) {
        Realms.kept(sp).getCompound("ssbleach_kin").remove("rest");
    }

    public static void refresh(ServerPlayer sp) {
        Kindred.refresh(sp);
        Kindred.sync(sp);
    }

    public static void did(ServerPlayer sp, Kin k, int n, int by) {
        Kindred.did(sp, k, n, by);
    }

    /** As if they'd done it by hand. */
    public static void earn(ServerPlayer sp, Kin was) {
        Inside.won(sp, was);
    }

    public static Within facing(ServerPlayer sp) {
        return Inside.facing(sp);
    }

    public static void again(ServerPlayer sp) {
        Kindred.tag(sp).remove("inside_rest");
    }

    public static void formRested(ServerPlayer sp) {
        Kindred.tag(sp).remove("form_rest");
    }

    public static void mask(ServerPlayer sp, int level) {
        Mastery.set(sp, level);
    }

    public static void wear(ServerPlayer sp, int seconds) {
        Mastery.add(sp, seconds);
    }

    public static void maskRested(ServerPlayer sp) {
        Kindred.tag(sp).remove("mask_rest");
    }

    public static boolean mine(ItemStack s, ServerPlayer sp) {
        return Keepsake.mine(s, sp);
    }

    public static boolean ordinary(ItemStack s) {
        return Keepsake.ordinary(s);
    }
}
