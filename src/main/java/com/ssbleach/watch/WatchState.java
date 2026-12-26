package com.ssbleach.watch;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What the Long Watch remembers. */
final class WatchState extends SavedData {
    boolean open, beaten;
    int quiet;
    long seen;
    final Map<String, Long> since = new HashMap<>();

    static WatchState of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(WatchState::read, WatchState::new, "ssbleach_watch");
    }

    private static WatchState read(CompoundTag t) {
        WatchState s = new WatchState();
        s.open = t.getBoolean("open");
        s.beaten = t.getBoolean("beaten");
        s.quiet = t.getInt("quiet");
        s.seen = t.getLong("seen");
        CompoundTag k = t.getCompound("since");
        k.getAllKeys().forEach(n -> s.since.put(n, k.getLong(n)));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("open", open);
        t.putBoolean("beaten", beaten);
        t.putInt("quiet", quiet);
        t.putLong("seen", seen);
        CompoundTag k = new CompoundTag();
        since.forEach(k::putLong);
        t.put("since", k);
        return t;
    }
}
