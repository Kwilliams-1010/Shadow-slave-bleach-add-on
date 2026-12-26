package com.ssbleach.forest;

import com.ssbleach.SsBleach;
import com.ssbleach.hueco.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** What stands in the Forest of Menos. */
public final class ForestFeatures {
    /** The forest is laid out in squares this wide, with at most one trunk in each. */
    static final int SQUARE = 15;
    /** Above this is roof. */
    static final int MIDDLE = 60;

    private ForestFeatures() {
    }

    /** Crystals make way for whatever is bigger. */
    private static boolean free(BlockState s) {
        return s.isAir() || s.is(ModBlocks.REISHI_CLUSTER.get());
    }

    /** The first free block above the ground, or -1 inside a trunk. */
    static int floor(BlockGetter w, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 5, z);
        for (int y = 5; y < MIDDLE; y++) {
            if (free(w.getBlockState(p.setY(y)))) {
                return y;
            }
        }
        return -1;
    }

    static int roof(BlockGetter w, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 122; y > MIDDLE; y--) {
            if (w.getBlockState(p.set(x, y, z)).isAir()) {
                return y;
            }
        }
        return -1;
    }

    /** The trunk of a square: {x, z, size}, or null if it has none. The same for everyone who asks. */
    static int[] trunk(long seed, int sx, int sz) {
        RandomSource r = RandomSource.create(seed ^ sx * 341873128712L ^ sz * 132897987541L);
        r.nextInt();
        boolean even = Math.floorMod(sx + sz, 2) == 0;
        float k = r.nextFloat();
        int size = even ? k < 0.5f ? 1 : k < 0.75f ? 0 : -1 : k < 0.62f ? 0 : -1;
        return size < 0 ? null : new int[] {sx * SQUARE + 7 + r.nextInt(5) - 2, sz * SQUARE + 7 + r.nextInt(5) - 2, size};
    }

    /** For each kind of trunk, size and form: where the rim goes, and with which state. */
    private static final Map<String, Map<Long, BlockState>> RIMS = new HashMap<>();

    public static synchronized Map<Long, BlockState> rim(net.minecraft.world.level.block.Block kind, int size, int form) {
        return RIMS.computeIfAbsent(kind.getDescriptionId() + size + "/" + form, key -> {
            Map<Long, BlockState> out = new HashMap<>();
            for (int i = 0; i < TrunkShape.PARTS.length; i++) {
                int[] p = TrunkShape.PARTS[i];
                if (p[0] == size && p[1] == form) {
                    for (int t = 0; t < 4; t++) {
                        int[] at = MenosTrunk.turned(p[2], p[3], t);
                        out.put(BlockPos.asLong(at[0], 0, at[1]), kind.defaultBlockState().setValue(MenosTrunk.PART, i).setValue(MenosTrunk.TURN, t));
                    }
                }
            }
            return out;
        });
    }

    public static final class Trunks extends Feature<NoneFeatureConfiguration> {
        public Trunks() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            int cx = c.origin().getX() >> 4, cz = c.origin().getZ() >> 4;
            for (int sx = Math.floorDiv(cx * 16, SQUARE); sx <= Math.floorDiv(cx * 16 + 15, SQUARE); sx++) {
                for (int sz = Math.floorDiv(cz * 16, SQUARE); sz <= Math.floorDiv(cz * 16 + 15, SQUARE); sz++) {
                    int[] t = trunk(w.getSeed(), sx, sz);
                    if (t != null && t[0] >> 4 == cx && t[1] >> 4 == cz) {
                        raise(w, t[0], t[1], t[2]);
                    }
                }
            }
            return true;
        }

        private static void raise(WorldGenLevel w, int x, int z, int size) {
            // The foot starts at the lowest ground under it, so a slope buries it on one side and never leaves a gap.
            int ground = floor(w, x, z);
            double foot = TrunkShape.RADIUS[size][1];
            for (int i = 0; i < 16; i++) {
                int y = floor(w, x + (int) Math.round(Math.cos(i * Math.PI / 8) * foot), z + (int) Math.round(Math.sin(i * Math.PI / 8) * foot));
                ground = y < 0 ? ground : Math.min(ground, y);
            }
            int top = Math.min(123, roof(w, x, z) + 8);
            if (ground < 0 || top < ground) {
                return;
            }
            BlockState wood = ModBlocks.MENOS_WOOD.get().defaultBlockState();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = Math.max(4, ground - 6); y <= top; y++) {
                int form = y < ground ? 1 : Math.min(y - ground + 1, TrunkShape.RISE + 1) % (TrunkShape.RISE + 1);
                Map<Long, BlockState> rim = rim(ModBlocks.MENOS_TRUNK.get(), size, form);
                double r = MenosTrunk.radius(size, form);
                int n = (int) Math.ceil(r) + 1;
                for (int dx = -n; dx <= n; dx++) {
                    for (int dz = -n; dz <= n; dz++) {
                        BlockState s = rim.get(BlockPos.asLong(dx, 0, dz));
                        p.set(x + dx, y, z + dz);
                        if (s != null) {
                            // Underground the soil goes right up to the bark.
                            if (free(w.getBlockState(p))) {
                                w.setBlock(p, s.setValue(MenosTrunk.STEP, y & 3), Block.UPDATE_CLIENTS);
                            }
                        } else if (dx * dx + dz * dz < r * r) {
                            w.setBlock(p, wood, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }

    public static final class Clusters extends Feature<NoneFeatureConfiguration> {
        public Clusters() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            RandomSource r = c.random();
            boolean up = r.nextInt(4) != 0;
            for (int i = up ? 1 + r.nextInt(4) : 1 + r.nextInt(2); i > 0; i--) {
                int x = c.origin().getX() + r.nextInt(5) - 2, z = c.origin().getZ() + r.nextInt(5) - 2, y = up ? floor(w, x, z) : roof(w, x, z);
                if (y > 0) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = ModBlocks.REISHI_CLUSTER.get().defaultBlockState().setValue(ReishiCluster.FACING, up ? Direction.UP : Direction.DOWN);
                    if (w.getBlockState(p).isAir() && s.canSurvive(w, p)) {
                        w.setBlock(p, s, Block.UPDATE_CLIENTS);
                    }
                }
            }
            return true;
        }
    }

    /** Where somebody stopped for the night, once: a lean-to, mats, a ring of stones and what they left behind. */
    public static final class Camp extends Feature<NoneFeatureConfiguration> {
        public Camp() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            RandomSource r = c.random();
            BlockPos at = c.origin();
            int low = 99, high = 0;
            for (int x = -4; x <= 4; x += 2) {
                for (int z = -4; z <= 4; z += 2) {
                    int y = floor(w, at.getX() + x, at.getZ() + z);
                    if (y < 0) {
                        return false;
                    }
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
            }
            // Trees next door may not have grown yet, but where they'll stand is already settled.
            int hx = Math.floorDiv(at.getX(), SQUARE), hz = Math.floorDiv(at.getZ(), SQUARE);
            for (int sx = hx - 1; sx <= hx + 1; sx++) {
                for (int sz = hz - 1; sz <= hz + 1; sz++) {
                    int[] t = trunk(w.getSeed(), sx, sz);
                    if (t != null && Math.hypot(t[0] - at.getX(), t[1] - at.getZ()) < TrunkShape.RADIUS[t[2]][1] + 4.7) {
                        return false;
                    }
                }
            }
            for (BlockPos p : BlockPos.betweenClosed(at.getX() - 10, low - 2, at.getZ() - 10, at.getX() + 10, high + 3, at.getZ() + 10)) {
                if (w.getBlockState(p).is(ModBlocks.TIMBER_PLANKS.get())) {
                    return false; // somebody got here first
                }
            }
            if (high - low > 2) {
                return false;
            }
            BlockPos mid = new BlockPos(at.getX(), low, at.getZ());
            BlockState soil = ModBlocks.ASHEN_SOIL.get().defaultBlockState(), post = ModBlocks.TIMBER_FENCE.get().defaultBlockState(), board = ModBlocks.TIMBER_PLANKS.get().defaultBlockState();
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x * x + z * z < 20) {
                        w.setBlock(mid.offset(x, -1, z), soil, Block.UPDATE_CLIENTS);
                        for (int y = 0; y < 4; y++) {
                            w.setBlock(mid.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
            Direction back = Direction.Plane.HORIZONTAL.getRandomDirection(r), side = back.getClockWise();
            for (int i = -1; i <= 1; i++) { // the roof slopes down to the back
                BlockPos row = mid.relative(side, i);
                w.setBlock(row.relative(back, 3), board, Block.UPDATE_CLIENTS);
                w.setBlock(row.relative(back, 3).above(), ModBlocks.PALE_STONE_SLAB.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                w.setBlock(row.relative(back, 2).above(2), board, Block.UPDATE_CLIENTS);
                w.setBlock(row.relative(back, 1).above(2), i == 0 || r.nextInt(3) != 0 ? board : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                w.setBlock(row.relative(back, 2).below(), ModBlocks.TATAMI.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                if (i != 0) {
                    w.setBlock(row.relative(back, 1), post, Block.UPDATE_CLIENTS);
                    w.setBlock(row.relative(back, 1).above(), post, Block.UPDATE_CLIENTS);
                }
            }
            BlockPos chest = mid.relative(back, 2).relative(side, r.nextBoolean() ? 1 : -1);
            w.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, back.getOpposite()), Block.UPDATE_CLIENTS);
            RandomizableContainerBlockEntity.setLootTable(w, r, chest, SsBleach.id("chests/lost_camp"));
            BlockPos fire = mid.relative(back.getOpposite(), 1);
            w.setBlock(fire, ModBlocks.REISHI_CLUSTER.get().defaultBlockState(), Block.UPDATE_CLIENTS); // no fire down here: they see it
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (r.nextInt(4) != 0) {
                    w.setBlock(fire.relative(d), ModBlocks.PALE_STONE_SLAB.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            return true;
        }
    }
}
