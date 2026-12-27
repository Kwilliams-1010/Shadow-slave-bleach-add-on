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

    public static boolean mine(ItemStack s, ServerPlayer sp) {
        return Keepsake.mine(s, sp);
    }

    public static boolean ordinary(ItemStack s) {
        return Keepsake.ordinary(s);
    }
}
