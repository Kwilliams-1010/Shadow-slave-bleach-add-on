package com.ssbleach.hueco;

import com.ssbleach.SsBleach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** What stands on the White Desert. Each stays within eight blocks of its middle, so it never reaches an unmade chunk. */
public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, SsBleach.ID);
    public static final RegistryObject<Feature<?>> TREE = FEATURES.register("dead_quartz_tree", Tree::new);
    public static final RegistryObject<Feature<?>> SPIRE = FEATURES.register("pale_spire", Spire::new);
    public static final RegistryObject<Feature<?>> RUIN = FEATURES.register("white_ruin", Ruin::new);

    public static final RegistryObject<Feature<?>> TOWN = FEATURES.register("seireitei", com.ssbleach.seireitei.TownFeature::new);
    public static final RegistryObject<Feature<?>> BLOSSOM = FEATURES.register("blossom_tree", com.ssbleach.seireitei.BlossomTree::new);

    public static final RegistryObject<Feature<?>> TRUNKS = FEATURES.register("menos_trunks", com.ssbleach.forest.ForestFeatures.Trunks::new);
    public static final RegistryObject<Feature<?>> CLUSTERS = FEATURES.register("reishi_clusters", com.ssbleach.forest.ForestFeatures.Clusters::new);
    public static final RegistryObject<Feature<?>> CAMP = FEATURES.register("lost_camp", com.ssbleach.forest.ForestFeatures.Camp::new);

    public static final RegistryObject<Feature<?>> WIDE_TRUNKS = FEATURES.register("broken_trunks", com.ssbleach.wide.WideFeatures.Trunks::new);
    public static final RegistryObject<Feature<?>> GREAT_CRYSTALS = FEATURES.register("great_crystals", com.ssbleach.wide.WideFeatures.Crystals::new);
    public static final RegistryObject<Feature<?>> WIDE_CLUSTERS = FEATURES.register("open_clusters", com.ssbleach.wide.WideFeatures.Clusters::new);
    public static final RegistryObject<Feature<?>> SINKHOLE = FEATURES.register("sinkhole", com.ssbleach.wide.WideFeatures.Sinkhole::new);

    public static final RegistryObject<Feature<?>> COURT = FEATURES.register("court_of_zero", com.ssbleach.court.CourtFeature::new);

    public static final RegistryObject<Feature<?>> SEAM = FEATURES.register("the_seam", com.ssbleach.seam.SeamFeature::new);
    public static final RegistryObject<Feature<?>> WATCH = FEATURES.register("long_watch", com.ssbleach.watch.WatchFeature::new);

    public static final RegistryObject<Feature<?>> PALACE = FEATURES.register("falling_palace", com.ssbleach.palace.SkyFeature::new);
    public static final RegistryObject<Feature<?>> PLUMMET = FEATURES.register("the_plummet", com.ssbleach.plummet.ShaftFeature::new);
    public static final RegistryObject<Feature<?>> HALL = FEATURES.register("crowded_hall", com.ssbleach.nine.NineFeature::hall), ROOM = FEATURES.register("broken_room", com.ssbleach.nine.NineFeature::room);

    private ModFeatures() {
    }

    private abstract static class Plain extends Feature<NoneFeatureConfiguration> {
        Plain() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public final boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            return build(c.level(), c.origin(), c.random());
        }

        abstract boolean build(WorldGenLevel w, BlockPos at, RandomSource r);

        static boolean onSand(WorldGenLevel w, BlockPos at) {
            return w.getBlockState(at.below()).is(ModBlocks.PALE_SAND.get());
        }

        static void put(WorldGenLevel w, BlockPos p, BlockState s) {
            if (w.getBlockState(p).canBeReplaced() || w.getBlockState(p).is(ModBlocks.PALE_SAND.get())) {
                w.setBlock(p, s, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A leaning trunk that forks and forks again, bare to the tips. */
    private static final class Tree extends Plain {
        @Override
        boolean build(WorldGenLevel w, BlockPos at, RandomSource r) {
            if (!onSand(w, at)) {
                return false;
            }
            boolean big = r.nextInt(3) == 0;
            double a = r.nextDouble() * Math.PI * 2, lean = 0.1 + r.nextDouble() * 0.3;
            limb(w, at, Vec3.atCenterOf(at.below()), new Vec3(Math.cos(a) * lean, 1, Math.sin(a) * lean), big ? 5 + r.nextInt(3) : 3 + r.nextInt(2), big ? 0 : 1, r);
            return true;
        }

        private void limb(WorldGenLevel w, BlockPos root, Vec3 p, Vec3 way, double length, int size, RandomSource r) {
            DeadQuartz quartz = (DeadQuartz) ModBlocks.DEAD_QUARTZ.get();
            Vec3 d = way.normalize();
            BlockPos last = BlockPos.containing(p);
            for (int i = 0; i < length * 2; i++) {
                p = p.add(d.scale(0.5));
                d = d.add((r.nextDouble() - 0.5) * 0.22, size == 0 ? 0.03 : -0.015, (r.nextDouble() - 0.5) * 0.22).normalize();
                BlockPos at = BlockPos.containing(p);
                if (at.equals(last)) {
                    continue;
                }
                BlockState there = w.getBlockState(at);
                if (Math.abs(at.getX() - root.getX()) > 8 || Math.abs(at.getZ() - root.getZ()) > 8 || !there.canBeReplaced() && !there.is(quartz)) {
                    return;
                }
                if (!there.is(quartz)) {
                    w.setBlock(at, quartz.grown(last.getX() - at.getX(), last.getY() - at.getY(), last.getZ() - at.getZ(), size), Block.UPDATE_CLIENTS);
                }
                last = at;
            }
            if (size < 3) {
                int n = size == 2 ? 2 : 2 + r.nextInt(2);
                double turn = r.nextDouble() * Math.PI * 2;
                for (int i = 0; i < n; i++) {
                    double a = turn + i * Math.PI * 2 / n + (r.nextDouble() - 0.5) * 0.7, out = 0.75 + r.nextDouble() * 0.35;
                    limb(w, root, p, new Vec3(Math.cos(a) * out + d.x * 0.7, 0.3 + r.nextDouble() * 0.6, Math.sin(a) * out + d.z * 0.7), Math.max(1.8, length * (0.62 + r.nextDouble() * 0.2)), size + 1, r);
                }
            }
        }
    }

    /** A tooth of white rock worn by the wind. */
    private static final class Spire extends Plain {
        @Override
        boolean build(WorldGenLevel w, BlockPos at, RandomSource r) {
            if (!onSand(w, at)) {
                return false;
            }
            int height = 5 + r.nextInt(12);
            double base = 1.6 + height * 0.16, a = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * 0.28;
            for (int y = -4; y <= height; y++) {
                double t = Math.max(0, y) / (double) height, rad = base * Math.pow(1 - t, 0.75) * (0.86 + 0.14 * Math.sin(y * 1.1)), cx = Math.cos(a) * lean * Math.max(0, y), cz = Math.sin(a) * lean * Math.max(0, y);
                int n = (int) Math.ceil(rad);
                for (int x = -n; x <= n; x++) {
                    for (int z = -n; z <= n; z++) {
                        if (x * x + z * z <= rad * rad + 0.3) {
                            BlockPos p = at.offset((int) Math.round(cx) + x, y, (int) Math.round(cz) + z);
                            if (Math.abs(p.getX() - at.getX()) <= 8 && Math.abs(p.getZ() - at.getZ()) <= 8) {
                                put(w, p, (r.nextInt(26) == 0 ? ModBlocks.REISHI_ORE : ModBlocks.PALE_STONE).get().defaultBlockState());
                            }
                        }
                    }
                }
            }
            return true;
        }
    }

    /** What is left of a small round court: broken pillars, a cracked floor and something in the middle. */
    private static final class Ruin extends Plain {
        @Override
        boolean build(WorldGenLevel w, BlockPos at, RandomSource r) {
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int i = 0; i < 8; i++) {
                int y = w.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX() + (int) Math.round(Math.cos(i * Math.PI / 4) * 6), at.getZ() + (int) Math.round(Math.sin(i * Math.PI / 4) * 6));
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (high - low > 4) {
                return false;
            }
            BlockPos mid = new BlockPos(at.getX(), (low + high) / 2, at.getZ());
            BlockState stone = ModBlocks.PALE_STONE.get().defaultBlockState(), carved = ModBlocks.CARVED_PALE_STONE.get().defaultBlockState();
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d > 6.4) {
                        continue;
                    }
                    for (int y = 0; y < 7; y++) {
                        w.setBlock(mid.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    boolean ring = d > 5.4 || d < 1.6;
                    for (int y = -1; y >= -5; y--) {
                        w.setBlock(mid.offset(x, y, z), y == -1 && !ring && r.nextInt(5) == 0 ? ModBlocks.PALE_SAND.get().defaultBlockState() : y == -1 && ring ? carved : stone, Block.UPDATE_CLIENTS);
                    }
                }
            }
            int[][] at8 = {{5, 0}, {4, 4}, {0, 5}, {-4, 4}, {-5, 0}, {-4, -4}, {0, -5}, {4, -4}};
            int[] tall = new int[8];
            for (int i = 0; i < 8; i++) {
                tall[i] = r.nextInt(3) == 0 ? 1 + r.nextInt(3) : 5;
                for (int y = 0; y < tall[i]; y++) {
                    w.setBlock(mid.offset(at8[i][0], y, at8[i][1]), y == 0 ? carved : ModBlocks.PALE_STONE_PILLAR.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (tall[i] < 5) {
                    BlockPos fallen = mid.offset(at8[i][0] * 3 / 5, 0, at8[i][1] * 3 / 5);
                    if (!fallen.equals(mid)) {
                        w.setBlock(fallen, ModBlocks.PALE_STONE_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, r.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z), Block.UPDATE_CLIENTS);
                    }
                }
            }
            for (int i = 0; i < 8; i++) { // lintels where two neighbours still stand
                int[] a = at8[i], b = at8[(i + 1) % 8];
                if (tall[i] == 5 && tall[(i + 1) % 8] == 5) {
                    for (int k = 0; k <= 5; k++) {
                        w.setBlock(mid.offset(Math.round(a[0] + (b[0] - a[0]) * k / 5f), 5, Math.round(a[1] + (b[1] - a[1]) * k / 5f)), carved, Block.UPDATE_CLIENTS);
                    }
                }
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                w.setBlock(mid.relative(d), ModBlocks.PALE_STONE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()), Block.UPDATE_CLIENTS);
            }
            w.setBlock(mid, carved, Block.UPDATE_CLIENTS);
            w.setBlock(mid.above(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)), Block.UPDATE_CLIENTS);
            RandomizableContainerBlockEntity.setLootTable(w, r, mid.above(), SsBleach.id("chests/white_ruin"));
            return true;
        }
    }
}
