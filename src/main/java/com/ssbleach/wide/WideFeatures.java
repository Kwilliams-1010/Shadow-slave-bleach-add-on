package com.ssbleach.wide;

import com.ssbleach.SsBleach;
import com.ssbleach.forest.ForestFeatures;
import com.ssbleach.forest.MenosTrunk;
import com.ssbleach.hueco.ModBlocks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** What stands in the two lands past the White Desert. */
public final class WideFeatures {
    public static final ResourceKey<Biome> DESERT = biome("white_desert"), VALLEY = biome("crystal_valley"), WOOD = biome("menos_wood");
    private static final int SQUARE = 17;

    private WideFeatures() {
    }

    private static ResourceKey<Biome> biome(String n) {
        return ResourceKey.create(Registries.BIOME, SsBleach.id(n));
    }

    /** The first free block above the ground. */
    private static int top(WorldGenLevel w, int x, int z) {
        return w.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    private static boolean ground(BlockState s) {
        return s.is(ModBlocks.PALE_SAND.get()) || s.is(ModBlocks.CRYSTAL_SAND.get()) || s.is(ModBlocks.ASHEN_SOIL.get()) || s.is(ModBlocks.PALE_STONE.get());
    }

    /** The same trunks as below, but out under the moon, and every one of them broken off. */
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
                    RandomSource r = RandomSource.create(w.getSeed() ^ sx * 98317L * 341873128712L ^ sz * 132897987541L);
                    r.nextInt();
                    int x = sx * SQUARE + 4 + r.nextInt(9), z = sz * SQUARE + 4 + r.nextInt(9), size = r.nextInt(5) < 2 ? 1 : 0;
                    if (r.nextFloat() < 0.24f || x >> 4 != cx || z >> 4 != cz || !w.getBiome(new BlockPos(x, top(w, x, z), z)).is(WOOD)) {
                        continue;
                    }
                    raise(w, x, z, size, size == 1 ? 24 + r.nextInt(24) : 14 + r.nextInt(18), r.nextDouble() * 6);
                }
            }
            return true;
        }

        private static void raise(WorldGenLevel w, int x, int z, int size, int tall, double turn) {
            double foot = size == 1 ? 6.5 : 3.5;
            int ground = 999;
            for (int i = 0; i < 16; i++) {
                ground = Math.min(ground, top(w, x + (int) Math.round(Math.cos(i * Math.PI / 8) * foot), z + (int) Math.round(Math.sin(i * Math.PI / 8) * foot)));
            }
            BlockState wood = ModBlocks.MENOS_WOOD.get().defaultBlockState();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = Math.max(4, ground - 6); y <= Math.min(188, ground + tall); y++) {
                int form = y < ground ? 1 : Math.min(y - ground + 1, 5) % 5;
                Map<Long, BlockState> rim = ForestFeatures.rim(ModBlocks.MENOS_TRUNK.get(), size, form);
                double r = MenosTrunk.radius(size, form);
                int n = (int) Math.ceil(r) + 1;
                for (int dx = -n; dx <= n; dx++) {
                    for (int dz = -n; dz <= n; dz++) {
                        double a = Math.atan2(dz, dx) + turn;
                        if (y - ground > tall - 4.5 + 3 * Math.sin(a) + 1.6 * Math.sin(a * 3 + turn)) { // splintered along the break
                            continue;
                        }
                        BlockState s = rim.get(BlockPos.asLong(dx, 0, dz));
                        p.set(x + dx, y, z + dz);
                        if (s != null) {
                            if (w.getBlockState(p).canBeReplaced() || !ground(w.getBlockState(p))) {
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

    public static final class Crystals extends Feature<NoneFeatureConfiguration> {
        public Crystals() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            RandomSource r = c.random();
            BlockPos at = c.origin();
            if (!ground(w.getBlockState(at.below())) || !w.getBlockState(at).canBeReplaced()) {
                return false;
            }
            int kind = r.nextInt(GreatCrystal.KINDS), turn = r.nextInt(4);
            BlockPos foot = at.below();
            for (int[] f : GreatCrystal.FILLS[kind]) {
                BlockPos p = GreatCrystal.fill(foot, f, turn);
                if (p.getY() > foot.getY() + 1 && !w.getBlockState(p).canBeReplaced()) {
                    return false; // no room for it
                }
            }
            w.setBlock(foot, ModBlocks.GREAT_CRYSTAL.get().defaultBlockState().setValue(GreatCrystal.KIND, kind).setValue(GreatCrystal.TURN, turn), Block.UPDATE_CLIENTS);
            for (int[] f : GreatCrystal.FILLS[kind]) {
                BlockPos p = GreatCrystal.fill(foot, f, turn);
                if (w.getBlockState(p).canBeReplaced()) {
                    w.setBlock(p, ModBlocks.CRYSTAL_CORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            return true;
        }
    }

    /** Little ones, on top of whatever's there. */
    public static final class Clusters extends Feature<NoneFeatureConfiguration> {
        public Clusters() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            for (int i = 1 + c.random().nextInt(4); i > 0; i--) {
                int x = c.origin().getX() + c.random().nextInt(5) - 2, z = c.origin().getZ() + c.random().nextInt(5) - 2;
                BlockPos p = new BlockPos(x, top(w, x, z), z);
                if (w.getBlockState(p).isAir() && ground(w.getBlockState(p.below()))) {
                    w.setBlock(p, ModBlocks.REISHI_CLUSTER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            return true;
        }
    }

    /** A place where the sand has run out through the bottom: a funnel, and the dark. */
    public static final class Sinkhole extends Feature<NoneFeatureConfiguration> {
        private static final int WIDE = 7, DEEP = 7;

        public Sinkhole() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel w = c.level();
            BlockPos at = c.origin();
            int low = 999, high = 0;
            for (int i = 0; i < 12; i++) {
                int y = top(w, at.getX() + (int) (Math.cos(i * Math.PI / 6) * WIDE), at.getZ() + (int) (Math.sin(i * Math.PI / 6) * WIDE));
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (high - low > 5 || !ground(w.getBlockState(at.below()))) {
                return false;
            }
            BlockState soil = ModBlocks.ASHEN_SOIL.get().defaultBlockState(), way = ModBlocks.HOLLOW_WAY.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
            for (int x = -WIDE; x <= WIDE; x++) {
                for (int z = -WIDE; z <= WIDE; z++) {
                    double d = Math.hypot(x, z) + 0.5 * Math.sin(Math.atan2(z, x) * 5);
                    if (d > WIDE) {
                        continue;
                    }
                    int floor = low - (int) Math.round(DEEP * Math.pow(1 - Math.max(0, d - 1.8) / (WIDE - 1.8), 0.8)); // a slope you can climb out of
                    for (int y = floor; y < high + 3; y++) {
                        w.setBlock(at.offset(x, y - at.getY(), z), air, Block.UPDATE_CLIENTS);
                    }
                    for (int y = floor - 3; y < floor; y++) {
                        w.setBlock(at.offset(x, y - at.getY(), z), d < 2.2 && y >= floor - 2 ? way : soil, Block.UPDATE_CLIENTS);
                    }
                }
            }
            return true;
        }
    }
}
