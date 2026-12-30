package com.ssbleach.nine;

import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.seireitei.ScrollShelf;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Broken Room: somebody's house, in nine pieces, hung up on chains over nothing. You walk round eight of them to get to the ninth. */
final class RoomShape implements NineFeature.Drawing {
    static final RoomShape IT = new RoomShape();
    static final int LOW = 40, HIGH = 130, PARTS = 8, MIDDLE = 102;
    static final double RING = 46, SIZE = 11.5, CENTRE = 24;

    private RoomShape() {
    }

    static double angle(int k) {
        return Math.toRadians(90 + 45 * k);
    }

    static int height(int k) {
        return 86 + 2 * k;
    }

    /** The middle of a piece, standing on it. */
    static Vec3 part(int k) {
        return new Vec3(0.5 + RING * Math.cos(angle(k)), height(k), 0.5 + RING * Math.sin(angle(k)));
    }

    /** Where what's left of him lies on each: the far side of it from the way in. */
    static Vec3 piece(int k) {
        Vec3 p = part(k);
        double a = angle(k);
        return p.add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
    }

    static Vec3 arrival() {
        double a = angle(0);
        return part(0).add(-Math.cos(a) * 4 + Math.sin(a) * 5, 0, -Math.sin(a) * 4 - Math.cos(a) * 5);
    }

    static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    /** What isn't there until all eight have been picked up. */
    static List<BlockPos> bridge() {
        List<BlockPos> out = new ArrayList<>();
        double a = angle(PARTS - 1);
        for (int x = -48; x <= 48; x++) {
            for (int z = -48; z <= 48; z++) {
                double along = x * Math.cos(a) + z * Math.sin(a), across = Math.abs(-x * Math.sin(a) + z * Math.cos(a));
                if (across < 1.7 && along > CENTRE - 3 && along < RING - SIZE + 3) {
                    double t = (along - (CENTRE - 2)) / (RING - SIZE - CENTRE + 4);
                    out.add(new BlockPos(x, (int) Math.round(MIDDLE + (height(PARTS - 1) - MIDDLE) * Math.max(0, Math.min(1, t))) - 1, z));
                }
            }
        }
        return out;
    }

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    @Override
    public boolean inside(int x, int z) {
        return x * x + z * z < 62 * 62;
    }

    @Override
    public int low() {
        return LOW;
    }

    /** How ragged the edge is, this way round. */
    private static double torn(double a, int k) {
        return 1.3 * Math.sin(a * 3 + k * 1.7) + 0.9 * Math.sin(a * 7 + k) + 0.5 * Math.sin(a * 13 - k);
    }

    /** Nine lines out from the middle of his floor. */
    private static boolean ray(int x, int z) {
        for (int i = 0; i < 9; i++) {
            double b = Math.PI / 2 + i * Math.PI * 2 / 9;
            if (x * Math.cos(b) + z * Math.sin(b) > 0 && Math.abs(-x * Math.sin(b) + z * Math.cos(b)) < 0.62) {
                return true;
            }
        }
        return false;
    }

    private static final List<Supplier<Block>> FLOORS = List.of(ModBlocks.TATAMI, ModBlocks.TIMBER_PLANKS, ModBlocks.PAPER_FLOOR, ModBlocks.TURF, ModBlocks.TIMBER_PLANKS, ModBlocks.TATAMI, ModBlocks.PALACE_FLOOR, ModBlocks.COURT_SLATE);

    @Override
    public BlockState[] column(int x, int z) {
        BlockState[] out = new BlockState[HIGH - LOW];
        double r = Math.hypot(x, z), a = Math.atan2(z, x);
        // the ninth, in the middle
        double edge = CENTRE + torn(a, 9);
        if (r < edge) {
            int deep = 2 + (int) ((1 - Math.pow(r / edge, 2)) * 11 + 1.4 * Math.sin(x * 0.7) * Math.cos(z * 0.6));
            for (int d = 1; d <= deep; d++) {
                put(out, MIDDLE - d, d > 1 ? of(d > 3 ? ModBlocks.HUSH_STONE : ModBlocks.TIMBER) : of(r < 3 ? ModBlocks.COURT_LIGHT : Math.abs(r - 8) < 0.6 || Math.abs(r - 16) < 0.6 ? ModBlocks.GILDED_TRIM
                        : ray(x, z) && r < 16 ? ModBlocks.GILDED_TRIM : r < 16 ? ModBlocks.COURT_SLATE : ModBlocks.TIMBER_PLANKS));
            }
            double sector = Math.toDegrees(a) + 360;
            if (r > CENTRE - 3 && r < CENTRE - 1.6 && sector % 60 < 34) { // some of the wall is still up
                int tall = 3 + (int) (4 + 3 * Math.sin(a * 5));
                for (int h = 0; h < tall; h++) {
                    put(out, MIDDLE + h, sector % 60 < 4 || sector % 60 > 30 ? of(ModBlocks.TIMBER) : h < 4 ? shelf(-x, -z) : of(ModBlocks.PLASTER));
                }
            }
        }
        for (int k = 0; k < PARTS; k++) {
            part(out, x, z, k);
        }
        // little bridges from one to the next: chain and plate
        for (int k = 0; k < PARTS - 1; k++) {
            Vec3 p = part(k), q = part(k + 1), way = q.subtract(p).multiply(1, 0, 1);
            double len = way.length(), along = ((x + 0.5 - p.x) * way.x + (z + 0.5 - p.z) * way.z) / len, across = Math.abs((x + 0.5 - p.x) * way.z - (z + 0.5 - p.z) * way.x) / len;
            if (along > SIZE - 4 && along < len - SIZE + 4 && across < 1.6) {
                double t = Math.max(0, Math.min(1, (along - SIZE) / (len - 2 * SIZE)));
                int y = (int) Math.round(p.y + (q.y - p.y) * t) - 1;
                if (out[y - LOW] == null && out[y + 1 - LOW] == null) {
                    put(out, y, of(ModBlocks.FETTER_PLATE));
                }
            }
        }
        // and what holds it all up, or down: it goes on a long way in both directions
        for (int i = 0; i < 4; i++) {
            double c = Math.toRadians(67.5 + 90 * i), dx = x - 32 * Math.cos(c), dz = z - 32 * Math.sin(c);
            if (Math.abs(dx) > 5 || Math.abs(dz) > 5) {
                continue;
            }
            double s = -dx * Math.sin(c) + dz * Math.cos(c), t = dx * Math.cos(c) + dz * Math.sin(c);
            for (int y = LOW; y < HIGH; y++) {
                for (int k = -1; k <= 1; k++) {
                    int n = Math.floorDiv(y + i * 5, 9) + k;
                    double up = Math.max(0, Math.abs(y + i * 5 - (n * 9 + 4.5)) - 3.4), side = (n & 1) == 0 ? s : t, off = (n & 1) == 0 ? t : s;
                    if (Math.hypot(Math.hypot(up, side) - 2.7, off) < 1.2 && out[y - LOW] == null) {
                        put(out, y, of(ModBlocks.FETTER_IRON));
                    }
                }
            }
        }
        return out;
    }

    private static void put(BlockState[] out, int y, BlockState s) {
        if (y >= LOW && y < HIGH) {
            out[y - LOW] = s;
        }
    }

    private static BlockState shelf(double tox, double toz) {
        return of(ModBlocks.SCROLL_SHELF).setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(tox, 0, toz));
    }

    private void part(BlockState[] out, int x, int z, int k) {
        Vec3 c = part(k);
        double dx = x + 0.5 - c.x, dz = z + 0.5 - c.z, r = Math.hypot(dx, dz), a = Math.atan2(dz, dx), edge = SIZE + torn(a, k);
        if (r >= edge) {
            return;
        }
        int f = height(k), deep = 2 + (int) ((1 - Math.pow(r / edge, 2)) * 6 + Math.sin(x * 0.8 + k) * Math.cos(z * 0.7));
        double face = angle(k), out_ = dx * Math.cos(face) + dz * Math.sin(face), side = -dx * Math.sin(face) + dz * Math.cos(face); // out_ is away from the middle of everything
        for (int d = 1; d <= deep; d++) {
            put(out, f - d, d > 1 ? of(k == 3 ? ModBlocks.PALE_STONE : d > 3 ? ModBlocks.HUSH_STONE : ModBlocks.TIMBER) : of(FLOORS.get(k)));
        }
        boolean wall = out_ > 7.2 && out_ < 8.3 && Math.abs(side) < 7.4;
        int s = (int) Math.floor(side + 100), high = 5 + (int) (1.6 * Math.sin(side * 0.9 + k));
        if (wall && k != 3) {
            for (int h = 0; h < high; h++) {
                boolean post = Math.floorMod(s, 4) == 0;
                BlockState b = switch (k) {
                    case 0 -> of(h > 0 && h < 4 ? ModBlocks.SHOJI : ModBlocks.TIMBER);
                    case 1, 4 -> h < 4 ? shelf(-Math.cos(face), -Math.sin(face)) : of(ModBlocks.TIMBER);
                    case 2 -> of(ModBlocks.PAPER_WALL);
                    case 5 -> of(h == 2 || h == 3 ? ModBlocks.SHOJI : ModBlocks.PLASTER);
                    case 6 -> of(ModBlocks.PALACE_BRICKS);
                    default -> of(h < 3 ? ModBlocks.WATCH_BRICKS : ModBlocks.GREAT_CRYSTAL);
                };
                put(out, f + h, post ? of(ModBlocks.TIMBER) : b);
            }
        }
        if (k == 3) { // his garden: one tree
            double tx = dx - 3 * Math.cos(face), tz = dz - 3 * Math.sin(face), tr = Math.hypot(tx, tz);
            for (int h = 0; h < 9; h++) {
                if (tr < 0.8 && h < 6) {
                    put(out, f + h, of(ModBlocks.BLOSSOM_LOG));
                } else if (h >= 4 && Math.hypot(tr / 4.6, (h - 6) / 2.6) < 1 + 0.12 * Math.sin(x * 2 + z * 3)) {
                    put(out, f + h, of(ModBlocks.BLOSSOM_LEAVES));
                }
            }
        }
        // a lamp at each side, and a table that's lost its other half
        if (Math.abs(out_ - 5) < 0.6 && Math.abs(Math.abs(side) - 6.4) < 0.6 && k != 7) {
            put(out, f, of(ModBlocks.TIMBER_FENCE));
            put(out, f + 1, of(ModBlocks.PAPER_LANTERN));
        }
        if ((k == 1 || k == 4 || k == 6) && Math.abs(out_ - 1.5) < 1 && side > -4.6 && side < -1.2) {
            put(out, f, of(ModBlocks.TIMBER));
        }
        if (k == 7 && Math.abs(Math.abs(side) - 6) < 0.7 && Math.abs(out_ + 2) < 0.7) {
            put(out, f, of(ModBlocks.GREAT_CRYSTAL));
        }
    }

    @Override
    public List<BlockPos> chests() {
        List<BlockPos> out = new ArrayList<>();
        for (int k : new int[] {1, 4, 6}) {
            double a = angle(k);
            Vec3 p = part(k).add(-Math.sin(a) * 5 + Math.cos(a) * 1.5, 0, Math.cos(a) * 5 + Math.sin(a) * 1.5);
            out.add(BlockPos.containing(p));
        }
        return out;
    }

    @Override
    public BlockState chest(BlockPos p) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.getNearest(-p.getX(), 0, -p.getZ()));
    }
}
