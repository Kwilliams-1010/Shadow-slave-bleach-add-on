package com.ssbleach.watch;

import com.ssbleach.forest.ForestFeatures;
import com.ssbleach.forest.MenosTrunk;
import com.ssbleach.hueco.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Long Watch: a lighthouse shaped like a trumpet, on a rock in a frozen sea, and the causeway that leads to it from the south. */
public final class Watch {
    public static final int GROUND = 64, TOP = 146, ICE = 60;
    /** Heights of the four floors above the ground. */
    static final int LIBRARY = 14, BELFRY = 28, CROWN = 48;
    static final int CROWN_WIDE = 22;
    public static final Vec3 ARRIVAL = new Vec3(0.5, GROUND, 141.5), LENS = new Vec3(0.5, GROUND + CROWN + 3, 0.5);
    static final BlockPos BELL = new BlockPos(0, GROUND + BELFRY, 9);

    /** Where an archer stands. */
    public record Post(int id, Vec3 at, float yaw) {
    }

    private static Watch drawn;

    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>(300_000);
    private final List<Post> posts = new ArrayList<>();
    private final List<BlockPos> chests = new ArrayList<>(), door = new ArrayList<>();

    private static synchronized Watch drawn() {
        if (drawn == null) {
            Watch w = new Watch();
            w.draw();
            drawn = w;
        }
        return drawn;
    }

    public static boolean inside(int x, int z) {
        return Math.abs(x) <= 40 && z >= -40 && z <= 156;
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

    /** What bars the last stair. */
    static List<BlockPos> door() {
        return drawn().door;
    }

    static boolean onTheCauseway(Vec3 p) {
        return p.z > 29 && p.z < 134 && Math.abs(p.x - 0.5) < 6 && p.y < GROUND + 12;
    }

    static boolean inTheBelfry(Vec3 p) {
        return Math.hypot(p.x - 0.5, p.z - 0.5) < 16 && p.y > GROUND + BELFRY - 1.5 && p.y < GROUND + CROWN - 4;
    }

    static boolean inTheCrown(Vec3 p) {
        return Math.hypot(p.x - 0.5, p.z - 0.5) < CROWN_WIDE && p.y > GROUND + CROWN - 0.5 && p.y < TOP;
    }

    // ---- small tools

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static final Supplier<Block> STONE = ModBlocks.WATCH_STONE, BRICK = ModBlocks.WATCH_BRICKS, SILVER = ModBlocks.WATCH_SILVER, EYE = ModBlocks.WATCH_EYE, FLOOR = ModBlocks.WATCH_FLOOR, GLASS = ModBlocks.WATCH_GLASS, LIGHT = ModBlocks.WATCH_LIGHT, SLAB = ModBlocks.WATCH_SLAB, ICED = ModBlocks.BLACK_ICE, RIME = ModBlocks.RIME;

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

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The tower's radius at a height: broad at the foot, narrow in the middle, flaring out under the lamp. */
    static double radius(double h) {
        return h < 30 ? 16 + 10 * (1 - smooth(h / 30)) : h <= 36 ? 16 : 16 + 8.6 * smooth((h - 36) / 12);
    }

    private static double angle(double dx, double dz) {
        return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) * 100), 36000) / 100.0;
    }

    private static int[] polar(double r, double degrees) {
        return new int[] {(int) Math.round(r * Math.cos(Math.toRadians(degrees))), (int) Math.round(r * Math.sin(Math.toRadians(degrees)))};
    }

    private static float towards(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(fx - tx, tz - fz));
    }

    private void guard(double x, int y, double z, double tx, double tz) {
        posts.add(new Post(posts.size(), new Vec3(x + 0.5, y, z + 0.5), towards(x, z, tx, tz)));
    }

    private void chest(int x, int y, int z) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.getNearest(-x, 0, -z)));
        chests.add(new BlockPos(x, y, z));
    }

    private void column(int x, int z, int from, int to) {
        for (int y = from; y < to; y++) {
            int step = y - from + 1, form = step <= 4 ? step : 0;
            double r = MenosTrunk.radius(0, form);
            var rim = ForestFeatures.rim(ModBlocks.WATCH_COLUMN.get(), 0, form);
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockState s = rim.get(BlockPos.asLong(dx, 0, dz));
                    if (s != null) {
                        set(x + dx, y, z + dz, s.setValue(MenosTrunk.STEP, y & 3));
                    } else if (dx * dx + dz * dz < r * r) {
                        set(x + dx, y, z + dz, of(STONE));
                    }
                }
            }
        }
    }

    // ---- the drawing

    private void rock() {
        for (int x = -40; x <= 40; x++) {
            for (int z = -40; z <= 40; z++) {
                double d = Math.hypot(x, z), rough = 1.6 * Math.sin(x * 0.55 + z * 0.21) + 1.4 * Math.sin(z * 0.47 - x * 0.33);
                int top = d < 30 ? GROUND - 1 : (int) Math.floor(GROUND - 1 - (d - 30) * 0.8 + rough * 0.7);
                for (int y = ICE - 6; y <= Math.min(top, GROUND - 1); y++) {
                    set(x, y, z, of(y == top || y == GROUND - 1 ? RIME : STONE));
                }
            }
        }
        for (int x = -15; x <= 15; x++) { // the far shore, where you come in
            for (int z = 128; z <= 156; z++) {
                double d = Math.hypot(x * 1.0, (z - 142) * 1.1), rough = 1.2 * Math.sin(x * 0.7 + z * 0.4);
                int top = d < 7 ? GROUND - 1 : (int) Math.floor(GROUND - 1 - (d - 7) * 0.6 + rough * 0.5);
                for (int y = ICE - 4; y <= Math.min(top, GROUND - 1); y++) {
                    set(x, y, z, of(y == top || y == GROUND - 1 ? RIME : STONE));
                }
            }
        }
    }

    private void causeway() {
        for (int z = 22; z <= 136; z++) {
            for (int x = -5; x <= 5; x++) {
                int w = Math.abs(x);
                boolean pier = Math.floorMod(z, 16) < 4;
                box(x, pier ? ICE - 4 : GROUND - 2, z, x, GROUND - 2, z, of(BRICK));
                set(x, GROUND - 1, z, of(w == 5 ? BRICK : w == 4 ? SILVER : w <= 1 ? FLOOR : STONE));
                if (w == 5 && z > 27) {
                    set(x, GROUND, z, Math.floorMod(z, 8) < 5 ? of(BRICK) : null);
                }
            }
            if (z > 30 && z < 130 && Math.floorMod(z, 12) == 6) { // something to stand behind, first on one side and then on the other
                int side = Math.floorMod(z, 24) == 6 ? 1 : -1;
                for (int k = 0; k <= 3; k++) {
                    int tall = 4 - (k == 3 ? 2 : 0);
                    box(side * k, GROUND, z, side * k, GROUND + tall - 1, z, of(BRICK));
                    set(side * k, GROUND + tall, z, of(SILVER));
                }
            }
            if (z > 28 && Math.floorMod(z, 12) == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    box(side * 5, GROUND, z, side * 5, GROUND + 1, z, of(BRICK));
                    set(side * 5, GROUND + 2, z, of(Math.floorMod(z, 36) == 0 ? SILVER : LIGHT)); // some of the lamps have gone out
                }
            }
        }
        for (int i = 0; i < 2; i++) { // two lookouts, standing in the ice
            int x = i == 0 ? 17 : -17, z = i == 0 ? 104 : 66, tall = 14;
            column(x, z, ICE - 3, GROUND + tall - 4);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d < 5.3) {
                        set(x + dx, GROUND + tall - 4, z + dz, of(d > 4.4 ? SILVER : EYE));
                        if (d > 4.4 && Math.floorMod(dx + dz, 2) == 0) {
                            set(x + dx, GROUND + tall - 3, z + dz, of(BRICK));
                        }
                    }
                }
            }
            box(x, GROUND + tall - 3, z, x, GROUND + tall - 2, z, of(SILVER));
            set(x, GROUND + tall - 1, z, of(LIGHT));
            guard(x - Integer.signum(x) * 3, GROUND + tall - 3, z + 2, 0, z + 20);
            guard(x - Integer.signum(x) * 3, GROUND + tall - 3, z - 2, 0, z + 20);
        }
        guard(-3, GROUND, 86, -3, 200);
        guard(3, GROUND, 50, 3, 200);
        guard(-3, GROUND, 31, -3, 200);
        guard(3, GROUND, 31, 3, 200);
    }

    private void tower() {
        for (int h = -8; h < CROWN + 2; h++) {
            double out = radius(Math.max(0, h)), in = out - 2.6;
            int n = (int) Math.ceil(out) + 1;
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double d = Math.hypot(x, z), a = angle(x, z);
                    if (d > out) {
                        continue;
                    }
                    int y = GROUND + h;
                    if (h < 0) {
                        set(x, y, z, h == -1 ? of(d < 3.4 ? SILVER : d < in ? Math.abs(d - 12) < 0.5 ? SILVER : d < 12 ? EYE : FLOOR : BRICK) : of(BRICK));
                        continue;
                    }
                    if (d < in) {
                        set(x, y, z, null);
                        continue;
                    }
                    // a pale stripe climbs round the outside, and small lit windows climb the other way
                    double stripe = Math.floorMod((int) (a - h * 6.5), 180), window = Math.floorMod((int) (a + h * 11), 90);
                    boolean ring = h == LIBRARY - 1 || h == BELFRY - 1 || h == CROWN - 1 || h == 0;
                    boolean lit = !ring && h % 7 >= 3 && h % 7 <= 4 && window < 100 / out;
                    set(x, y, z, of(ring ? SILVER : lit ? LIGHT : stripe < 34 ? RIME : BRICK));
                }
            }
        }
        for (int f : new int[] {LIBRARY, BELFRY, CROWN}) { // floors
            double in = radius(f) - (f == CROWN ? 0 : 2.6);
            int n = (int) Math.ceil(in);
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= in) {
                        set(x, GROUND + f - 1, z, of(d < 3.4 || d > in - 1 ? SILVER : f == CROWN ? Math.abs(d - 9) < 0.6 || Math.abs(d - 18.5) < 0.6 ? SILVER : d < 9 ? FLOOR : EYE : f == BELFRY ? FLOOR : EYE));
                        set(x, GROUND + f - 2, z, of(STONE));
                    }
                }
            }
        }
        for (int h = 0; h < CROWN; h++) { // the light runs up the middle of everything
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    double d = Math.hypot(x, z);
                    if (d < 2.9) {
                        set(x, GROUND + h, z, d < 1.5 ? of(LIGHT) : h % 7 == 0 ? of(SILVER) : of(GLASS));
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) { // the gate
            for (int z = 20; z <= 27; z++) {
                for (int h = 0; h <= 7; h++) {
                    if (Math.abs(x) <= 2 && h < 5 || Math.abs(x) <= 1 && h == 5) {
                        set(x, GROUND + h, z, null);
                        set(x, GROUND - 1, z, of(FLOOR));
                    } else if (get(x, GROUND + h, z) != null || z >= 24 && z <= 26) {
                        set(x, GROUND + h, z, of(SILVER));
                    }
                }
            }
        }
        stair(0, LIBRARY, 100);
        stair(LIBRARY, BELFRY, 20);
        stair(BELFRY, CROWN, 200);
    }

    /** A broad stair against the wall, half a block at a time, going round once or so on its way up. */
    private void stair(int from, int to, double start) {
        int steps = (to - from) * 2;
        double each = to == CROWN ? 9 : 8.6;
        for (int s = 1; s <= steps; s++) {
            double h = from + s / 2.0, wall = Math.min(radius(h), radius(Math.max(0, h - 2))) - 2.6, a0 = start + (s - 1) * each;
            int y = GROUND + (int) Math.floor(h - 0.01), n = (int) Math.ceil(wall) + 1; // the block its top half or whole lies in
            boolean whole = s % 2 == 0;
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double d = Math.hypot(x, z);
                    if (d > wall + 0.6 || d < wall - 3.6 || Math.floorMod((int) Math.round((angle(x, z) - a0) * 100), 36000) >= each * 100) {
                        continue;
                    }
                    set(x, y, z, whole ? of(BRICK) : of(SLAB));
                    if (!whole || y - 1 >= GROUND + from) {
                        set(x, y - 1, z, y - 1 >= GROUND + from ? of(BRICK) : get(x, y - 1, z));
                    }
                    for (int k = 1; k <= 4; k++) {
                        set(x, y + k, z, null);
                    }
                    if (d < wall - 2.9 && s % 4 == 0 && s < steps - 3) {
                        set(x, y + 1, z, of(SILVER)); // posts along the open side
                    }
                    if (to == CROWN && s >= 8 && s <= 9 && d >= wall - 3.6) {
                        for (int k = 1; k <= 4; k++) {
                            set(x, y + k, z, of(ModBlocks.WATCH_SEAL));
                            door.add(new BlockPos(x, y + k, z));
                        }
                    }
                }
            }
        }
    }

    private void rooms() {
        int y = GROUND;
        // the hall: eight columns, and beds nobody has slept in
        for (int k = 0; k < 6; k++) {
            int[] p = polar(11, 30 + 60 * k);
            column(p[0], p[1], y, y + LIBRARY - 2);
        }
        for (int k = 0; k < 5; k++) {
            int[] p = polar(16, 200 + 18 * k);
            set(p[0], y, p[1], of(BRICK));
            set(p[0], y + 1, p[1], of(LIGHT));
        }
        chest(polar(20, 262)[0], y, polar(20, 262)[1]);
        guard(-6, y, 14, 0, 40);
        guard(6, y, 14, 0, 40);
        guard(0, y, -8, 0, 40);
        // the library: what they read to stay awake
        y = GROUND + LIBRARY;
        double in = radius(LIBRARY) - 2.6;
        for (int k = 0; k < 7; k++) {
            double a = 262 + 13 * k;
            int[] p = polar(in - 6, a);
            Direction front = Direction.getNearest(-p[0], 0, -p[1]);
            for (int h = 0; h < 4; h++) {
                if (k != 3) {
                    set(p[0], y + h, p[1], of(ModBlocks.SCROLL_SHELF).setValue(HorizontalDirectionalBlock.FACING, front));
                }
            }
            set(p[0], y + 4, p[1], of(SILVER));
        }
        int[] c = polar(in - 6, 262 + 39);
        chest(c[0], y, c[1]);
        int[] c2 = polar(in - 5, 140);
        chest(c2[0], y, c2[1]);
        guard(-7, y, -3, 0, 0);
        guard(6, y, 7, 0, 0);
        // the belfry: the bell, and lamps round the wall
        y = GROUND + BELFRY;
        box(-1, y - 1, 8, 1, y - 1, 10, of(SILVER));
        set(BELL.getX(), BELL.getY(), BELL.getZ(), of(ModBlocks.WATCH_BELL));
        for (int k = 0; k < 6; k++) {
            int[] p = polar(9.2, 60 * k);
            if (k != 1 && get(p[0], y, p[1]) == null) {
                set(p[0], y, p[1], of(BRICK));
                set(p[0], y + 1, p[1], of(LIGHT));
            }
        }
        int[] c3 = polar(8, 270);
        chest(c3[0], y, c3[1]);
    }

    private void crown() {
        int y = GROUND + CROWN;
        double out = radius(CROWN);
        for (int x = -26; x <= 26; x++) {
            for (int z = -26; z <= 26; z++) {
                double d = Math.hypot(x, z), a = angle(x, z), off = a - Math.round(a / 30) * 30, rib = Math.abs(Math.sin(Math.toRadians(off))) * d;
                for (int h = 0; h <= 26; h++) {
                    double lift = Math.max(0, h - 5) / 17.0, o = d * d / ((out + 0.3) * (out + 0.3)) + lift * lift, i = d * d / ((out - 1.4) * (out - 1.4)) + Math.max(0, h - 5) * Math.max(0, h - 5) / (15.7 * 15.7);
                    if (o <= 1 && i >= 1) {
                        set(x, y + h, z, of(h == 0 || h == 5 || rib < 0.75 || d < 2.6 ? SILVER : GLASS));
                    }
                }
            }
        }
        for (int h = 0; h < 9; h++) { // the spire
            double r = 2.4 * (1 - h / 9.0);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.hypot(x, z) <= r) {
                        set(x, y + 22 + h, z, of(SILVER));
                    }
                }
            }
        }
        for (int k = 0; k < 6; k++) { // six piers to stand behind
            int[] p = polar(13.6, 30 + 60 * k);
            column(p[0], p[1], y, y + 9);
            box(p[0] - 2, y + 9, p[1] - 2, p[0] + 2, y + 9, p[1] + 2, of(SILVER));
            set(p[0], y + 10, p[1], of(LIGHT));
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.hypot(x, z) < 2.4) {
                    set(x, y, z, of(SILVER));
                }
            }
        }
        set(0, y + 1, 0, of(ModBlocks.GREAT_LENS));
    }

    private void draw() {
        rock();
        causeway();
        tower();
        rooms();
        crown();
        stairClear();
        Random r = new Random(77); // drifts of frost on the ice
        for (int i = 0; i < 260; i++) {
            int x = r.nextInt(80) - 40, z = r.nextInt(190) - 36, s = 1 + r.nextInt(3);
            for (int dx = -s; dx <= s; dx++) {
                for (int dz = -s; dz <= s; dz++) {
                    if (dx * dx + dz * dz <= s * s && inside(x + dx, z + dz) && get(x + dx, ICE, z + dz) == null && get(x + dx, ICE + 1, z + dz) == null) {
                        set(x + dx, ICE, z + dz, of(RIME));
                    }
                }
            }
        }
    }

    /** The top of the last stair has to come out on the crown's floor, whatever was drawn over it. */
    private void stairClear() {
        int steps = (CROWN - BELFRY) * 2;
        for (int s = steps - 8; s <= steps; s++) {
            double h = BELFRY + s / 2.0, wall = Math.min(radius(h), radius(h - 2)) - 2.6, a0 = 200 + (s - 1) * 9;
            int y = GROUND + (int) Math.floor(h - 0.01);
            for (int x = -26; x <= 26; x++) {
                for (int z = -26; z <= 26; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= wall && d >= wall - 3.6 && Math.floorMod((int) Math.round((angle(x, z) - a0) * 100), 36000) < 900) {
                        for (int k = 1; k <= 4; k++) {
                            set(x, y + k, z, null);
                        }
                    }
                }
            }
        }
    }

    private Watch() {
    }
}
