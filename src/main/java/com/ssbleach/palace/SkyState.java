package com.ssbleach.palace;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** What the Falling Palace remembers: who fell when, and which chests were emptied. */
final class SkyState extends SavedData {
    boolean beaten;
    int quiet;
    final Map<String, Long> since = new HashMap<>();

    static SkyState of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(SkyState::read, SkyState::new, "ssbleach_palace");
    }

    private static SkyState read(CompoundTag t) {
        SkyState s = new SkyState();
        s.beaten = t.getBoolean("beaten");
        s.quiet = t.getInt("quiet");
        CompoundTag k = t.getCompound("since");
        k.getAllKeys().forEach(n -> s.since.put(n, k.getLong(n)));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("beaten", beaten);
        t.putInt("quiet", quiet);
        CompoundTag k = new CompoundTag();
        since.forEach(k::putLong);
        t.put("since", k);
        return t;
    }
}
