package com.ssbleach.nine;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lets the tests look inside. Left out of the jar. */
public final class NineProbe {
    private static final Map<Long, BlockState[]> SEEN = new HashMap<>();

    private static BlockState at(NineFeature.Drawing d, BlockPos p, Set<BlockPos> more) {
        if (more.contains(p)) {
            return com.ssbleach.hueco.ModBlocks.GILDED_TRIM.get().defaultBlockState();
        }
        if (!d.inside(p.getX(), p.getZ())) {
            return null;
        }
        BlockState[] c = SEEN.computeIfAbsent(BlockPos.asLong(p.getX(), d == HallShape.IT ? 1 : 2, p.getZ()), k -> d.column(p.getX(), p.getZ()));
        int i = p.getY() - d.low();
        return i < 0 || i >= c.length ? null : c[i];
    }

    private static boolean hard(NineFeature.Drawing d, BlockPos p, Set<BlockPos> more) {
        BlockState s = at(d, p, more);
        return s == null ? d == HallShape.IT : !s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /** Everywhere somebody could walk to from there, a block up or three down at a time, with no jumping over anything. */
    static Set<BlockPos> walk(NineFeature.Drawing d, Vec3 from, Set<BlockPos> more) {
        Set<BlockPos> been = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(BlockPos.containing(from)));
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (int[] by : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos q = p.offset(by[0], up, by[1]);
                    if (hard(d, q.below(), more) && !hard(d, q, more) && !hard(d, q.above(), more)) {
                        if (been.add(q)) {
                            next.add(q);
                        }
                        break;
                    }
                }
            }
        }
        return been;
    }

    private static boolean near(Set<BlockPos> all, Vec3 at) {
        return all.stream().anyMatch(p -> Vec3.atBottomCenterOf(p).distanceTo(at) < 1.6);
    }

    public static void shapes(BiConsumer<String, Boolean> check) {
        Set<BlockPos> hall = walk(HallShape.IT, HallShape.ARRIVAL, Set.of());
        check.accept("you can walk from the door of the hall to the seat at the end", near(hall, HallShape.THRONE));
        check.accept("and to the room with the names in it", near(hall, Vec3.atBottomCenterOf(HallShape.NAMES)));
        check.accept("every side door leads in", HallShape.mouths().stream().allMatch(m -> near(hall, m)));
        check.accept("nobody can walk out of it", hall.stream().allMatch(p -> Math.abs(p.getX()) < 32 && p.getZ() < 104 && p.getZ() > -31));
        check.accept("nine seats, each its own", java.util.stream.IntStream.range(0, 9).mapToObj(HallShape::seat).distinct().count() == 9 && java.util.stream.IntStream.range(0, 9).allMatch(n -> at(HallShape.IT, HallShape.seat(n), Set.of()).is(com.ssbleach.hueco.ModBlocks.HUSH_STONE.get())));
        check.accept("the hall's chests stand on the floor", HallShape.IT.chests().stream().allMatch(p -> hall.contains(p) || near(hall, Vec3.atBottomCenterOf(p))));
        Set<BlockPos> room = walk(RoomShape.IT, RoomShape.arrival(), Set.of());
        for (int k = 0; k < RoomShape.PARTS; k++) {
            check.accept("piece " + (k + 1) + " of the house can be walked to", near(room, RoomShape.piece(k)));
        }
        Vec3 mid = new Vec3(0.5, RoomShape.MIDDLE, 0.5);
        check.accept("the middle can't, yet", !near(room, mid));
        check.accept("and then it can", near(walk(RoomShape.IT, RoomShape.arrival(), new HashSet<>(RoomShape.bridge())), mid));
        check.accept("the room's chests can be got at", RoomShape.IT.chests().stream().allMatch(p -> near(room, Vec3.atBottomCenterOf(p))));
        SEEN.clear();
    }

    public static Vec3 piece(int k) {
        return RoomShape.piece(k);
    }

    public static int height(int k) {
        return RoomShape.height(k);
    }

    public static Vec3 throne() {
        return HallShape.THRONE;
    }

    public static Vec3 names() {
        return Vec3.atBottomCenterOf(HallShape.NAMES);
    }

    public static void shut(ServerLevel w) {
        if (w.dimension() == Hall.LEVEL) {
            Hall.shut(w);
        } else {
            Room.shut(w);
        }
    }

    public static boolean done(ServerLevel w) {
        return NineState.of(w).beaten;
    }

    private NineProbe() {
    }
}
