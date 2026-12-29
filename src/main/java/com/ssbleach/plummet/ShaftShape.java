package com.ssbleach.plummet;

import com.ssbleach.hueco.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Plummet: a round shaft with a ledge winding down it three times, and a wide floor at the bottom. It's worked out a column at a time, since it's far too big to keep. */
public final class ShaftShape {
    /** The height you come in at, how far each turn drops, the floor at the bottom, and how much of the rock is ours. */
    public static final int START = 184, DROP = 44, FLOOR = 52, TURNS = 3, LOW = 40, HIGH = 222, EDGE = 64;
    /** The ledge runs between the drop and the wall. */
    static final double INNER = 25, WALL = 38;
    /** Where along each turn the weight's chamber, the smaller chamber, the scales and the gate are. */
    static final double CHAMBER = 0.42, CELL = 0.72, SCALES = 0.945, GATE = 0.972;
    /** The giant's pit, and how wide the bottom is. */
    static final double PIT = 7.5, ARENA = 41;
    private static final double TAU = Math.PI * 2;

    /** Where one of the chained dead waits. */
    public record Post(int id, Vec3 at, float yaw) {
    }

    private ShaftShape() {
    }

    static boolean inside(int x, int z) {
        return x * x + z * z < EDGE * EDGE;
    }

    /** The ledge's height this many turns down. It's level near each gate. */
    static int ledge(double t) {
        int n = Mth.clamp((int) Math.floor(t), 0, TURNS - 1);
        return START - n * DROP - (int) Math.round(DROP * Mth.clamp((t - n - 0.05) / 0.85, 0, 1));
    }

    static Vec3 on(double t, double r) {
        return new Vec3(0.5 + r * Math.cos(t * TAU), ledge(t), 0.5 + r * Math.sin(t * TAU));
    }

    /** Somewhere in a chamber: on its own floor, whatever the ledge outside does. */
    private static Vec3 room(double middle, double off, double r) {
        Vec3 p = on(middle + off, r);
        return new Vec3(p.x, ledge(middle), p.z);
    }

    /** How far down the shaft's three turns someone is, by where they stand. */
    static double along(Vec3 p) {
        double u = Mth.positiveModulo(Math.atan2(p.z - 0.5, p.x - 0.5) / TAU, 1), best = 0, off = 1e9;
        for (int n = 0; n < TURNS; n++) {
            double d = Math.abs(ledge(n + u) - p.y);
            if (d < off) {
                off = d;
                best = n + u;
            }
        }
        return best;
    }

    public static Vec3 arrival() {
        return on(0.012, 31);
    }

    public static float arrivalYaw() {
        return yaw(on(0.012, 31), on(0.06, 31));
    }

    static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    /** The iron weight that opens each gate, and the scales it goes on. */
    static BlockPos weight(int turn) {
        return BlockPos.containing(on(turn + CHAMBER, 50)).above();
    }

    static BlockPos scales(int turn) {
        return BlockPos.containing(on(turn + SCALES, 30));
    }

    public static List<BlockPos> chests() {
        List<BlockPos> out = new ArrayList<>();
        for (int n = 0; n < TURNS; n++) {
            out.add(BlockPos.containing(room(n + CHAMBER, 0.012, 55)));
            out.add(BlockPos.containing(on(n + CELL, 47)));
        }
        return out;
    }

    static BlockState chest(BlockPos p) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.getNearest(-p.getX(), 0, -p.getZ()));
    }

    public static List<Post> posts() {
        List<Post> out = new ArrayList<>();
        for (int n = 0; n < TURNS; n++) {
            double[][] at = {{0.16, 32}, {0.28, 30}, {CHAMBER - 0.012, 46}, {CHAMBER + 0.014, 46}, {0.57, 33}, {0.80, 30}, {0.90, 33}};
            for (double[] a : at) {
                Vec3 p = a[1] > 40 ? room(n + CHAMBER, a[0] - CHAMBER, a[1]) : on(n + a[0], a[1]);
                out.add(new Post(out.size(), p, yaw(p, on(n + a[0] - 0.05, 31))));
            }
        }
        return out;
    }

    /** Every block of one gate's bars. */
    static List<BlockPos> bars(int turn) {
        List<BlockPos> out = new ArrayList<>();
        int f = ledge(turn + GATE);
        Vec3 c = on(turn + GATE, 31);
        for (int x = (int) c.x - 9; x <= c.x + 9; x++) {
            for (int z = (int) c.z - 9; z <= c.z + 9; z++) {
                if (inTheGate(x, z)) {
                    for (int y = f; y < f + 9; y++) {
                        out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    private static boolean inTheGate(int x, int z) {
        double r = Math.hypot(x, z), u = Mth.positiveModulo(Math.atan2(z, x) / TAU, 1);
        return r > 27.4 && r < 34.6 && Math.abs(u - GATE) * TAU * r < 0.8;
    }

    static boolean atTheBottom(Vec3 p) {
        return p.y > FLOOR - 4 && p.y < FLOOR + 24 && Math.hypot(p.x - 0.5, p.z - 0.5) < ARENA + 1;
    }

    // ---- the drawing

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static double rough(double a, double y, int k) {
        return 1.1 * Math.sin(a * 7 + y * 0.13 + k) + 0.8 * Math.sin(a * 13 - y * 0.21 + k * 2) + 0.5 * Math.sin(a * 29 + y * 0.4);
    }

    /** Bands in the rock: ash, then bone, then iron, further down. */
    private static BlockState rock(double r, double a, int y, double wall) {
        double band = Math.sin(y * 0.31 + 1.4 * Math.sin(a * 3) + 0.6 * Math.sin(a * 11));
        if (r < wall + 1.2 && Math.abs(Math.sin(a * 4 + y * 0.045 + 0.7 * Math.sin(y * 0.12))) < 0.055 + 0.075 * (START - y) / 132) {
            return of(ModBlocks.EMBER_VEIN);
        }
        return band > 0.86 ? of(ModBlocks.BONE_ROCK) : of(ModBlocks.CINDER_ROCK);
    }

    /** The four great chains, hanging the whole height of the shaft. Every second link is turned. */
    private static boolean chain(int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2, dx = x - 17 * Math.cos(a), dz = z - 17 * Math.sin(a);
            if (Math.abs(dx) > 5 || Math.abs(dz) > 5) {
                continue;
            }
            double s = -dx * Math.sin(a) + dz * Math.cos(a), t = dx * Math.cos(a) + dz * Math.sin(a);
            for (int k = -1; k <= 1; k++) {
                int n = Math.floorDiv(y + i * 5, 9) + k;
                double up = Math.max(0, Math.abs(y + i * 5 - (n * 9 + 4.5)) - 3.4), side = (n & 1) == 0 ? s : t, out = (n & 1) == 0 ? t : s;
                if (Math.hypot(Math.hypot(up, side) - 2.7, out) < 1.25) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The rail runs along the edge of the drop. It has no gaps at the corners, and it's higher than anyone can jump, even from the step above. */
    static final int RAIL = 3;

    private static boolean rail(int x, int z) {
        double r = 26.2;
        if (x * x + z * z >= r * r) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((x + dx) * (x + dx) + (z + dz) * (z + dz) >= r * r) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The very start has its back to a drop as well: past the first gate, straight down. */
    private static boolean behind(int x, int z) {
        return z == 0 && x >= 25 && x <= 42;
    }

    private static BlockState railing(int x, int z, boolean first) {
        return of(ModBlocks.FETTER_RAIL).setValue(net.minecraft.world.level.block.IronBarsBlock.NORTH, rail(x, z - 1) || first && behind(x, z - 1)).setValue(net.minecraft.world.level.block.IronBarsBlock.SOUTH, rail(x, z + 1) || first && behind(x, z + 1))
                .setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, rail(x - 1, z) || first && behind(x - 1, z)).setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, rail(x + 1, z) || first && behind(x + 1, z));
    }

    /** What's in this column from LOW up to HIGH: air where nothing is. */
    public static BlockState[] column(int x, int z) {
        BlockState[] out = new BlockState[HIGH - LOW];
        double r = Math.hypot(x, z), a = Math.atan2(z, x), u = Mth.positiveModulo(a / TAU, 1);
        BlockState air = Blocks.AIR.defaultBlockState();
        int[] path = new int[TURNS];
        for (int n = 0; n < TURNS; n++) {
            path[n] = ledge(n + u);
        }
        Vec3[] rooms = new Vec3[TURNS * 2];
        for (int n = 0; n < TURNS; n++) {
            rooms[n * 2] = on(n + CHAMBER, 50);
            rooms[n * 2 + 1] = on(n + CELL, 44.5);
        }
        for (int y = LOW; y < HIGH; y++) {
            double wall = WALL + rough(a, y, 0);
            if (y < FLOOR + 22) { // it opens out at the bottom
                double up = (y - FLOOR) / 22.0;
                wall = Math.max(wall, up < 0 ? 0 : ARENA + 0.6 * rough(a, y, 3) - 4 * up * up);
            }
            if (y > 204) { // and closes over the top, except where the chains go on up
                wall = Math.min(wall, 40 - (y - 204) * 2.6 + rough(a, y, 1));
            }
            BlockState s = r < wall ? air : rock(r, a, y, wall);
            for (int n = 0; n < TURNS; n++) {
                int f = path[n];
                boolean broad = r > INNER + 0.5 * Math.sin(a * 17) && r < wall + 1;
                if (broad && y < f && y >= f - 2 - (int) ((r - INNER) * 0.45)) {
                    boolean seam = Math.abs(r - 31) < 0.7;
                    s = y < f - 1 ? of(ModBlocks.CINDER_ROCK) : r < INNER + 1.6 ? of(ModBlocks.FETTER_PLATE) : seam ? of(ModBlocks.CINDER_BRICKS) : rough(a, r * 3, n) > 1.1 ? of(ModBlocks.BONE_ROCK) : of(ModBlocks.PACKED_ASH);
                }
                // ribs over the way, like walking down the inside of something
                double at = Math.abs(u * 14 - Math.floor(u * 14) - 0.5) / 14 * TAU * r;
                if (at < 1.1 && u > 0.08 && u < 0.93 && Math.abs(u - CHAMBER) > 0.035 && Math.abs(u - CELL) > 0.03 && y >= f) {
                    double arch = Math.hypot((r - 40) / 15.0, (y - f + 1) / 11.5);
                    if (r > 24.4 && r < 40 && arch > 0.90 && arch < 1.04 || r < 26.3 && r > 24.4 && y < f + 3) {
                        s = of(ModBlocks.OLD_BONE);
                    }
                    if (at < 0.7 && r > 24.9 && r < 25.9 && y == f + 3) {
                        s = of(ModBlocks.EMBER_LAMP);
                    }
                }
                if (s.isAir() && y >= f && y < f + RAIL && f >= FLOOR + 3 && (rail(x, z) || n == 0 && behind(x, z))) {
                    s = railing(x, z, n == 0);
                }
                s = gate(s, x, y, z, r, u, f, n);
                // the chambers: one for the weight, and a smaller one
                for (int k = 0; k < 2; k++) {
                    Vec3 c = rooms[n * 2 + k];
                    double big = k == 0 ? 10 : 6.2, dx = x + 0.5 - c.x, dz = z + 0.5 - c.z, d = Math.hypot(dx, dz), h = y - c.y;
                    double mid = (k == 0 ? CHAMBER : CELL), way = Math.abs(u - mid) * TAU * r;
                    boolean hall = d < big && h >= 0 && h < 0.75 * Math.sqrt(big * big - d * d) + 2, door = way < (k == 0 ? 3.4 : 2.3) && r > 35 && r < c.length() && h >= 0 && h < 6 - way * 0.6 && Math.abs(c.y - f) < 4;
                    if ((hall || door) && r > wall - 4) {
                        s = hall && d > big - 1.1 && Math.abs(Math.sin(Math.atan2(dz, dx) * 4)) < 0.2 && h < 6 ? of(h == 3 ? ModBlocks.EMBER_LAMP : ModBlocks.OLD_BONE) : air;
                    } else if ((d < big + 1 || way < 4 && r > 35 && r < c.length()) && h < 0 && h >= -2 && r > 36) {
                        s = of(h == -1 ? d < 3.2 ? ModBlocks.FETTER_PLATE : ModBlocks.CINDER_BRICKS : ModBlocks.CINDER_ROCK);
                    }
                    if (k == 0 && d < 2.3 && h == 0) {
                        s = of(ModBlocks.FETTER_IRON); // what the weight stands on
                    }
                }
            }
            if (y < FLOOR + 1 && r < ARENA + 3) {
                BlockState low = bottom(r, a, u, y);
                s = low != null ? low : s;
            }
            if (r < 24 && r > 10 && y >= FLOOR - 2 && chain(x, y, z)) {
                s = of(ModBlocks.FETTER_IRON);
            }
            out[y - LOW] = s;
        }
        return out;
    }

    private static BlockState gate(BlockState s, int x, int y, int z, double r, double u, int f, int n) {
        double way = Math.abs(u - GATE) * TAU * r;
        if (way > 2.4 || r < 24.6 || r > 41 || y < f || y > f + 13) {
            return s;
        }
        if (inTheGate(x, z) && y < f + 9) {
            return of(ModBlocks.FETTER_BARS);
        }
        boolean post = r < 27.4 || r > 34.6;
        if (way < (post ? 1.7 : 1.2)) {
            return y == f + 13 && !(Math.floorMod(x + z, 2) == 0) ? s : y == f + 4 && post && way < 0.8 ? of(ModBlocks.EMBER_LAMP) : of(post && y % 4 == 0 || y > f + 11 ? ModBlocks.FETTER_IRON : ModBlocks.CINDER_BRICKS);
        }
        return s;
    }

    /** The floor at the bottom, with the giant's pit in the middle of it. */
    private static BlockState bottom(double r, double a, double u, int y) {
        if (r < PIT) {
            return y < FLOOR - 5 ? of(ModBlocks.CINDER_ROCK) : y < FLOOR - 3 ? of(ModBlocks.HOT_CINDER) : Blocks.AIR.defaultBlockState();
        }
        if (y >= FLOOR) {
            return null;
        }
        if (y < FLOOR - 1) {
            return of(ModBlocks.CINDER_ROCK);
        }
        return of(r < PIT + 1.6 ? ModBlocks.FETTER_IRON : Math.abs(r - 24) < 0.8 || Math.abs(r - 34) < 0.7 ? ModBlocks.EMBER_VEIN : r < 34 && Math.abs(Math.sin(a * 8)) * r < 1.2 ? ModBlocks.CINDER_BRICKS : r < 24 ? ModBlocks.FETTER_PLATE : ModBlocks.PACKED_ASH);
    }

    static BlockState at(int x, int y, int z) {
        return column(x, z)[y - LOW];
    }
}
