package com.ssbleach.seam;

import com.ssbleach.hueco.ModBlocks;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** The drawing of the Seam. It runs north, and there are several of it side by side, all alike, so that everybody's time counts the same. */
public final class SeamShape {
    public static final int LANES = 16, APART = 256, LENGTH = 240, BACK = 12;
    /** Half the width of what you run on, how far the middle of the tunnel is above it, and the tunnel's size. */
    static final int HALF = 3;
    static final double LIFT = 3.6, WIDE = 7.2;

    private SeamShape() {
    }

    static int lane(int k) {
        return k * APART + APART / 2;
    }

    /** How far the path has wandered sideways here. */
    public static double bend(double z) {
        double in = Mth.clamp(-z / 24, 0, 1);
        return in * (8.5 * Math.sin(z / 21.0) + 4.5 * Math.sin(z / 10.0));
    }

    /** The height you run at. */
    public static int floor(int z) {
        return 64 + (int) Math.round(3 * Math.sin(Math.min(0, z) / 27.0));
    }

    /** What's in the way every twelve steps: 0 nothing, 1 a gap, 2 a row of spools, 3 threads with a way through, 4 a narrow stretch, 5 two gaps. */
    static int trouble(int stretch) {
        int[] order = {0, 1, 2, 3, 1, 4, 2, 5, 3, 0, 4, 1, 3, 2, 5, 4, 3, 1, 0};
        return stretch < 0 || stretch >= order.length ? 0 : order[stretch];
    }

    static boolean within(int x, int z) {
        int off = Math.floorMod(x, APART) - APART / 2;
        return x >= 0 && x < LANES * APART && z <= BACK + 2 && z >= -LENGTH - 10 && Math.abs(off) <= 24;
    }

    /** What's here, or null for nothing. */
    static BlockState at(int x, int y, int z) {
        double off = Math.floorMod(x, APART) - APART / 2 - bend(z);
        int f = floor(z);
        double up = y + 0.5 - f - LIFT, d = Math.hypot(off, up);
        if (z > BACK || z < -LENGTH - 7) {
            return d < WIDE + 1.6 ? ModBlocks.SEAM_CLOTH.get().defaultBlockState() : null;
        }
        if (d >= WIDE) {
            if (d > WIDE + 1.9) {
                return null;
            }
            double a = Math.toDegrees(Math.atan2(up, off)) + z * 0.9; // the stitching winds slowly round
            return (Math.abs(a - Math.round(a / 60) * 60) < 4.4 && up > -5 ? ModBlocks.SEAM_STITCH : ModBlocks.SEAM_CLOTH).get().defaultBlockState();
        }
        int side = (int) Math.round(off), stretch = Math.floorDiv(-z - 12, 12), in = Math.floorMod(-z - 12, 12), what = -z < 12 ? 0 : trouble(stretch);
        boolean flip = (stretch & 1) == 0;
        if (y == f - 1 && Math.abs(side) <= HALF) {
            boolean gap = what == 1 && in >= 4 && in <= 6 || what == 5 && (in >= 2 && in <= 3 || in >= 8 && in <= 9);
            boolean thin = what == 4 && in >= 2 && in <= 9 && Math.abs(side - (flip ? 1 : -1)) > (in > 3 && in < 8 ? 0 : 1);
            if (!gap && !thin) {
                return ModBlocks.SEAM_PATH.get().defaultBlockState();
            }
        }
        if (y == f - 2 && Math.abs(side) == HALF + 1 && Math.floorMod(z, 5) == 0) {
            return ModBlocks.SEAM_PATH.get().defaultBlockState(); // a step back up, for whoever falls off
        }
        if (y == f && Math.abs(side) <= HALF) {
            if (what == 2 && (in == 3 || in == 8 && Math.abs(side) > 0)) {
                return ModBlocks.THREAD_SPOOL.get().defaultBlockState();
            }
        }
        if (what == 3 && y >= f && y < f + 4 && Math.abs(side) <= HALF + 2 && (in == 3 || in == 8)) {
            boolean left = flip == (in == 3);
            boolean open = left ? side <= -1 && side >= -3 : side >= 1 && side <= 3;
            return open ? null : ModBlocks.LOOSE_THREAD.get().defaultBlockState();
        }
        if (y < f - 1 && d > WIDE - 1.6) {
            return ModBlocks.LOOSE_THREAD.get().defaultBlockState();
        }
        return null;
    }
}
