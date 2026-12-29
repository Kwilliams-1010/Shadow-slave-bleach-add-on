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

    /** Everywhere somebody could get to from the way in, on foot, with every gate shut: a jump up is one block, and a drop is any height. */
    public static int[] wander() {
        java.util.ArrayDeque<BlockPos> go = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> been = new java.util.HashSet<>();
        java.util.Map<Long, BlockState[]> columns = new java.util.HashMap<>();
        BlockPos from = BlockPos.containing(ShaftShape.arrival());
        go.add(from);
        been.add(from);
        boolean[] told = new boolean[1];
        java.util.Map<BlockPos, BlockPos> via = new java.util.HashMap<>();
        int over = 0, past = 0, gate = ShaftShape.ledge(ShaftShape.GATE);
        java.util.function.BiFunction<BlockPos, Integer, Boolean> full = (p, up) -> p.getY() + up < ShaftShape.LOW || p.getY() + up < ShaftShape.HIGH && !columns.computeIfAbsent(BlockPos.asLong(p.getX(), 0, p.getZ()), k -> ShaftShape.column(p.getX(), p.getZ()))[p.getY() + up - ShaftShape.LOW].isAir();
        while (!go.isEmpty()) {
            BlockPos p = go.poll();
            over += Math.hypot(p.getX(), p.getZ()) < 24.5 ? 1 : 0;
            past += p.getY() < gate - 3 ? 1 : 0;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (full.apply(q, 0)) {
                    if (full.apply(p, 2)) {
                        continue;
                    }
                    q = q.above();
                }
                if (full.apply(q, 0) || full.apply(q, 1)) {
                    continue;
                }
                while (q.getY() > ShaftShape.LOW && !full.apply(q, -1)) {
                    q = q.below();
                }
                if (been.add(q)) {
                    via.put(q, p);
                    if (q.getY() < gate - 3 && past == 0 && !told[0]) {
                        told[0] = true;
                        StringBuilder b = new StringBuilder();
                        for (BlockPos k = q; k != null && b.length() < 900; k = via.get(k)) {
                            b.append(k.toShortString()).append(" | ");
                        }
                        com.ssbleach.SsBleach.LOG.info("[dbg] round it by {}", b);
                    }
                    go.add(q);
                }
            }
        }
        return new int[] {been.size(), over, past};
    }

    /** One that was made before there were rails. */
    public static int[] oldOne(ServerLevel w) {
        int before = 0, after = 0;
        java.util.List<BlockPos> all = new java.util.ArrayList<>();
        for (int x = -27; x <= 42; x++) {
            for (int z = -27; z <= 27; z++) {
                BlockState[] c = ShaftShape.column(x, z);
                for (int i = 0; i < c.length; i++) {
                    if (c[i].is(ModBlocks.FETTER_RAIL.get())) {
                        all.add(new BlockPos(x, ShaftShape.LOW + i, z));
                    }
                }
            }
        }
        for (BlockPos p : all) {
            w.getChunk(p);
            before += w.getBlockState(p).is(ModBlocks.FETTER_RAIL.get()) ? 1 : 0;
            w.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 18);
        }
        Plummet.rails(w);
        for (BlockPos p : all) {
            after += w.getBlockState(p).equals(ShaftShape.at(p.getX(), p.getY(), p.getZ())) ? 1 : 0;
        }
        return new int[] {all.size(), before, after};
    }

    /** @return where somebody ends up who goes over the edge */
    public static Vec3 fall(net.minecraft.server.level.ServerPlayer sp, int open) {
        ShaftState.of(sp.serverLevel()).out = open;
        Vec3 at = ShaftShape.on(0.3, 30);
        sp.setPos(at);
        sp.setOnGround(true);
        Plummet.mind(sp);
        sp.setOnGround(false);
        sp.setPos(20, at.y - 9, 0);
        Plummet.mind(sp);
        ShaftState.of(sp.serverLevel()).out = 0;
        return sp.position().subtract(at);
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
