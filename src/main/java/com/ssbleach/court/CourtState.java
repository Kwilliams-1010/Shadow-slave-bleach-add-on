package com.ssbleach.court;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What the court remembers: which lamps are out, which guards have fallen and when, and which chests are empty. */
final class CourtState extends SavedData {
    /** One bit for each lamp that's out. */
    int out;
    /** Kazoe is dead, and won't be back until the lamps are lit again. */
    boolean beaten;
    /** Ticks since anybody was in the north hall, and when anybody was last here at all. */
    int quiet;
    long seen;
    final Map<String, Long> since = new HashMap<>();

    static CourtState of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(CourtState::read, CourtState::new, "ssbleach_court");
    }

    private static CourtState read(CompoundTag t) {
        CourtState s = new CourtState();
        s.out = t.getInt("out");
        s.beaten = t.getBoolean("beaten");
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
        t.putInt("quiet", quiet);
        t.putLong("seen", seen);
        CompoundTag k = new CompoundTag();
        since.forEach(k::putLong);
        t.put("since", k);
        return t;
    }
}
