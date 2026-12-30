package com.ssbleach.nine;

import com.ssbleach.hueco.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The drawing of the Crowded Hall: a long way in, ribbed like something's chest, and a round room at the end of it with nine seats and nobody in them. */
final class HallShape implements NineFeature.Drawing {
    static final HallShape IT = new HallShape();
    static final int FLOOR = 60, LOW = 54, HIGH = 94, FAR = 98, START = 74;
    /** How wide the way in is, from the middle, and how big the round room is. */
    static final double WIDE = 13, ROUND = 27;
    static final Vec3 ARRIVAL = new Vec3(0.5, FLOOR, 90.5), THRONE = new Vec3(0.5, FLOOR, -16.5), MIDDLE = new Vec3(0.5, FLOOR, -4.5);
    /** Where they come out of the walls, and the small room off to one side with the names in it. */
    static final int[] DOORS = {82, 64, 46};
    static final BlockPos NAMES = new BlockPos(-24, FLOOR, 30);

    private HallShape() {
    }

    static List<Vec3> mouths() {
        List<Vec3> out = new ArrayList<>();
        for (int z : DOORS) {
            out.add(new Vec3(-20.5, FLOOR, z + 0.5));
            out.add(new Vec3(21.5, FLOOR, z + 0.5));
        }
        return out;
    }

    private static double angle(int seat) {
        return -Math.PI / 2 + (seat - 4) * Math.toRadians(31);
    }

    /** What lights up behind a seat when somebody has sat down in it. */
    static BlockPos seat(int n) {
        double a = angle(n);
        return new BlockPos((int) Math.round(Math.cos(a) * 23.6), FLOOR + 3, (int) Math.round(Math.sin(a) * 23.6));
    }

    private static BlockState of(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    @Override
    public boolean inside(int x, int z) {
        return x > -34 && x < 34 && z > -34 && z < FAR + 6;
    }

    @Override
    public int low() {
        return LOW;
    }

    private static double rough(double a, double b, int k) {
        return 0.7 * Math.sin(a * 0.31 + k) * Math.cos(b * 0.27 + 2 * k) + 0.45 * Math.sin(a * 0.83 - b * 0.61 + k);
    }

    @Override
    public BlockState[] column(int x, int z) {
        BlockState[] out = new BlockState[HIGH - LOW];
        double r = Math.hypot(x, z), ax = Math.abs(x);
        for (int y = LOW; y < HIGH; y++) {
            out[y - LOW] = at(x, y, z, r, ax);
        }
        return out;
    }

    private BlockState at(int x, int y, int z, double r, double ax) {
        int h = y - FLOOR;
        double bump = rough(x + y, z - y, 1);
        // the way in: tall in the middle
        double side = ax / (WIDE + 1 + 0.5 * bump), top = side < 1 ? 25 * Math.sqrt(1 - side * side) : 0;
        boolean way = z > 8 && z < FAR && h >= 0 && h < top + 0.8 * bump;
        double dome = r < ROUND ? 29 * Math.sqrt(1 - Math.pow(r / (ROUND + 0.4), 2.6)) : 0;
        boolean room = r < ROUND + 0.6 * bump && h >= 0 && h < dome + 0.8 * bump;
        boolean mouth = false, names = false;
        for (int d : DOORS) {
            double off = Math.abs(z - d);
            mouth |= ax >= WIDE - 1 && ax < 24 && h >= 0 && off < 3.4 && h < 6.5 - off * off * 0.35;
        }
        double nx = x - NAMES.getX(), nz = z - NAMES.getZ(), nr = Math.hypot(nx, nz);
        names = nr < 6 && h >= 0 && h < 6.5 * Math.sqrt(1 - nr * nr / 38) || x < 0 && x > NAMES.getX() && Math.abs(nz) < 1.6 && h >= 0 && h < 3.6;
        boolean open = way || room || mouth || names;
        // bones over the way, and standing in the round room's wall
        if (way && !room && h >= 0) {
            double near = Math.abs(((z + 1000) % 9) - 4.5);
            double arch = Math.hypot(ax / WIDE, h / 23.5);
            if (near < 1.1 - h * 0.02 && z > 14 && arch > 0.86 && arch < 1.02 && DOORS[0] + 6 > z) {
                return of(near < 0.6 && (h == 3 || h == 12) && arch < 0.93 ? ModBlocks.GREAT_CRYSTAL : ModBlocks.OLD_BONE);
            }
            if (ax < 1.2 && h > 22.4 && h < 25) {
                return of(ModBlocks.OLD_BONE); // what they hang from
            }
        }
        for (int n = 0; n < 9; n++) {
            double a = angle(n), along = x * Math.cos(a) + z * Math.sin(a), across = Math.abs(-x * Math.sin(a) + z * Math.cos(a));
            boolean king = n == 4;
            double w = king ? 2.6 : 1.4, back = king ? 12 : 7;
            if (r > 16 && along > 19 && across < w + 0.6) {
                BlockPos s = seat(n);
                if (x == s.getX() && y == s.getY() && z == s.getZ()) {
                    return of(ModBlocks.HUSH_STONE);
                }
                if (along >= 22.6 && along < 24.6 && h >= 0 && h < back - across * 1.5) {
                    return of(ModBlocks.OLD_BONE);
                }
                if (along >= 20.4 && along < 22.6 && across < w && h == 0) {
                    return of(ModBlocks.CARVED_PALE_STONE);
                }
                if (along >= 20.4 && along < 22.8 && across >= w - 0.6 && across < w + 0.5 && h >= 0 && h < 2) {
                    return of(ModBlocks.OLD_BONE);
                }
            }
        }
        if (room && h > 4 && r > ROUND - 3.6) { // ribs up the wall, and over
            double a = Math.atan2(z, x), near = Math.abs(((Math.toDegrees(a) + 90 + 720 + 15.5) % 31) - 15.5) * Math.PI / 180 * r;
            if (near > 6 && dome - h < 2.4) {
                return of(ModBlocks.OLD_BONE);
            }
        }
        if (open) {
            if (names && nr >= 4.8 && h < 4 && nr < 6 && Math.floorMod((int) nx * 3 + (int) nz * 5, 7) == 0 && h == 2) {
                return of(ModBlocks.GREAT_CRYSTAL);
            }
            return Blocks.AIR.defaultBlockState();
        }
        boolean lined = z > -32 && z < FAR + 2 && (ax < WIDE + 4 && z > 0 || r < ROUND + 3 || ax < 26 && z > 20 || nr < 9);
        if (h == -1 && lined) { // worn down the middle by everybody who came this way and not back
            double worn = ax + 0.8 * Math.sin(z * 0.23);
            if (z > 6 && worn < 3.2) {
                return of(worn < 1.6 ? ModBlocks.PALE_SAND : ModBlocks.CARVED_PALE_STONE);
            }
            if (r < ROUND && (Math.abs(r - 9) < 0.7 || Math.abs(r - 18) < 0.6)) {
                return of(ModBlocks.CARVED_PALE_STONE);
            }
            return of(rough(x * 2, z * 2, 5) > 0.75 ? ModBlocks.BONE_ROCK : ModBlocks.PALE_STONE);
        }
        if (h >= 0 && lined) {
            double grain = Math.sin(y * 0.55 + 0.8 * Math.sin(x * 0.2 + z * 0.17));
            return of(grain > 0.82 ? ModBlocks.BONE_ROCK : grain < -0.93 ? ModBlocks.REISHI_ORE : ModBlocks.PALE_STONE);
        }
        return null;
    }

    @Override
    public List<BlockPos> chests() {
        return List.of(NAMES.offset(-4, 0, 0), new BlockPos(-20, FLOOR, 82), new BlockPos(20, FLOOR, 46));
    }

    @Override
    public BlockState chest(BlockPos p) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, p.getX() < 0 ? Direction.EAST : Direction.WEST);
    }
}
