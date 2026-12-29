package com.ssbleach.plummet;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What the Plummet remembers. */
final class ShaftState extends SavedData {
    int out;
    boolean beaten;
    /** Whether the rails are up. They weren't, once. */
    boolean railed;
    int quiet;
    long seen;
    final Map<String, Long> since = new HashMap<>();

    static ShaftState of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(ShaftState::read, ShaftState::new, "ssbleach_plummet");
    }

    private static ShaftState read(CompoundTag t) {
        ShaftState s = new ShaftState();
        s.out = t.getInt("out");
        s.beaten = t.getBoolean("beaten");
        s.railed = t.getBoolean("railed");
        s.quiet = t.getInt("quiet");
        s.seen = t.getLong("seen");
        CompoundTag k = t.getCompound("since");
        k.getAllKeys().forEach(n -> s.since.put(n, k.getLong(n)));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("out", out);
        t.putBoolean("beaten", beaten);
        t.putBoolean("railed", railed);
        t.putInt("quiet", quiet);
        t.putLong("seen", seen);
        CompoundTag k = new CompoundTag();
        since.forEach(k::putLong);
        t.put("since", k);
        return t;
    }
}
