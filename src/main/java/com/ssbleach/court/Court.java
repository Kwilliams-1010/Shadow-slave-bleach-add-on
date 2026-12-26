package com.ssbleach.court;

import com.ssbleach.forest.ForestFeatures;
import com.ssbleach.forest.MenosTrunk;
import com.ssbleach.hueco.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Court of Zero: an hourglass lying on its side. South is the round hall you come in by, north the hall where the count is kept, and a narrow neck joins them. */
public final class Court {
    /** The height you walk at, and the first height above everything. */
    public static final int GROUND = 64, TOP = 118;
    /** The middle, the outside and the wall height of each hall. */
    static final int SOUTH = 46, WIDE = 38, SOUTH_WALL = 15, NORTH = -44, NARROW = 34, NORTH_WALL = 16;
    /** Where the sealed door stands. */
    static final int DOOR = -1, DOOR_WIDE = 2, DOOR_TALL = 6;
    public static final Vec3 ARRIVAL = new Vec3(0.5, GROUND, 109.5), THRONE = new Vec3(0.5, GROUND + 3, -70.5);
    /** The three lamps that hold the door shut. */
    static final BlockPos[] LAMPS = {new BlockPos(31, GROUND + 1, SOUTH), new BlockPos(-31, GROUND + 1, SOUTH), new BlockPos(0, GROUND + 1, SOUTH - 13)};

    /** Where one of the soldiers stands guard, and which lamp it belongs to: -1 for none. */
    public record Post(int id, Vec3 at, float yaw, int lamp) {
    }

    private static Court drawn;

    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>(300_000);
    private final List<Post> posts = new ArrayList<>();
    private final List<BlockPos> chests = new ArrayList<>();

    private static synchronized Court drawn() {
        if (drawn == null) {
            Court c = new Court();
            c.draw();
            drawn = c;
        }
        return drawn;
    }

    public static boolean inside(int x, int z) {
        return Math.abs(x) <= 45 && z >= -83 && z <= 118;
    }

    /** True in the hall behind the door. */
    static boolean inTheNorth(Vec3 p) {
        return p.z < DOOR - 11 && Math.hypot(p.x - 0.5, p.z - NORTH - 0.5) < NARROW - 1 && p.y > GROUND - 3 && p.y < TOP;
    }

    static BlockState at(int x, int y, int z) {
        return drawn().blocks.get(BlockPos.asLong(x, y, z));
    }

    public static List<Post> posts() {
        return drawn().posts;
    }

    public static List<BlockPos> chests() {
        return drawn().chests;
    }

    /** Every block of the sealed door. */
    static Iterable<BlockPos> door() {
        return BlockPos.betweenClosed(-DOOR_WIDE, GROUND, DOOR, DOOR_WIDE, GROUND + DOOR_TALL - 1, DOOR);
    }

    // ---- small tools

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static final Supplier<Block> MARBLE = ModBlocks.COURT_MARBLE, SLATE = ModBlocks.COURT_SLATE, BRASS = ModBlocks.COURT_BRASS, TILE = ModBlocks.COURT_TILE, FLOOR = ModBlocks.COURT_FLOOR, FRIEZE = ModBlocks.COURT_FRIEZE, LIGHT = ModBlocks.COURT_LIGHT, SAND = ModBlocks.PALE_SAND, FALL = ModBlocks.FALLING_SAND, LAMP = ModBlocks.SAND_LAMP;

    private void set(int x, int y, int z, BlockState s) {
        if (s == null) {
            blocks.remove(BlockPos.asLong(x, y, z));
        } else {
            blocks.put(BlockPos.asLong(x, y, z), s);
        }
    }

    private BlockState get(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int y = y0; y <= y1; y++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    /** How far, in blocks, a place at this distance is from the nearest of {@code n} spokes. */
    private static double spoke(double dx, double dz, int n, double turn) {
        double a = Math.toDegrees(Math.atan2(dz, dx)) - turn, step = 360.0 / n, off = a - Math.round(a / step) * step;
        return Math.abs(Math.sin(Math.toRadians(off))) * Math.hypot(dx, dz);
    }

    private static int[] polar(int cz, double r, double degrees) {
        return new int[] {(int) Math.round(r * Math.cos(Math.toRadians(degrees))), cz + (int) Math.round(r * Math.sin(Math.toRadians(degrees)))};
    }

    private static float towards(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(fx - tx, tz - fz));
    }

    private void lamp(int x, int y, int z) {
        set(x, y, z, of(LAMP));
    }

    private void chest(int x, int z, Direction front) {
        set(x, GROUND, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, front));
        chests.add(new BlockPos(x, GROUND, z));
    }

    private void guard(double x, double z, double tx, double tz, int lamp) {
        posts.add(new Post(posts.size(), new Vec3(x + 0.5, GROUND, z + 0.5), towards(x, z, tx, tz), lamp));
    }

    /** A round, fluted column. */
    private void column(int x, int z, int from, int to) {
        for (int y = from; y < to; y++) {
            int step = y - from + 1, form = step <= 4 ? step : 0;
            double r = MenosTrunk.radius(0, form);
            var rim = ForestFeatures.rim(ModBlocks.COURT_COLUMN.get(), 0, form);
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockState s = rim.get(BlockPos.asLong(dx, 0, dz));
                    if (s != null) {
                        set(x + dx, y, z + dz, s.setValue(MenosTrunk.STEP, y & 3));
                    } else if (dx * dx + dz * dz < r * r) {
                        set(x + dx, y, z + dz, of(MARBLE));
                    }
                }
            }
        }
    }

    // ---- the halls

    /** Ground, wall and dome of one round hall. */
    private void bulb(int cz, int r, int wall, int dome, int hole) {
        int y0 = GROUND + wall;
        for (int dx = -r - 3; dx <= r + 3; dx++) {
            for (int dz = -r - 3; dz <= r + 3; dz++) {
                double d = Math.hypot(dx, dz);
                int x = dx, z = cz + dz;
                if (d > r + 2.4) {
                    continue;
                }
                box(x, GROUND - 9, z, x, GROUND - 2, z, of(SLATE));
                set(x, GROUND - 1, z, of(MARBLE));
                double slit = spoke(dx, dz, 24, 7.5), rib = spoke(dx, dz, 12, 0);
                if (d > r - 0.01) { // buttresses
                    if (rib < 1.6 && Math.abs(dx) > 5) { // never across a doorway
                        for (int h = 0; h < wall + 1; h++) {
                            set(x, GROUND + h, z, of(h == 0 ? SLATE : h == wall ? BRASS : MARBLE));
                        }
                    }
                    continue;
                }
                if (d > r - 2.4) {
                    for (int h = 0; h < wall; h++) {
                        set(x, GROUND + h, z, h == 0 ? of(SLATE) : h == wall - 1 ? of(BRASS) : h == wall - 3 ? of(FRIEZE) : slit < 0.72 && h > 2 && h < wall - 4 ? of(LIGHT) : of(MARBLE));
                    }
                }
                if (d < hole) {
                    continue;
                }
                double spar = spoke(dx, dz, 16, 11.25);
                for (int h = 0; h <= dome + 1; h++) { // the shell between two half eggs
                    double out = d * d / ((r + 0.3) * (r + 0.3)) + (h + 0.5) * (h + 0.5) / ((dome + 0.5) * (dome + 0.5)), in = d * d / ((r - 1.9) * (r - 1.9)) + (h + 0.5) * (h + 0.5) / ((dome - 1.4) * (dome - 1.4));
                    if (out <= 1 && in >= 1) {
                        double lift = Math.toDegrees(Math.atan2((h + 0.5) / dome, d / r));
                        boolean bright = spoke(dx, dz, 16, 0) < 0.8 && Math.abs(lift - 24) < 2.2 || spoke(dx, dz, 16, 0) < 0.8 && Math.abs(lift - 48) < 1.9;
                        set(x, y0 + h, z, of(d < hole + 1.5 ? BRASS : spar < 0.75 ? SLATE : bright ? LIGHT : MARBLE));
                    }
                }
            }
        }
    }

    private void fall(int cz, double r, int from, int to) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.hypot(dx, dz) < r) {
                    box(dx, from, cz + dz, dx, to, cz + dz, of(FALL));
                }
            }
        }
    }

    private void south() {
        for (int k = 0; k < 8; k++) { // columns reach right up into the dome
            int[] p = polar(SOUTH, 18.5, 22.5 + 45 * k);
            column(p[0], p[1], GROUND, GROUND + SOUTH_WALL + 21);
        }
        bulb(SOUTH, WIDE, SOUTH_WALL, 24, 5);
        int high = 9;
        for (int dx = -WIDE; dx <= WIDE; dx++) {
            for (int dz = -WIDE; dz <= WIDE; dz++) {
                double d = Math.hypot(dx, dz), side = spoke(dx, dz, 8, 22.5), way = spoke(dx, dz, 8, 0);
                int x = dx, z = SOUTH + dz;
                if (d > WIDE - 2.4) {
                    continue;
                }
                if (get(x, GROUND, z) == null || d > 24) { // floors: rings of dark tile and pale
                    set(x, GROUND - 1, z, of(d < 9 ? SAND : d < 10 || Math.abs(d - 14.5) < 0.5 || Math.abs(d - 24) < 0.5 ? BRASS : d < 14 || d > 24.5 && d < 27.4 ? FLOOR : way < 2 && d < 25 ? FLOOR : d > 27 ? SLATE : TILE));
                }
                if (d >= 25.4 && d < 27.4) { // the wall round the ring, with a round-headed way through to each room
                    for (int h = 0; h <= high; h++) {
                        boolean open = h < 4 && way < 2.4 || h == 4 && way < 1.9 || h == 5 && way < 1;
                        set(x, GROUND + h, z, open ? null : h == 0 ? of(SLATE) : h == high ? of(BRASS) : h == high - 2 ? of(FRIEZE) : of(h < 6 && way < 3.3 ? SLATE : MARBLE));
                    }
                } else if (d >= 27.4) {
                    if (side < 1.05) {
                        box(x, GROUND, z, x, GROUND + high - 1, z, of(MARBLE));
                    }
                    set(x, GROUND + high, z, of(way < 0.8 || side < 1.05 ? BRASS : MARBLE));
                }
                if (d < 7.4) { // the heap under the falling sand
                    int h = (int) Math.floor(4.6 - d * 0.62);
                    if (h > 0) {
                        box(x, GROUND, z, x, GROUND + h - 1, z, of(SAND));
                    }
                }
            }
        }
        fall(SOUTH, 1.6, GROUND + 4, GROUND + SOUTH_WALL + 24);

        // ways in and out
        for (int dx = -4; dx <= 4; dx++) {
            for (int h = 0; h <= 8; h++) {
                boolean open = Math.abs(dx) <= 3 && h < 6 || Math.abs(dx) <= 2 && h == 6;
                for (int z : new int[] {SOUTH + WIDE - 3, SOUTH + WIDE - 2, SOUTH + WIDE - 1, SOUTH + WIDE, SOUTH - WIDE, SOUTH - WIDE + 1, SOUTH - WIDE + 2, SOUTH - WIDE + 3}) {
                    boolean shell = z != SOUTH + WIDE - 3 && z != SOUTH - WIDE + 3;
                    if (open) {
                        set(dx, GROUND + h, z, null);
                        set(dx, GROUND - 1, z, of(FLOOR));
                    } else if (shell) {
                        set(dx, GROUND + h, z, of(h == 8 ? BRASS : SLATE));
                    }
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            int[] in = polar(SOUTH, 24.4, 45 * k + 9), out = polar(SOUTH, 24.4, 45 * k - 9), top = polar(SOUTH, 31.5, 45 * k);
            box(in[0], GROUND, in[1], in[0], GROUND, in[1], of(BRASS));
            box(out[0], GROUND, out[1], out[0], GROUND, out[1], of(BRASS));
            lamp(in[0], GROUND + 1, in[1]);
            lamp(out[0], GROUND + 1, out[1]);
            set(top[0], GROUND + high, top[1], of(LIGHT));
        }
        rooms();
    }

    /** What's in the six rooms. 0 is east, and they go round by the south. */
    private void rooms() {
        // The two lamps: one in the east, one in the west, on a round step
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? 1 : -1;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.hypot(dx, dz) < 2.4) {
                        set(LAMPS[i].getX() + dx, GROUND, SOUTH + dz, of(Math.hypot(dx, dz) < 1.2 ? BRASS : MARBLE));
                    }
                }
            }
            for (int side = -1; side <= 1; side += 2) { // tablets with everybody's tally on them
                for (int k = 0; k < 3; k++) {
                    int x = s * (29 + k * 2), z = SOUTH + side * (7 + k);
                    box(x, GROUND, z, x, GROUND + 3, z, of(FRIEZE));
                    set(x, GROUND + 4, z, of(BRASS));
                }
            }
            guard(s * 29, SOUTH - 4, 0, SOUTH - 4, i);
            guard(s * 29, SOUTH + 4, 0, SOUTH + 4, i);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) < 2.4) {
                    set(dx, GROUND, LAMPS[2].getZ() + dz, of(Math.hypot(dx, dz) < 1.2 ? BRASS : MARBLE));
                }
            }
        }
        guard(-4, SOUTH - 13, -4, SOUTH + 20, 2);
        guard(4, SOUTH - 13, 4, SOUTH + 20, 2);
        guard(0, SOUTH - 17, 0, SOUTH + 20, 2);
        for (BlockPos l : LAMPS) {
            set(l.getX(), l.getY(), l.getZ(), of(ModBlocks.TALLY_LAMP));
        }

        // the four corner rooms: two of books and tools, two of what's been taken from people
        for (int k = 0; k < 4; k++) {
            double a = 45 + 90 * k;
            int[] mid = polar(SOUTH, 31.5, a), back = polar(SOUTH, 34, a), l = polar(SOUTH, 33, a - 13), r = polar(SOUTH, 33, a + 13);
            Direction front = Direction.getNearest(-mid[0], 0, SOUTH - mid[1]);
            chest(back[0], back[1], front);
            if (k >= 2) {
                chest(l[0], l[1], front);
            }
            boolean books = k < 2;
            for (int i = -3; i <= 3; i++) {
                if (Math.abs(i) < 2) {
                    continue;
                }
                int[] p = polar(SOUTH, 34.4, a + i * 3.4);
                for (int h = 0; h < 4; h++) {
                    if (get(p[0], GROUND + h, p[1]) == null) {
                        set(p[0], GROUND + h, p[1], books ? of(ModBlocks.SCROLL_SHELF).setValue(HorizontalDirectionalBlock.FACING, front) : of(h == 0 ? SLATE : h < 2 + Math.abs(i) % 2 ? BRASS : h == 2 + Math.abs(i) % 2 ? SAND : MARBLE));
                    }
                }
            }
            if (get(r[0], GROUND, r[1]) == null) {
                set(r[0], GROUND, r[1], of(BRASS));
            }
            lamp(r[0], GROUND + 1, r[1]);
            int[] g = polar(SOUTH, 29.5, a);
            guard(g[0], g[1], 0, SOUTH, -1);
        }
        // and the ones who walk the ring
        for (int k = 0; k < 4; k++) {
            int[] g = polar(SOUTH, 21.5, 45 + 90 * k + 22);
            if (get(g[0], GROUND, g[1]) == null) {
                guard(g[0], g[1], g[0] * 2, g[1] * 2 - SOUTH, -1);
            }
        }
        guard(-4, SOUTH + WIDE + 4, -4, 200, -1);
        guard(4, SOUTH + WIDE + 4, 4, 200, -1);
    }

    private void neck() {
        for (int z = NORTH + NARROW - 1; z <= SOUTH - WIDE + 1; z++) {
            for (int x = -8; x <= 8; x++) {
                box(x, GROUND - 9, z, x, GROUND - 2, z, of(SLATE));
                int w = Math.abs(x);
                double pinch = 4.6 + 0.022 * (z - DOOR) * (z - DOOR); // it narrows towards the door, like the glass
                set(x, GROUND - 1, z, of(w <= 1 ? FLOOR : w == 2 ? BRASS : TILE));
                for (int h = 0; h <= 12; h++) {
                    double arch = h < 5 ? w : Math.hypot(w, h - 4.5);
                    if (arch < pinch) {
                        set(x, GROUND + h, z, null);
                    } else if (arch < pinch + 2.2) {
                        boolean rib = Math.floorMod(z - DOOR, 5) == 0, inner = arch < pinch + 1;
                        set(x, GROUND + h, z, of(h == 0 ? SLATE : rib && inner ? BRASS : h == 3 && inner ? FRIEZE : inner && Math.floorMod(z - DOOR, 5) == 2 && h == 6 ? LIGHT : MARBLE));
                    }
                }
            }
        }
        for (int x = -7; x <= 7; x++) { // the wall the door is set in
            for (int h = 0; h <= 11; h++) {
                boolean way = Math.abs(x) <= DOOR_WIDE && h < DOOR_TALL;
                if (get(x, GROUND + h, DOOR) == null || way) {
                    set(x, GROUND + h, DOOR, of(way ? ModBlocks.COURT_SEAL : Math.abs(x) == DOOR_WIDE + 1 || h == DOOR_TALL ? BRASS : SLATE));
                }
            }
        }
        guard(-2, 5, -2, 40, -1);
        guard(2, 5, 2, 40, -1);
    }

    private void north() {
        for (int k = 0; k < 8; k++) {
            int[] p = polar(NORTH, 21, 22.5 + 45 * k);
            column(p[0], p[1], GROUND, GROUND + NORTH_WALL + 22);
        }
        bulb(NORTH, NARROW, NORTH_WALL, 26, 4);
        for (int dx = -NARROW; dx <= NARROW; dx++) {
            for (int dz = -NARROW; dz <= NARROW; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > NARROW - 2.4) {
                    continue;
                }
                int x = dx, z = NORTH + dz;
                double ten = spoke(dx, dz, 10, 90);
                // ten lines on the floor, like the hours on a clock with the wrong number of them
                set(x, GROUND - 1, z, of(d < 2.6 ? SAND : d < 3.6 || Math.abs(d - 12) < 0.5 || Math.abs(d - 28) < 0.5 || ten < 0.55 && d < 12 ? BRASS : d < 12 ? FLOOR : ten < 0.55 && d < 28 ? FLOOR : TILE));
            }
        }
        fall(NORTH, 1.2, GROUND, GROUND + NORTH_WALL + 26);
        for (int dx = -4; dx <= 4; dx++) { // the way in from the neck
            for (int h = 0; h <= 8; h++) {
                for (int z = NORTH + NARROW - 3; z <= NORTH + NARROW; z++) {
                    boolean open = Math.abs(dx) <= 3 && h < 6 || Math.abs(dx) <= 2 && h == 6;
                    if (open) {
                        set(dx, GROUND + h, z, null);
                        set(dx, GROUND - 1, z, of(FLOOR));
                    } else if (z > NORTH + NARROW - 3) {
                        set(dx, GROUND + h, z, of(h == 8 ? BRASS : SLATE));
                    }
                }
            }
        }
        // the seat, up three steps
        for (int s = 0; s < 3; s++) {
            int z = NORTH - 21 - s * 2, w = 7 - s;
            box(-w, GROUND + s, z - 1, w, GROUND + s, -75, of(MARBLE));
            for (int x = -w; x <= w; x++) {
                set(x, GROUND + s, z, of(ModBlocks.COURT_MARBLE_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
            }
        }
        for (int x = -2; x <= 2; x++) {
            int tall = 9 - Math.abs(x) * 2;
            box(x, GROUND + 3, -74, x, GROUND + 3 + tall, -74, of(x == 0 ? BRASS : SLATE));
            set(x, GROUND + 4 + tall, -74, of(BRASS));
        }
        box(-1, GROUND + 3, -73, 1, GROUND + 3, -73, of(MARBLE));
        box(-2, GROUND + 3, -73, -2, GROUND + 4, -73, of(BRASS));
        box(2, GROUND + 3, -73, 2, GROUND + 4, -73, of(BRASS));
        for (int side = -1; side <= 1; side += 2) {
            box(side * 5, GROUND + 3, -72, side * 5, GROUND + 3, -72, of(BRASS));
            lamp(side * 5, GROUND + 4, -72);
        }
        for (int k = 0; k < 16; k++) {
            int[] p = polar(NORTH, 29.6, 22.5 * k + 11.25);
            if (get(p[0], GROUND, p[1]) == null) {
                set(p[0], GROUND, p[1], of(BRASS));
                lamp(p[0], GROUND + 1, p[1]);
            }
        }
    }

    /** The way up to the doors, between columns that hold nothing up. */
    private void avenue() {
        for (int z = SOUTH + WIDE + 1; z <= 114; z++) {
            for (int x = -6; x <= 6; x++) {
                box(x, GROUND - 5, z, x, GROUND - 2, z, of(SLATE));
                int w = Math.abs(x);
                set(x, GROUND - 1, z, of(w == 6 ? SLATE : w == 5 ? BRASS : w <= 1 ? FLOOR : TILE));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) {
                int x = side * 11, z = 91 + k * 9, tall = k == 2 ? 6 : k == 1 && side > 0 ? 9 : 13;
                box(x - 4, GROUND - 6, z - 4, x + 4, GROUND - 1, z + 4, of(SLATE));
                column(x, z, GROUND, GROUND + tall);
                if (tall == 13) {
                    box(x - 3, GROUND + 13, z - 3, x + 3, GROUND + 13, z + 3, of(BRASS));
                    box(x - 2, GROUND + 14, z - 2, x + 2, GROUND + 14, z + 2, of(MARBLE));
                    set(x, GROUND + 15, z, of(BRASS));
                    lamp(x, GROUND + 16, z);
                }
            }
            for (int z = 87; z <= 113; z += 9) {
                set(side * 6, GROUND, z, of(BRASS));
                lamp(side * 6, GROUND + 1, z);
            }
        }
    }

    private void draw() {
        for (int x = -45; x <= 45; x++) {
            for (int z = -83; z <= 118; z++) {
                box(x, GROUND - 9, z, x, GROUND - 5, z, of(ModBlocks.PALE_STONE));
                box(x, GROUND - 4, z, x, GROUND - 1, z, of(SAND));
            }
        }
        avenue();
        south();
        north();
        neck();
    }

    private Court() {
    }
}
