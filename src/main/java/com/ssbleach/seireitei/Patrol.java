package com.ssbleach.seireitei;

import com.ssbleach.hollow.Hollow;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** A job from the captain that can be done again every day: put down some Hollows, anywhere. */
public final class Patrol {
    public static final int NEED = 8, SHARDS = 6, DUST = 4;
    private static final int DAY = 24000;
    private static final String KEY = "ssbleach_patrol";

    private Patrol() {
    }

    private static CompoundTag of(ServerPlayer sp) {
        return Realms.kept(sp).getCompound(KEY);
    }

    private static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    private static boolean resting(ServerPlayer sp) {
        CompoundTag t = of(sp);
        return t.contains("done") && now(sp) - t.getLong("done") < DAY;
    }

    static Component label(ServerPlayer sp) {
        String k = "talk.ssbleach.captain.ask.patrol";
        CompoundTag t = of(sp);
        if (!t.getBoolean("on")) {
            return Component.translatable(k);
        }
        int n = t.getInt("killed");
        return n >= NEED ? Component.translatable(k + ".done") : Component.translatable(k + ".on", n, NEED);
    }

    static Component ask(ServerPlayer sp) {
        String k = "talk.ssbleach.captain.patrol.";
        CompoundTag t = of(sp);
        if (!t.getBoolean("on")) {
            if (resting(sp)) {
                long left = DAY - (now(sp) - t.getLong("done"));
                return Component.translatable(k + "later", Math.max(1, left / 1200));
            }
            t = new CompoundTag();
            t.putBoolean("on", true);
            Realms.kept(sp).put(KEY, t);
            return Component.translatable(k + "go", NEED, SHARDS, DUST);
        }
        if (t.getInt("killed") < NEED) {
            return Component.translatable(k + "more", NEED - t.getInt("killed"));
        }
        CompoundTag done = new CompoundTag();
        done.putLong("done", now(sp));
        Realms.kept(sp).put(KEY, done);
        Pay.give(sp, ModItems.MASK_SHARD.get(), SHARDS);
        Pay.give(sp, ModItems.REISHI_DUST.get(), DUST);
        return Component.translatable(k + "paid", SHARDS, DUST);
    }

    static void killed(ServerPlayer sp, LivingEntity what) {
        CompoundTag t = of(sp);
        if (what instanceof Hollow && t.getBoolean("on") && t.getInt("killed") < NEED) {
            t.putInt("killed", t.getInt("killed") + 1);
            sp.displayClientMessage(t.getInt("killed") < NEED ? Component.translatable("talk.ssbleach.patrol.count", t.getInt("killed"), NEED) : Component.translatable("talk.ssbleach.patrol.ready"), true);
        }
    }
}
