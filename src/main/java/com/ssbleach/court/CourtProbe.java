package com.ssbleach.court;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Lets the self test look at what the court keeps to itself. */
public final class CourtProbe {
    private CourtProbe() {
    }

    public static void run(BiConsumer<String, Boolean> check, ServerLevel w) {
        for (BlockPos p : Court.LAMPS) {
            w.getChunk(p);
        }
        w.getChunk(new BlockPos(0, 64, Court.DOOR));
        check.accept("three lamps are lit and the door is shut", w.getBlockState(Court.LAMPS[0]).getValue(TallyLamp.LIT) && w.getBlockState(Court.LAMPS[1]).getValue(TallyLamp.LIT) && w.getBlockState(Court.LAMPS[2]).getValue(TallyLamp.LIT) && !w.getBlockState(new BlockPos(0, 65, Court.DOOR)).isAir());
        CourtState s = CourtState.of(w);
        s.out = 7;
        s.beaten = true;
        s.quiet = CourtOfZero.RELIGHT + 40;
        for (BlockPos p : Court.door()) {
            w.removeBlock(p, false);
        }
        CourtOfZero.look(w);
        check.accept("once it's quiet the lamps are lit again and the door comes back", s.out == 0 && !s.beaten && !w.getBlockState(new BlockPos(2, 69, Court.DOOR)).isAir());
        long doorways = 0;
        for (int z = 113; z > -60; z--) { // you can walk straight in, right up to the seat, apart from the lamp, the heap of sand and the door
            boolean known = Math.abs(z - Court.SOUTH) < 16 || z == Court.DOOR;
            doorways += !known && (Court.at(2, 65, z) != null && Math.abs(z - Court.DOOR) > 1 && !Court.at(2, 65, z).is(com.ssbleach.hueco.ModBlocks.FALLING_SAND.get())) ? 1 : 0;
        }
        check.accept("nothing blocks the way in: " + doorways, doorways == 0);
        s.since.put("post3", 77L);
        check.accept("the court remembers its fallen", s.save(new net.minecraft.nbt.CompoundTag()).getCompound("since").getLong("post3") == 77L);
        s.since.remove("post3");
    }
}
