package com.ssbleach.ichigo;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Ichigo's timers. They live with the soul, so logging out doesn't clear a seal. */
public final class HollowState {
    public static final int SEAL_TICKS = 1200;
    public static final int TAKEOVER_TICKS = 80;
    public static final int TAKEOVER_REST = 1200;
    public static final float TAKEOVER_BELOW = 0.25f;

    private static final String MASK = "mask_until", SEAL = "seal_until", TAKEOVER = "takeover_until", RESTED = "takeover_ready";

    private HollowState() {
    }

    private static CompoundTag data(ServerPlayer sp) {
        return PlayerSoulApi.addonData(sp, SsBleach.ID);
    }

    public static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    static void wearMask(ServerPlayer sp) {
        data(sp).putLong(MASK, com.ssbleach.kin.Mastery.until(sp, now(sp)));
    }

    /** It's theirs now: if it's on, it stays on. */
    public static void stay(ServerPlayer sp) {
        if (masked(sp)) {
            data(sp).putLong(MASK, com.ssbleach.kin.Mastery.EVER);
        }
    }

    public static void loosen(ServerPlayer sp) {
        if (masked(sp)) {
            data(sp).putLong(MASK, Math.min(data(sp).getLong(MASK), now(sp) + com.ssbleach.kin.Mastery.lasts(sp)));
        }
    }

    static void removeMask(ServerPlayer sp) {
        data(sp).remove(MASK);
    }

    static void seal(ServerPlayer sp) {
        data(sp).putLong(SEAL, now(sp) + SEAL_TICKS);
    }

    public static boolean masked(ServerPlayer sp) {
        return data(sp).getLong(MASK) > now(sp);
    }

    /** Ticks of the Final Getsuga's price still to pay. */
    public static long sealLeft(ServerPlayer sp) {
        return Math.max(0, data(sp).getLong(SEAL) - now(sp));
    }

    public static boolean takenOver(ServerPlayer sp) {
        return data(sp).getLong(TAKEOVER) > now(sp);
    }

    /** @return true if the Hollow takes over now */
    static boolean tryTakeOver(ServerPlayer sp) {
        long now = now(sp);
        if (!sp.isAlive() || sp.getAbilities().invulnerable || sp.getHealth() >= sp.getMaxHealth() * TAKEOVER_BELOW || data(sp).getLong(RESTED) > now) {
            return false;
        }
        data(sp).putLong(TAKEOVER, now + TAKEOVER_TICKS);
        data(sp).putLong(RESTED, now + TAKEOVER_TICKS + TAKEOVER_REST);
        return true;
    }
}
