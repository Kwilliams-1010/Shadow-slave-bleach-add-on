package com.ssbleach.palace;

import com.ssbleach.forest.ForestFeatures;
import com.ssbleach.forest.MenosTrunk;
import com.ssbleach.hueco.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Falling Palace: a castle on an island in the sky, and five smaller islands tied to it by bridges. */
public final class Skyhold {
    /** What you stand on, the king's floor, and the lowest and highest anything is built. */
    public static final int G = 128, KING = G + 3, LOW = 50, HIGH = 194, FALL = G - 46;
    public static final Vec3 ARRIVAL = new Vec3(0.5, G, 46.5), THRONE = new Vec3(0.5, KING, -61.5);
    static final int ROOM = 21;
    private static final int MIDDLE = -18, WIDE = 46, LONG = 78;

    /** Where a Murmur waits, and how big it is. */
    public record Post(int id, Vec3 at, float yaw, int size) {
    }

    /** One of the five smaller islands. */
    public enum Isle {
        SPRINGS(-94, 14, G - 3), FEAST(94, 14, G + 3), FORGE(-98, -64, G - 5), LOOM(98, -64, G + 2), QUIET(0, -150, G + 6);

        public final int x, z, y;

        Isle(int x, int z, int y) {
            this.x = x;
            this.z = z;
            this.y = y;
        }

        public Vec3 middle() {
            return new Vec3(x + 0.5, y, z + 0.5);
        }

        public boolean holds(Vec3 p) {
            return Math.hypot(p.x - x - 0.5, p.z - z - 0.5) < 27 && p.y > y - 6 && p.y < y + 56;
        }
    }

    private static Skyhold drawn;

    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>(500_000);
    private final List<Post> posts = new ArrayList<>();
    private final List<BlockPos> chests = new ArrayList<>(), door = new ArrayList<>(), baskets = new ArrayList<>();
    private final List<List<BlockPos>> cloths = new ArrayList<>();

    private static synchronized Skyhold drawn() {
        if (drawn == null) {
            Skyhold s = new Skyhold();
            s.draw();
            drawn = s;
        }
        return drawn;
    }

    public static boolean inside(int x, int z) {
        return x >= -126 && x <= 126 && z >= -178 && z <= 64;
    }

    public static BlockState at(int x, int y, int z) {
        return drawn().blocks.get(BlockPos.asLong(x, y, z));
    }

    public static List<Post> posts() {
        return drawn().posts;
    }

    public static List<BlockPos> chests() {
        return drawn().chests;
    }

    static List<BlockPos> door() {
        return drawn().door;
    }

    /** Everywhere a basket can be. Only some are full at a time. */
    public static List<BlockPos> baskets() {
        return drawn().baskets;
    }

    /** The steps up the loom, lowest first. */
    public static List<List<BlockPos>> cloths() {
        return drawn().cloths;
    }

    public static int loomTop() {
        return Isle.LOOM.y + 2 + drawn().cloths.size();
    }

    static boolean withTheKing(Vec3 p) {
        return Math.hypot(p.x - THRONE.x, p.z - THRONE.z) < ROOM && p.y > KING - 1.5 && p.y < KING + 30;
    }

    static boolean insideTheCastle(Vec3 p) {
        return withTheKing(p) || Math.abs(p.x - 0.5) < 13 && p.z < 14.5 && p.z > -43 && p.y > G - 1 && p.y < G + 26;
    }

    // ---- small tools

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static final Supplier<Block> STONE = ModBlocks.CLOUDSTONE, BRICK = ModBlocks.PALACE_BRICKS, FLOOR = ModBlocks.PALACE_FLOOR, TILE = ModBlocks.LAPIS_TILE, GOLD = ModBlocks.GILDED_TRIM, GLASS = ModBlocks.DAWN_GLASS, LAMP = ModBlocks.DAWN_LAMP, TURF = ModBlocks.DAWN_TURF, BEAM = ModBlocks.RED_BEAM, SLAB = ModBlocks.PALACE_SLAB, CLOUD = ModBlocks.CLOUD;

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

    private void chest(int x, int y, int z, Direction faces) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, faces));
        chests.add(new BlockPos(x, y, z));
    }

    private void post(int x, int y, int z, float yaw, int size) {
        posts.add(new Post(posts.size(), new Vec3(x + 0.5, y, z + 0.5), yaw, size));
    }

    private void column(int x, int z, int from, int to) {
        for (int y = from; y < to; y++) {
            int step = y - from + 1, form = step <= 4 ? step : 0;
            double r = MenosTrunk.radius(0, form);
            var rim = ForestFeatures.rim(ModBlocks.PALACE_COLUMN.get(), 0, form);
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

    /** A lamp on a short post. */
    private void lamp(int x, int y, int z) {
        set(x, y, z, of(GOLD));
        set(x, y + 1, z, of(LAMP));
    }

    private static double edge(double a, int k) {
        return 1 + 0.045 * Math.sin(a * 5 + k) + 0.03 * Math.sin(a * 11 + k * 2) + 0.015 * Math.sin(a * 23 + k);
    }

    /** Rock that hangs in the sky: flat on top, and coming to rough points underneath. */
    private void isle(int cx, int cz, int rx, int rz, int g, int deep, int k) {
        for (int x = -rx - 4; x <= rx + 4; x++) {
            for (int z = -rz - 4; z <= rz + 4; z++) {
                double a = Math.atan2(z, x), d = Math.hypot(x / (double) rx, z / (double) rz) / edge(a, k);
                if (d > 1) {
                    continue;
                }
                double tooth = 0.5 + 0.5 * Math.sin((x + cx) * 0.42 + k) * Math.cos((z + cz) * 0.37 - k);
                int down = 2 + (int) (deep * (1 - Math.pow(d, 1.6)) * (0.55 + 0.45 * tooth));
                for (int y = 1; y <= down; y++) {
                    set(cx + x, g - y, cz + z, of(y == 1 ? TURF : STONE));
                }
                if (d > 0.86 && Math.sin(a * 7 + k) > 0.35) { // clouds caught on the edge
                    set(cx + x, g - 3 - (int) (3 * tooth), cz + z, of(CLOUD));
                }
            }
        }
    }

    /** A round tower with a pointed roof. */
    private void tower(int cx, int cz, int r, int g, int tall) {
        for (int x = -r - 2; x <= r + 2; x++) {
            for (int z = -r - 2; z <= r + 2; z++) {
                double d = Math.hypot(x, z), a = Math.toDegrees(Math.atan2(z, x));
                for (int h = -1; h <= tall; h++) {
                    boolean ring = h == 0 || h == tall || h == tall - 5 || h == tall / 2;
                    if (d <= r + 0.35 || ring && d <= r + 1.2) {
                        boolean lit = !ring && h % 8 > 3 && h % 8 < 7 && Math.abs(Math.floorMod((int) Math.round(a), 90) - 45) < 40 / r && d > r - 1;
                        set(cx + x, g + h, cz + z, of(ring ? GOLD : lit ? LAMP : BRICK));
                    }
                }
                int roof = r * 3 + 2;
                for (int h = 1; h <= roof; h++) {
                    double k = 1 - h / (double) roof, w = (r + 1.9) * k * (0.72 + 0.28 * k);
                    if (d <= w || h == roof && d < 0.5) {
                        set(cx + x, g + tall + h, cz + z, of(d < 0.5 && h >= roof - 3 ? GOLD : TILE));
                    }
                }
            }
        }
        set(cx, g + tall + r * 3 + 3, cz, of(GOLD));
        set(cx, g + tall + r * 3 + 4, cz, of(LAMP));
    }

    /** A long roof with a ridge down the middle, along z. */
    private void roof(int half, int z0, int z1, int y, double slope, boolean trim) {
        for (int z = z0; z <= z1; z++) {
            boolean end = z == z0 || z == z1;
            for (int x = -half; x <= half; x++) {
                int h = y + (int) Math.round((half - Math.abs(x)) * slope);
                set(x, h, z, of(x == 0 || end && trim ? GOLD : TILE));
                set(x, h - 1, z, of(x == 0 ? GOLD : TILE));
                if (z == z0 + 2 || z == z1 - 2) {
                    for (int q = y - 1; q < h - 1; q++) {
                        set(x, q, z, Math.abs(x) <= half - 2 ? of(BRICK) : get(x, q, z));
                    }
                }
            }
        }
    }

    private void draw() {
        isle(0, MIDDLE, WIDE, LONG, G, 34, 1);
        paths();
        hall();
        library();
        kingsRoom();
        for (int s = -1; s <= 1; s += 2) {
            tower(20 * s, 12, 4, G, 26);
            tower(26 * s, -42, 5, G, 38);
            tower(24 * s, -80, 4, G, 30);
        }
        bridge(-37, 14, -71, 14, G, Isle.SPRINGS.y);
        bridge(37, 14, 71, 14, G, Isle.FEAST.y);
        bridge(-33, -64, -75, -64, G, Isle.FORGE.y);
        bridge(33, -64, 75, -64, G, Isle.LOOM.y);
        bridge(0, -87, 0, -127, G, Isle.QUIET.y);
        springs();
        feast();
        forge();
        loom();
        quiet();
        // the chain it all hung from, broken off a long way down
        for (int y = LOW; y < G - 24; y++) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    int n = Math.floorDiv(y, 11);
                    for (int k = n - 1; k <= n + 1; k++) {
                        double up = Math.max(0, Math.abs(y - (k * 11 + 5.5)) - 4), side = (k & 1) == 0 ? x : z, out = (k & 1) == 0 ? z : x;
                        if (Math.hypot(Math.hypot(up, side) - 3, out) < 1.4 && get(x, y, z + MIDDLE) == null) {
                            set(x, y, z + MIDDLE, of(ModBlocks.FETTER_IRON));
                        }
                    }
                }
            }
        }
        // banks of cloud round about
        for (int k = 0; k < 26; k++) {
            double a = k * 2.399, far = 56 + 9 * (k % 7);
            int cx = (int) (Math.cos(a) * far), cz = MIDDLE - 20 + (int) (Math.sin(a) * far * 1.1), cy = G - 20 - (k * 7) % 22, r = 6 + k % 5;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    for (int y = -2; y <= 2; y++) {
                        if (x * x + z * z + y * y * r * r / 5.0 < r * r * (0.8 + 0.2 * Math.sin(x * 1.1 + k) * Math.cos(z * 0.9)) && inside(cx + x, cz + z) && get(cx + x, cy + y, cz + z) == null) {
                            set(cx + x, cy + y, cz + z, of(CLOUD));
                        }
                    }
                }
            }
        }
    }

    /** The forecourt, and the walk that goes round the castle to the bridges. */
    private void paths() {
        for (int x = -WIDE; x <= WIDE; x++) {
            for (int z = -98; z <= 62; z++) {
                double a = Math.atan2(z - MIDDLE, x), d = Math.hypot(x / (double) WIDE, (z - MIDDLE) / (double) LONG), ring = Math.abs(d - 0.84) * 40, court = Math.hypot(x, z - 42);
                if (get(x, G - 1, z) == null) {
                    continue;
                }
                boolean way = Math.abs(x) <= 5 && z > 15 && z < 40;
                if (way || court < 11.5 || ring < 2.6) {
                    boolean trim = way ? Math.abs(x) == 5 : court < 11.5 ? court > 10.6 || Math.abs(court - 5) < 0.6 : ring > 1.9;
                    set(x, G - 1, z, of(trim ? GOLD : way || court < 11.5 ? FLOOR : BRICK));
                }
            }
        }
        for (int z = 20; z <= 32; z += 6) {
            lamp(-7, G, z);
            lamp(7, G, z);
        }
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(30 + 60 * k);
            if (k != 4) { // not in the middle of the way
                lamp((int) Math.round(13 * Math.cos(a)), G, 42 + (int) Math.round(13 * Math.sin(a)));
            }
        }
        for (int k = 0; k < 22; k++) {
            double a = Math.toRadians(k * 360 / 22.0 + 8);
            int x = (int) Math.round(WIDE * 0.93 * Math.cos(a)), z = MIDDLE + (int) Math.round(LONG * 0.93 * Math.sin(a));
            if (get(x, G - 1, z) != null) {
                lamp(x, G, z);
            }
        }
        post(-38, G, -14, 90, 2);
        post(38, G, -14, -90, 2);
        post(-34, G, -46, 90, 1);
        post(34, G, -46, -90, 1);
        post(-22, G, 34, 180, 1);
        post(22, G, 34, 180, 1);
    }

    private void hall() {
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 16; z++) {
                boolean wall = Math.abs(x) >= 14 || z <= -14 || z >= 15;
                set(x, G - 1, z, of(wall ? GOLD : Math.abs(x) <= 3 ? Math.abs(x) == 3 ? GOLD : TILE : Math.floorMod(x + z, 8) == 0 && Math.floorMod(x - z, 8) == 0 ? GOLD : FLOOR));
                for (int h = 0; h < 18; h++) {
                    boolean band = h == 0 || h == 10 || h == 17, glass = Math.abs(x) >= 14 && Math.floorMod(z + 15, 6) >= 2 && Math.floorMod(z + 15, 6) <= 3 && h >= 3 && h <= 8 && z > -13 && z < 14;
                    set(x, G + h, z, wall ? of(band ? GOLD : glass ? GLASS : BRICK) : null);
                }
            }
        }
        roof(18, -17, 18, G + 17, 0.8, true);
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -9; z <= 9; z += 6) {
                column(9 * s, z, G, G + 15);
                box(9 * s - 2, G + 15, z - 2, 9 * s + 2, G + 15, z + 2, of(GOLD));
                lamp(12 * s, G, z + 3);
            }
        }
        for (int z = -8; z <= 10; z += 6) { // lamps on long chains
            set(0, G + 13, z, of(LAMP));
            set(0, G + 14, z, of(GOLD));
            for (int h = 15; h < 31; h++) {
                if (get(0, G + h, z) == null) {
                    set(0, G + h, z, Blocks.CHAIN.defaultBlockState());
                }
            }
        }
        for (int x = -5; x <= 5; x++) { // the great door
            for (int h = 0; h <= 11; h++) {
                double arch = Math.hypot(x / 3.6, Math.max(0, h - 6) / 3.6);
                for (int z = 15; z <= 17; z++) {
                    if (arch < 1 && Math.abs(x) <= 3) {
                        set(x, G + h, z, z == 15 ? of(ModBlocks.PALACE_SEAL) : null);
                        if (z == 15) {
                            door.add(new BlockPos(x, G + h, z));
                        }
                    } else if (arch < 1.5) {
                        set(x, G + h, z, of(GOLD));
                    }
                }
            }
        }
        box(-5, G - 1, 15, 5, G - 1, 18, of(FLOOR));
        for (int x = -7; x <= 7; x++) { // a round window over the door, and a tall one on each side
            for (int y = -7; y <= 7; y++) {
                double d = Math.hypot(x, y), a = Math.atan2(y, x);
                for (int z = 14; z <= 16; z++) {
                    if (d < 6.4 && get(x, G + 20 + y, z) != null) {
                        boolean gold = d > 5.3 || d < 1.3 || Math.abs(Math.sin(a * 4)) * d < 0.75;
                        set(x, G + 20 + y, z, z == 14 ? null : of(gold ? GOLD : GLASS));
                    }
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int h = 2; h <= 9; h++) {
                for (int w = 8; w <= 11; w++) {
                    boolean frame = w == 8 || w == 11 || h == 2 || h == 9;
                    set(s * w, G + h, 16, of(frame ? GOLD : GLASS));
                    set(s * w, G + h, 15, of(frame ? GOLD : GLASS));
                }
            }
        }
        chest(-12, G, -11, Direction.EAST);
        chest(12, G, -11, Direction.WEST);
        post(-5, G, 2, 0, 3);
        post(5, G, 2, 0, 3);
        post(-5, G, -7, 0, 3);
        post(5, G, -7, 0, 3);
        post(0, G, -3, 0, 2);
    }

    private void library() {
        for (int x = -13; x <= 13; x++) {
            for (int z = -43; z <= -16; z++) {
                boolean wall = Math.abs(x) >= 12 || z <= -42;
                set(x, G - 1, z, of(wall || Math.abs(x) == 3 ? GOLD : Math.abs(x) < 3 ? TILE : FLOOR));
                for (int h = 0; h < 13; h++) {
                    boolean glass = Math.abs(x) >= 12 && (z == -22 || z == -23 || z == -30 || z == -31) && h > 4 && h < 10;
                    set(x, G + h, z, wall ? of(h == 0 || h == 12 ? GOLD : glass ? GLASS : BRICK) : null);
                }
            }
        }
        roof(15, -44, -17, G + 12, 0.7, true);
        box(-3, G, -17, 3, G + 7, -14, null);
        for (int z = -17; z <= -14; z++) {
            for (int h = 0; h <= 8; h++) {
                for (int s = -4; s <= 4; s += 8) {
                    set(s, G + h, z, of(GOLD));
                }
                if (h == 8) {
                    box(-4, G + 8, z, 4, G + 8, z, of(GOLD));
                }
            }
        }
        BlockState shelf = of(ModBlocks.SCROLL_SHELF);
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -34; z <= -19; z++) {
                boolean window = z == -22 || z == -23 || z == -30 || z == -31;
                for (int h = 0; h < (window ? 3 : 7); h++) {
                    set(11 * s, G + h, z, shelf.setValue(HorizontalDirectionalBlock.FACING, s < 0 ? Direction.EAST : Direction.WEST));
                }
            }
            for (int z = -33; z <= -20; z += 13) {
                lamp(8 * s, G, z);
            }
            for (int x = 5; x <= 8; x++) { // rows of shelves standing out into the room
                for (int h = 0; h < 4; h++) {
                    set(x * s, G + h, -25, shelf.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
                    set(x * s, G + h, -26, shelf.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
                }
            }
            chest(9 * s, G, -29, s < 0 ? Direction.EAST : Direction.WEST);
        }
        // half steps up to the king's floor
        for (int z = -47; z <= -36; z++) {
            int half = Mth.clamp((-36 - z) + 1, 0, 6);
            for (int x = -4; x <= 4; x++) {
                boolean side = Math.abs(x) == 4;
                for (int h = -1; h < 12; h++) {
                    if (z < -41 || h >= 0) {
                        set(x, G + h, z, side && z < -41 ? of(h == 8 ? GOLD : BRICK) : h > 8 && z < -41 ? of(h == 9 ? GOLD : BRICK) : h * 2 < half - 1 ? of(BRICK) : h * 2 == half - 1 ? of(SLAB) : null);
                    }
                }
                set(x, G - 1, z, of(BRICK));
            }
        }
    }

    private void kingsRoom() {
        int cz = -62, wide = ROOM + 3;
        for (int x = -wide; x <= wide; x++) {
            for (int z = -wide; z <= wide; z++) {
                double d = Math.hypot(x, z), a = Math.toDegrees(Math.atan2(x, z)), off = a - Math.round(a / 30) * 30, rib = Math.abs(Math.sin(Math.toRadians(off))) * d;
                if (d > ROOM + 1.7) {
                    continue;
                }
                boolean gate = z > 0 && Math.abs(x) <= 3;
                for (int h = -4; h <= 14; h++) {
                    int y = KING + h;
                    if (h < 0) {
                        boolean gold = Math.abs(d - 7) < 0.6 || Math.abs(d - 14) < 0.6 || d > ROOM - 1 || rib < 0.55 && d > 7;
                        set(x, y, cz + z, of(h < -1 ? BRICK : gold ? GOLD : d < 7 ? TILE : FLOOR));
                    } else if (d < ROOM - 0.4) {
                        set(x, y, cz + z, null);
                    } else {
                        boolean band = h == 0 || h == 14, glass = rib > 2.4 && h > 2 && h < 11;
                        set(x, y, cz + z, gate && h < 6 ? null : gate && h == 6 ? of(GOLD) : of(band || rib < 1 ? GOLD : glass ? GLASS : BRICK));
                    }
                }
                for (int h = 0; h <= 17; h++) { // the dome, open at the top
                    double o = d * d / 520 + h * h / 289.0, i = d * d / 430.0 + h * h / 232.0;
                    if (o <= 1 && i >= 1 && d > 5) {
                        set(x, KING + 15 + h, cz + z, of(rib < 0.9 || h == 0 || d < 6.6 ? GOLD : GLASS));
                    }
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5 + 45 * k);
            int x = (int) Math.round(16 * Math.sin(a)), z = cz + (int) Math.round(16 * Math.cos(a));
            column(x, z, KING, KING + 11);
            box(x - 1, KING + 11, z - 1, x + 1, KING + 11, z + 1, of(GOLD));
            set(x, KING + 12, z, of(LAMP));
        }
        // the throne, with nobody on it
        box(-3, KING, cz - 20, 3, KING, cz - 17, of(GOLD));
        box(-2, KING + 1, cz - 20, 2, KING + 1, cz - 18, of(TILE));
        box(-2, KING + 2, cz - 20, 2, KING + 7, cz - 20, of(GOLD));
        box(-1, KING + 3, cz - 20, 1, KING + 6, cz - 20, of(TILE));
        box(-2, KING + 2, cz - 19, -2, KING + 2, cz - 18, of(GOLD));
        box(2, KING + 2, cz - 19, 2, KING + 2, cz - 18, of(GOLD));
        set(0, KING + 8, cz - 20, of(LAMP));
    }

    /** Five wide, with a rail, and it sags a little in the middle. */
    private void bridge(int x0, int z0, int x1, int z1, int y0, int y1) {
        boolean alongX = z0 == z1;
        int n = Math.abs(alongX ? x1 - x0 : z1 - z0), sx = Integer.signum(x1 - x0), sz = Integer.signum(z1 - z0);
        for (int i = -4; i <= n + 4; i++) {
            double t = Mth.clamp(i / (double) n, 0, 1);
            int halves = (int) Math.round(2 * (y0 + (y1 - y0) * t * t * (3 - 2 * t) - 1.4 * Math.sin(Math.PI * t)));
            int whole = Math.floorDiv(halves, 2);
            boolean half = (halves & 1) != 0;
            for (int w = -3; w <= 3; w++) {
                int x = x0 + sx * i + (alongX ? 0 : w), z = z0 + sz * i + (alongX ? w : 0);
                boolean over = get(x, whole - 1, z) != null && i < 2 || get(x, whole - 1, z) != null && i > n - 2;
                if (Math.abs(w) == 3) {
                    if (!over) {
                        set(x, whole - 1, z, of(GOLD));
                        set(x, whole, z, of(BEAM));
                        if (Math.floorMod(i, 6) == 3) {
                            set(x, whole + 1, z, of(LAMP));
                        }
                    }
                    continue;
                }
                set(x, whole - 1, z, of(w == 0 ? FLOOR : BRICK));
                if (half) {
                    set(x, whole, z, of(SLAB));
                } else {
                    set(x, whole, z, null);
                }
                for (int k = 1; k <= 3; k++) {
                    set(x, whole + k, z, null);
                }
            }
        }
    }

    private void plaza(Isle i, int r, Supplier<Block> main) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z);
                if (d <= r) {
                    set(i.x + x, i.y - 1, i.z + z, of(d > r - 1 ? GOLD : main));
                }
            }
        }
    }

    private void lamps(Isle i, double r, int n) {
        for (int k = 0; k < n; k++) {
            double a = Math.toRadians(360.0 * k / n + 180.0 / n);
            lamp(i.x + (int) Math.round(r * Math.cos(a)), i.y, i.z + (int) Math.round(r * Math.sin(a)));
        }
    }

    /** Six pools, hot and cold by turns, round a little roof on posts. */
    private void springs() {
        Isle i = Isle.SPRINGS;
        isle(i.x, i.z, 25, 25, i.y, 20, 3);
        plaza(i, 21, BRICK);
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(30 + 60 * k);
            int px = i.x + (int) Math.round(13 * Math.cos(a)), pz = i.z + (int) Math.round(13 * Math.sin(a));
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    double d = Math.hypot(x, z);
                    if (d < 4.9) {
                        set(px + x, i.y - 1, pz + z, d < 3.9 ? of(k % 2 == 0 ? ModBlocks.WARM_SPRING : ModBlocks.COLD_SPRING) : of(GOLD));
                        set(px + x, i.y - 2, pz + z, of(FLOOR));
                    }
                }
            }
        }
        pavilion(i.x, i.y, i.z, 4, 6);
        chest(i.x - 3, i.y, i.z + 2, Direction.EAST);
        lamps(i, 21, 12);
    }

    private void pavilion(int cx, int y, int cz, int r, int tall) {
        for (int x = -r; x <= r; x += 2 * r) {
            for (int z = -r; z <= r; z += 2 * r) {
                box(cx + x, y, cz + z, cx + x, y + tall - 1, cz + z, of(BEAM));
            }
        }
        for (int h = 0; h <= r + 2; h++) {
            int w = r + 2 - h;
            for (int x = -w; x <= w; x++) {
                for (int z = -w; z <= w; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) >= w - 1) {
                        set(cx + x, y + tall + h, cz + z, of(Math.abs(x) == Math.abs(z) ? GOLD : TILE));
                    }
                }
            }
        }
        set(cx, y + tall + r + 1, cz, of(LAMP));
    }

    /** Six kitchens of different heights, with planks from roof to roof. */
    private void feast() {
        Isle i = Isle.FEAST;
        isle(i.x, i.z, 25, 25, i.y, 20, 5);
        plaza(i, 9, FLOOR);
        int[] tall = {4, 6, 8, 10, 8, 6};
        int[][] at = new int[6][];
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(210 + 60 * k + 30);
            at[k] = new int[] {i.x + (int) Math.round(16 * Math.cos(a)), i.z + (int) Math.round(16 * Math.sin(a))};
            int hx = at[k][0], hz = at[k][1], h = tall[k];
            Direction in = Direction.getNearest(i.x - hx, 0, i.z - hz);
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean wall = Math.abs(x) == 3 || Math.abs(z) == 3, corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    set(hx + x, i.y - 1, hz + z, of(FLOOR));
                    for (int y = 0; y < h; y++) {
                        set(hx + x, i.y + y, hz + z, y == h - 1 ? of(wall ? GOLD : TILE) : wall ? of(corner ? BEAM : y % 4 == 2 && (x == 0 || z == 0) ? LAMP : BRICK) : null);
                    }
                }
            }
            for (int s = -1; s <= 1; s++) {
                for (int y = 0; y < 3; y++) {
                    set(hx + in.getStepX() * 3 + (in.getStepX() == 0 ? s : 0), i.y + y, hz + in.getStepZ() * 3 + (in.getStepZ() == 0 ? s : 0), null);
                }
            }
            baskets.add(new BlockPos(hx + 2, i.y + h, hz - 2));
            baskets.add(new BlockPos(hx, i.y, hz));
        }
        for (int k = 0; k < 5; k++) { // planks
            int[] a = at[k], b = at[k + 1];
            int n = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
            for (int s = 0; s <= n; s++) {
                double t = s / (double) n, out = Mth.clamp((t - 0.22) / 0.56, 0, 1);
                int x = (int) Math.round(Mth.lerp(t, a[0], b[0])), z = (int) Math.round(Mth.lerp(t, a[1], b[1])), y = i.y - 1 + (int) Math.round(Mth.lerp(out, tall[k], tall[k + 1]));
                for (int dx = 0; dx <= 1; dx++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        if (get(x + dx, y, z + dz) == null) {
                            set(x + dx, y, z + dz, of(BEAM));
                        }
                    }
                }
            }
        }
        // steps up to the lowest roof, on the side that faces the bridge
        int fx = at[0][0], fz = at[0][1];
        for (int s = 0; s < 8; s++) {
            for (int w = -1; w <= 1; w++) {
                int x = fx - 11 + s, half = s;
                for (int h = 0; h * 2 <= half; h++) {
                    set(x, i.y + h, fz + w, of(h * 2 == half ? SLAB : BRICK));
                }
            }
        }
        box(i.x - 2, i.y, i.z - 1, i.x + 2, i.y, i.z + 1, of(BEAM)); // the table
        for (int y = 1; y <= 3; y++) {
            for (int x = -2; x <= 2; x++) {
                set(i.x + x, i.y + y, i.z, null);
            }
        }
        chest(i.x, i.y, i.z + 7, Direction.NORTH);
        lamps(i, 8, 8);
    }

    private void forge() {
        Isle i = Isle.FORGE;
        isle(i.x, i.z, 25, 25, i.y, 20, 7);
        plaza(i, 20, FLOOR);
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5 + 45 * k);
            int x = i.x + (int) Math.round(20.5 * Math.cos(a)), z = i.z + (int) Math.round(20.5 * Math.sin(a));
            box(x, i.y, z, x, i.y + 5, z, of(BEAM));
            set(x, i.y + 6, z, of(GOLD));
            set(x, i.y + 7, z, of(LAMP));
        }
        for (int x = -2; x <= 2; x++) { // the forge, at the far side
            for (int z = -3; z <= 3; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 3;
                set(i.x - 17 + x, i.y, i.z + z, of(rim ? BRICK : ModBlocks.HOT_CINDER));
                if (rim && x == -2) {
                    box(i.x - 19, i.y + 1, i.z + z, i.x - 19, i.y + 6, i.z + z, of(BRICK));
                }
            }
        }
        box(i.x - 19, i.y + 7, i.z - 1, i.x - 19, i.y + 12, i.z + 1, of(BRICK));
        for (int x = -20; x <= 20; x++) { // rings on the floor, to fight inside
            for (int z = -20; z <= 20; z++) {
                double d = Math.hypot(x, z);
                if (Math.abs(d - 13) < 0.6 || Math.abs(d - 4) < 0.6) {
                    set(i.x + x, i.y - 1, i.z + z, of(GOLD));
                } else if (d < 4) {
                    set(i.x + x, i.y - 1, i.z + z, of(TILE));
                } else if (d > 13 && d < 19) {
                    set(i.x + x, i.y - 1, i.z + z, of(BRICK));
                }
            }
        }
        for (int z = -6; z <= 6; z += 12) { // a roof over the fire
            box(i.x - 20, i.y, i.z + z, i.x - 20, i.y + 6, i.z + z, of(BEAM));
            box(i.x - 11, i.y, i.z + z, i.x - 11, i.y + 6, i.z + z, of(BEAM));
        }
        for (int z = -8; z <= 8; z++) {
            int h = 7 + (int) Math.round((8 - Math.abs(z)) * 0.5);
            for (int x = -22; x <= -9; x++) {
                if (x < -20 || x > -18 || Math.abs(z) > 1) {
                    set(i.x + x, i.y + h, i.z + z, of(z == 0 || x == -22 || x == -9 ? GOLD : TILE));
                }
            }
        }
        for (int k = -1; k <= 1; k++) {
            double a = k * 0.5;
            int x = i.x + (int) Math.round(16.5 * Math.cos(a + 1.57)), z = i.z + (int) Math.round(16.5 * Math.sin(a + 1.57));
            blade(x, i.y, z, 9 - 2 * Math.abs(k));
            blade(x, i.y, 2 * i.z - z, 9 - 2 * Math.abs(k));
        }
        set(i.x - 13, i.y, i.z + 3, Blocks.ANVIL.defaultBlockState());
        chest(i.x - 14, i.y, i.z - 5, Direction.EAST);
        lamps(i, 23, 4);
    }

    /** A great sword, point down in the floor. */
    private void blade(int x, int y, int z, int tall) {
        box(x, y, z, x, y + tall - 1, z, of(ModBlocks.WATCH_SILVER));
        box(x - 1, y + tall, z, x + 1, y + tall, z, of(GOLD));
        box(x, y + tall + 1, z, x, y + tall + 2, z, of(BEAM));
        set(x, y + tall + 3, z, of(GOLD));
    }

    /** A spindle forty blocks high, with steps of cloth winding up round it. */
    private void loom() {
        Isle i = Isle.LOOM;
        isle(i.x, i.z, 25, 25, i.y, 20, 9);
        plaza(i, 13, BRICK);
        int n = 36, top = i.y + 2 + n;
        for (int k = 0; k < n; k++) {
            double a = Math.toRadians(180 + k * 31.0);
            int x = i.x + (int) Math.round(7.6 * Math.cos(a)), z = i.z + (int) Math.round(7.6 * Math.sin(a)), y = i.y + 1 + k;
            List<BlockPos> step = new ArrayList<>();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    step.add(new BlockPos(x + dx, y, z + dz));
                }
            }
            cloths.add(step);
        }
        for (int y = i.y; y < top; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    double d = Math.hypot(x, z), w = 2.3 + 0.7 * Math.pow(Math.abs(Math.sin((y - i.y) * Math.PI / 12)), 2);
                    if (d < w) {
                        boolean band = (y - i.y) % 12 == 0;
                        set(i.x + x, y, i.z + z, of(band ? GOLD : new Supplier[] {ModBlocks.CLOTH_RED, ModBlocks.CLOTH_BLUE, ModBlocks.CLOTH_GOLD, ModBlocks.CLOTH_WHITE, ModBlocks.CLOTH_BLACK}[Math.floorMod((y - i.y) / 12 + (int) (Math.toDegrees(Math.atan2(z, x)) + 180 + y * 14) / 72, 5)]));
                    }
                }
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                double d = Math.hypot(x, z);
                if (d < 4.7) {
                    set(i.x + x, top - 1, i.z + z, of(d > 3.7 ? GOLD : FLOOR));
                }
            }
        }
        lamp(i.x, top, i.z);
        for (int k = 0; k < 5; k++) { // five poles, each flying one colour
            double a = Math.toRadians(36 + 72 * k);
            int x = i.x + (int) Math.round(18 * Math.cos(a)), z = i.z + (int) Math.round(18 * Math.sin(a));
            box(x, i.y, z, x, i.y + 15, z, of(BEAM));
            set(x, i.y + 16, z, of(LAMP));
            Supplier<Block> c = List.<Supplier<Block>>of(ModBlocks.CLOTH_RED, ModBlocks.CLOTH_BLUE, ModBlocks.CLOTH_GOLD, ModBlocks.CLOTH_WHITE, ModBlocks.CLOTH_BLACK).get(k);
            int sx = x > i.x ? -1 : 1;
            for (int w = 1; w <= 3; w++) {
                box(x + sx * w, i.y + 6 + w, z, x + sx * w, i.y + 14, z, of(c));
            }
        }
        chest(i.x, i.y, i.z + 10, Direction.NORTH);
        lamps(i, 13, 6);
    }

    /** One quiet room, white walls and a black floor. */
    private void quiet() {
        Isle i = Isle.QUIET;
        isle(i.x, i.z, 25, 25, i.y, 20, 11);
        for (int x = -15; x <= 15; x++) {
            for (int z = -14; z <= 14; z++) {
                boolean wall = Math.abs(x) >= 14 || Math.abs(z) >= 13;
                double d = Math.hypot(x, z);
                set(i.x + x, i.y - 1, i.z + z, of(wall ? BEAM : d < 11.4 && d > 9.2 && Math.atan2(z, x) < 2.6 ? ModBlocks.HUSH_STONE : ModBlocks.PAPER_FLOOR));
                for (int h = 0; h < 10; h++) {
                    boolean post = Math.floorMod(x + 15, 6) == 0 || Math.floorMod(z + 14, 7) == 0;
                    set(i.x + x, i.y + h, i.z + z, wall ? of(h == 0 || h == 9 || post ? BEAM : ModBlocks.PAPER_WALL) : null);
                }
            }
        }
        int cz = i.z;
        for (int z = -17; z <= 17; z++) {
            for (int x = -17; x <= 17; x++) {
                int h = i.y + 9 + (int) Math.round((17 - Math.abs(x)) * 0.6);
                set(i.x + x, h, cz + z, of(x == 0 || Math.abs(z) == 17 ? GOLD : TILE));
                if (Math.abs(z) == 14) {
                    for (int y = i.y + 10; y < h; y++) {
                        set(i.x + x, y, cz + z, of(ModBlocks.PAPER_WALL));
                    }
                }
            }
        }
        for (int x = -2; x <= 2; x++) { // the way in
            for (int z = 13; z <= 15; z++) {
                for (int h = 0; h < 5; h++) {
                    set(i.x + x, i.y + h, cz + z, null);
                }
            }
        }
        for (int x = -10; x <= 10; x += 20) {
            for (int z = -9; z <= 9; z += 9) {
                lamp(i.x + x, i.y, cz + z);
            }
        }
        chest(i.x + 8, i.y, cz - 11, Direction.SOUTH);
    }

    private Skyhold() {
    }
}
