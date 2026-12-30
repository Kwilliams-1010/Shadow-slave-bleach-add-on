package com.ssbleach.nine;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What either place remembers. */
final class NineState extends SavedData {
    /** The hall: how far the line has got (0 is nobody yet), and who has sat down. The room: which pieces have been picked up. */
    int stage, bits;
    boolean beaten;
    long seen, clock;
    int quiet;
    final Map<String, Long> since = new HashMap<>();

    static NineState of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(NineState::read, NineState::new, "ssbleach_nine");
    }

    private static NineState read(CompoundTag t) {
        NineState s = new NineState();
        s.stage = t.getInt("stage");
        s.bits = t.getInt("bits");
        s.beaten = t.getBoolean("beaten");
        s.seen = t.getLong("seen");
        s.clock = t.getLong("clock");
        s.quiet = t.getInt("quiet");
        CompoundTag k = t.getCompound("since");
        k.getAllKeys().forEach(n -> s.since.put(n, k.getLong(n)));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("stage", stage);
        t.putInt("bits", bits);
        t.putBoolean("beaten", beaten);
        t.putLong("seen", seen);
        t.putLong("clock", clock);
        t.putInt("quiet", quiet);
        CompoundTag k = new CompoundTag();
        since.forEach(k::putLong);
        t.put("since", k);
        return t;
    }
}
