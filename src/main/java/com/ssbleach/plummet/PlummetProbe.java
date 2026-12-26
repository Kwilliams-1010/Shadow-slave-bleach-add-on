package com.ssbleach.plummet;

import com.ssbleach.hueco.ModBlocks;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lets the self test look at what the Plummet keeps to itself. */
public final class PlummetProbe {
    private PlummetProbe() {
    }

    private static boolean solid(int x, int y, int z) {
        return y >= ShaftShape.LOW && !ShaftShape.at(x, y, z).isAir();
    }

    /** @return the height you'd stand at here, near this one, or -999 */
    private static int stand(int x, int y, int z) {
        for (int d : new int[] {0, -1, 1, -2, 2}) {
            if (solid(x, y + d - 1, z) && !solid(x, y + d, z) && !solid(x, y + d + 1, z)) {
                return y + d;
            }
        }
        return -999;
    }

    public static void run(BiConsumer<String, Boolean> check, ServerLevel w) {
        // the whole ledge, a step at a time
        int blocked = 0, steep = 0, was = ShaftShape.START;
        for (double t = 0.01; t < ShaftShape.TURNS - 0.005; t += 0.0035) {
            int best = -999;
            for (double r = 27; r <= 35; r += 1) {
                Vec3 p = ShaftShape.on(t, r);
                boolean bars = Math.abs(t % 1 - ShaftShape.GATE) < 0.012;
                int h = bars ? (int) p.y : stand((int) Math.floor(p.x), (int) p.y, (int) Math.floor(p.z));
                if (h > -999 && (best == -999 || Math.abs(h - was) < Math.abs(best - was))) {
                    best = h;
                }
            }
            if (best == -999) {
                blocked++;
                com.ssbleach.SsBleach.LOG.info("[dbg] no way at {}", t);
            } else {
                steep += Math.abs(best - was) > 1 ? 1 : 0;
                was = best;
            }
        }
        check.accept("you can walk all the way down: " + blocked + " " + steep, blocked == 0 && steep == 0 && was == ShaftShape.FLOOR);
        for (int n = 0; n < ShaftShape.TURNS; n++) {
            Vec3 way = ShaftShape.on(n + ShaftShape.CHAMBER, 41), cell = ShaftShape.on(n + ShaftShape.CELL, 41);
            check.accept("the chambers on turn " + (n + 1) + " are open", stand((int) Math.floor(way.x), (int) way.y, (int) Math.floor(way.z)) > 0 && stand((int) Math.floor(cell.x), (int) cell.y, (int) Math.floor(cell.z)) > 0);
            w.getChunk(ShaftShape.weight(n));
            w.getChunk(ShaftShape.scales(n));
            BlockState a = w.getBlockState(ShaftShape.weight(n)), b = w.getBlockState(ShaftShape.scales(n));
            check.accept("weight, scales and bars " + (n + 1), a.is(ModBlocks.IRON_WEIGHT.get()) && a.getValue(Laden.FULL) && b.is(ModBlocks.SCALES.get()) && !b.getValue(Laden.FULL) && ShaftShape.bars(n).size() > 60);
            for (BlockPos p : ShaftShape.bars(n)) {
                w.getChunk(p);
                w.removeBlock(p, false);
            }
        }
        long posts = ShaftShape.posts().stream().filter(p -> {
            BlockPos q = BlockPos.containing(p.at());
            return solid(q.getX(), q.getY() - 1, q.getZ()) && !solid(q.getX(), q.getY(), q.getZ()) && !solid(q.getX(), q.getY() + 2, q.getZ());
        }).count();
        check.accept("every post is somewhere you can stand: " + posts, posts == ShaftShape.posts().size());
        ShaftState s = ShaftState.of(w);
        s.out = 7;
        s.beaten = true;
        s.quiet = Plummet.RESET + 40;
        Plummet.look(w);
        check.accept("once it's quiet the gates shut again", s.out == 0 && !s.beaten && ShaftShape.bars(1).stream().allMatch(p -> w.getBlockState(p).is(ModBlocks.FETTER_BARS.get())));
        Vec3 hurt = new Vec3(18.5, ShaftShape.FLOOR, 0.5);
        w.getChunk(BlockPos.containing(hurt));
        Plummet.crack(w, hurt, 3);
        boolean hot = w.getBlockState(BlockPos.containing(hurt).below()).is(ModBlocks.HOT_CINDER.get());
        Plummet.cool(w, hurt, 4);
        check.accept("the floor breaks and heals", hot && w.getBlockState(BlockPos.containing(hurt).below()) == ShaftShape.at(18, ShaftShape.FLOOR - 1, 0));
    }
}
