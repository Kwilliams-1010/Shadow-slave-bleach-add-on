package com.ssbleach.watch;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Lets the self test look at what the Long Watch keeps to itself. */
public final class WatchProbe {
    private WatchProbe() {
    }

    public static void run(BiConsumer<String, Boolean> check, ServerLevel w) {
        for (BlockPos p : Watch.door()) {
            w.getChunk(p);
        }
        w.getChunk(Watch.BELL);
        w.getChunk(BlockPos.containing(Watch.LENS));
        BlockPos any = Watch.door().get(0);
        check.accept("the stairs are barred and the bell hangs beside them", w.getBlockState(any).is(com.ssbleach.hueco.ModBlocks.WATCH_SEAL.get()) && w.getBlockState(Watch.BELL).is(com.ssbleach.hueco.ModBlocks.WATCH_BELL.get()));
        boolean lens = false;
        for (int y = -4; y <= 1; y++) {
            lens |= w.getBlockState(BlockPos.containing(Watch.LENS).above(y)).is(com.ssbleach.hueco.ModBlocks.GREAT_LENS.get());
        }
        check.accept("the great lens stands in the crown", lens);
        WatchState s = WatchState.of(w);
        s.open = s.beaten = true;
        for (BlockPos p : Watch.door()) {
            w.removeBlock(p, false);
        }
        s.quiet = LongWatch.RESET + 40;
        LongWatch.look(w);
        check.accept("once it's quiet the bars come back", !s.open && !s.beaten && !w.getBlockState(any).isAir());
        int shut = 0;
        for (int z = 141; z > 24; z--) {
            boolean way = false;
            for (int x = -4; x <= 4; x++) {
                way |= solid(x, Watch.GROUND - 1, z) && !solid(x, Watch.GROUND, z) && !solid(x, Watch.GROUND + 1, z);
            }
            if (!way) {
                shut++;
                com.ssbleach.SsBleach.LOG.info("[dbg] no way at z {}", z);
            }
        }
        check.accept("you can walk the whole causeway: " + shut, shut == 0);
        check.accept("the light stays on the causeway", java.util.stream.LongStream.range(0, 4000).allMatch(t -> Watch.onTheCauseway(LongWatch.light(t).add(0, 1, 0))));
    }

    private static boolean solid(int x, int y, int z) {
        BlockState s = Watch.at(x, y, z);
        return s != null && !s.isAir();
    }
}
