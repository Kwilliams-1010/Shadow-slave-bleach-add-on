package com.ssbleach.hueco;

import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.seireitei.Lantern;
import com.ssbleach.seireitei.RoofRidge;
import com.ssbleach.seireitei.RoofTiles;
import com.ssbleach.seireitei.ScrollShelf;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** What the realms are made of. */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SsBleach.ID);

    public static final RegistryObject<Block> PALE_SAND = add("pale_sand", () -> new Block(Properties.of().mapColor(MapColor.QUARTZ).strength(0.5f).sound(SoundType.SAND)));
    public static final RegistryObject<Block> PALE_STONE = add("pale_stone", () -> new Block(stone()));
    public static final RegistryObject<Block> CARVED_PALE_STONE = add("carved_pale_stone", () -> new Block(stone()));
    public static final RegistryObject<Block> PALE_STONE_PILLAR = add("pale_stone_pillar", () -> new RotatedPillarBlock(stone()));
    public static final RegistryObject<Block> PALE_STONE_STAIRS = add("pale_stone_stairs", () -> new StairBlock(() -> PALE_STONE.get().defaultBlockState(), stone()));
    public static final RegistryObject<Block> PALE_STONE_SLAB = add("pale_stone_slab", () -> new SlabBlock(stone()));
    public static final RegistryObject<Block> REISHI_ORE = add("reishi_ore", () -> new DropExperienceBlock(stone().lightLevel(s -> 5), UniformInt.of(1, 4)));
    public static final RegistryObject<Block> DEAD_QUARTZ = add("dead_quartz", () -> new DeadQuartz(Properties.of().mapColor(MapColor.QUARTZ).strength(1.6f, 3).sound(SoundType.CALCITE).noOcclusion()));

    // Past the White Desert
    public static final RegistryObject<Block> CRYSTAL_SAND = add("crystal_sand", () -> new Block(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.5f).sound(SoundType.SAND).lightLevel(s -> 2)));
    public static final RegistryObject<Block> GREAT_CRYSTAL = add("great_crystal", () -> new com.ssbleach.wide.GreatCrystal(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.2f).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 13)));
    public static final RegistryObject<Block> CRYSTAL_CORE = BLOCKS.register("crystal_core", () -> new com.ssbleach.wide.GreatCrystal.Core(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.2f).noLootTable().sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 8).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> HOLLOW_WAY = BLOCKS.register("hollow_way", () -> new com.ssbleach.wide.HollowWay(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noCollission().noOcclusion().lightLevel(s -> 4)));

    // The Forest of Menos
    public static final RegistryObject<Block> MENOS_WOOD = add("menos_wood", () -> new com.ssbleach.forest.MenosTrunk.Heart(Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.5f, 4).sound(SoundType.NETHER_WOOD)));
    public static final RegistryObject<Block> MENOS_TRUNK = BLOCKS.register("menos_trunk", () -> new com.ssbleach.forest.MenosTrunk(Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.5f, 4).sound(SoundType.NETHER_WOOD).noOcclusion()));
    public static final RegistryObject<Block> ASHEN_SOIL = add("ashen_soil", () -> new Block(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.6f).sound(SoundType.SOUL_SOIL)));
    public static final RegistryObject<Block> REISHI_CLUSTER = add("reishi_cluster", () -> new com.ssbleach.forest.ReishiCluster(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.8f).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().noCollission().lightLevel(s -> 12)));

    // The Seireitei
    public static final RegistryObject<Block> PLASTER = add("white_plaster", () -> new Block(stone()));
    public static final RegistryObject<Block> TIMBER = add("dark_timber", () -> new RotatedPillarBlock(wood()));
    public static final RegistryObject<Block> TIMBER_PLANKS = add("dark_timber_planks", () -> new Block(wood()));
    public static final RegistryObject<Block> TIMBER_FENCE = add("dark_timber_fence", () -> new FenceBlock(wood()));
    public static final RegistryObject<Block> ROOF_TILES = add("roof_tiles", () -> new RoofTiles(tile()));
    public static final RegistryObject<Block> ROOF_RIDGE = add("roof_ridge", () -> new RoofRidge(tile()));
    public static final RegistryObject<Block> PAVING = add("court_paving", () -> new Block(stone()));
    public static final RegistryObject<Block> PAVING_STAIRS = add("court_paving_stairs", () -> new StairBlock(() -> PAVING.get().defaultBlockState(), stone()));
    public static final RegistryObject<Block> PAVING_SLAB = add("court_paving_slab", () -> new SlabBlock(stone()));
    public static final RegistryObject<Block> RAKED_GRAVEL = add("raked_gravel", () -> new Block(Properties.of().mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> SHOJI = add("shoji", () -> new Block(wood().lightLevel(s -> 7)));
    public static final RegistryObject<Block> TATAMI = add("tatami", () -> new Block(Properties.of().mapColor(MapColor.GRASS).strength(0.8f).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> SCROLL_SHELF = add("scroll_shelf", () -> new ScrollShelf(wood()));
    public static final RegistryObject<Block> PAPER_LANTERN = add("paper_lantern", () -> new Lantern(Block.box(4, 1, 4, 12, 13, 12), Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.4f).sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 14)));
    public static final RegistryObject<Block> STONE_LANTERN = add("stone_lantern", () -> new Lantern(Block.box(3, 0, 3, 13, 16, 13), stone().noOcclusion().lightLevel(s -> 13)));
    public static final RegistryObject<Block> TURF = add("court_turf", () -> new Block(Properties.of().mapColor(MapColor.GRASS).strength(0.6f).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> BLOSSOM_LEAVES = add("blossom_leaves", () -> new Block(Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.2f).sound(SoundType.CHERRY_LEAVES).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final RegistryObject<Block> BLOSSOM_LOG = add("blossom_log", () -> new RotatedPillarBlock(wood()));

    // The Court of Zero
    public static final RegistryObject<Block> COURT_MARBLE = add("court_marble", () -> new Block(stone()));
    public static final RegistryObject<Block> COURT_MARBLE_STAIRS = add("court_marble_stairs", () -> new StairBlock(() -> COURT_MARBLE.get().defaultBlockState(), stone()));
    public static final RegistryObject<Block> COURT_MARBLE_SLAB = add("court_marble_slab", () -> new SlabBlock(stone()));
    public static final RegistryObject<Block> COURT_SLATE = add("court_slate", () -> new Block(stone().mapColor(MapColor.COLOR_CYAN)));
    public static final RegistryObject<Block> COURT_TILE = add("court_tile", () -> new Block(stone().mapColor(MapColor.COLOR_CYAN)));
    public static final RegistryObject<Block> COURT_FLOOR = add("court_floor", () -> new Block(stone()));
    public static final RegistryObject<Block> COURT_FRIEZE = add("court_frieze", () -> new Block(stone()));
    public static final RegistryObject<Block> COURT_BRASS = add("court_brass", () -> new Block(stone().mapColor(MapColor.GOLD).sound(SoundType.COPPER)));
    public static final RegistryObject<Block> COURT_LIGHT = add("court_light", () -> new Block(stone().mapColor(MapColor.GOLD).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> SAND_LAMP = add("sand_lamp", () -> new Lantern(Block.box(4, 0, 4, 12, 16, 12), stone().mapColor(MapColor.GOLD).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 14)));
    public static final RegistryObject<Block> FALLING_SAND = add("endless_sand", () -> new com.ssbleach.court.FallingSand(Properties.of().mapColor(MapColor.SAND).strength(0.3f).sound(SoundType.SAND).noOcclusion().noCollission().lightLevel(s -> 9)));
    public static final RegistryObject<Block> COURT_COLUMN = BLOCKS.register("court_column", () -> new com.ssbleach.forest.MenosTrunk(stone().noOcclusion()));
    public static final RegistryObject<Block> COURT_SEAL = BLOCKS.register("court_seal", () -> new Block(Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1, 3600000).noLootTable().sound(SoundType.CALCITE).lightLevel(s -> 8)));
    public static final RegistryObject<Block> TALLY_LAMP = BLOCKS.register("tally_lamp", () -> new com.ssbleach.court.TallyLamp(Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000).noLootTable().sound(SoundType.GLASS).noOcclusion().lightLevel(s -> s.getValue(com.ssbleach.court.TallyLamp.LIT) ? 15 : 2)));

    // The Seam
    public static final RegistryObject<Block> SEAM_CLOTH = add("seam_cloth", () -> new Block(cloth()));
    public static final RegistryObject<Block> SEAM_STITCH = add("seam_stitch", () -> new Block(cloth().lightLevel(s -> 9)));
    public static final RegistryObject<Block> SEAM_PATH = add("seam_path", () -> new Block(cloth().mapColor(MapColor.COLOR_PINK).lightLevel(s -> 6)));
    public static final RegistryObject<Block> THREAD_SPOOL = add("thread_spool", () -> new Block(cloth().mapColor(MapColor.COLOR_PINK)));
    public static final RegistryObject<Block> LOOSE_THREAD = add("loose_thread", () -> new com.ssbleach.seam.LooseThread(cloth().mapColor(MapColor.COLOR_PINK).noOcclusion().noCollission().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    // The Long Watch
    public static final RegistryObject<Block> WATCH_STONE = add("watch_stone", () -> new Block(stone().mapColor(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> WATCH_BRICKS = add("watch_bricks", () -> new Block(stone().mapColor(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> WATCH_SLAB = add("watch_brick_slab", () -> new SlabBlock(stone().mapColor(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> WATCH_SILVER = add("watch_silver_block", () -> new Block(stone().mapColor(MapColor.METAL).sound(SoundType.METAL)));
    public static final RegistryObject<Block> WATCH_EYE = add("watch_eye", () -> new Block(stone().mapColor(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> WATCH_FLOOR = add("watch_floor", () -> new Block(stone().mapColor(MapColor.COLOR_LIGHT_BLUE)));
    public static final RegistryObject<Block> WATCH_GLASS = add("watch_glass", () -> new net.minecraft.world.level.block.GlassBlock(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6f).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> WATCH_LIGHT = add("watch_light", () -> new Block(stone().mapColor(MapColor.COLOR_PINK).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> BLACK_ICE = add("black_ice", () -> new Block(Properties.of().mapColor(MapColor.ICE).strength(1.2f).friction(0.985f).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> RIME = add("rime", () -> new Block(Properties.of().mapColor(MapColor.SNOW).strength(0.4f).sound(SoundType.SNOW)));
    public static final RegistryObject<Block> WATCH_COLUMN = BLOCKS.register("watch_column", () -> new com.ssbleach.forest.MenosTrunk(stone().mapColor(MapColor.COLOR_BLUE).noOcclusion()));
    public static final RegistryObject<Block> WATCH_SEAL = BLOCKS.register("watch_seal", () -> new Block(Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.METAL).lightLevel(s -> 7)));
    public static final RegistryObject<Block> WATCH_BELL = BLOCKS.register("watch_bell", () -> new com.ssbleach.watch.WatchBell(Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> GREAT_LENS = BLOCKS.register("great_lens", () -> new Lantern(Block.box(0, 0, 0, 16, 24, 16), Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1, 3600000).noLootTable().sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 15)));

    // The Falling Palace
    public static final RegistryObject<Block> CLOUDSTONE = add("cloudstone", () -> new Block(stone().mapColor(MapColor.SAND)));
    public static final RegistryObject<Block> PALACE_BRICKS = add("palace_bricks", () -> new Block(stone().mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> PALACE_SLAB = add("palace_brick_slab", () -> new SlabBlock(stone().mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> PALACE_FLOOR = add("palace_floor", () -> new Block(stone().mapColor(MapColor.QUARTZ)));
    public static final RegistryObject<Block> LAPIS_TILE = add("lapis_tile", () -> new Block(stone().mapColor(MapColor.LAPIS).sound(SoundType.DEEPSLATE_TILES)));
    public static final RegistryObject<Block> GILDED_TRIM = add("gilded_trim", () -> new Block(stone().mapColor(MapColor.GOLD).sound(SoundType.METAL)));
    public static final RegistryObject<Block> DAWN_GLASS = add("dawn_glass", () -> new net.minecraft.world.level.block.GlassBlock(Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.6f).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> DAWN_LAMP = add("dawn_lamp", () -> new Block(stone().mapColor(MapColor.GOLD).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> DAWN_TURF = add("dawn_turf", () -> new Block(Properties.of().mapColor(MapColor.GOLD).strength(0.6f).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> RED_BEAM = add("red_beam", () -> new Block(wood().mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> CLOUD = add("cloud", () -> new com.ssbleach.palace.CloudBlock(Properties.of().mapColor(MapColor.SNOW).strength(0.3f).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> PAPER_WALL = add("paper_wall", () -> new Block(cloth().mapColor(MapColor.SNOW)));
    public static final RegistryObject<Block> PAPER_FLOOR = add("paper_floor", () -> new Block(stone().mapColor(MapColor.SNOW)));
    public static final RegistryObject<Block> HUSH_STONE = add("hush_stone", () -> new Block(stone().mapColor(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> CLOTH_RED = add("royal_cloth_red", () -> new Block(cloth().mapColor(MapColor.COLOR_RED)));
    public static final RegistryObject<Block> CLOTH_BLUE = add("royal_cloth_blue", () -> new Block(cloth().mapColor(MapColor.COLOR_BLUE)));
    public static final RegistryObject<Block> CLOTH_GOLD = add("royal_cloth_gold", () -> new Block(cloth().mapColor(MapColor.GOLD)));
    public static final RegistryObject<Block> CLOTH_WHITE = add("royal_cloth_white", () -> new Block(cloth().mapColor(MapColor.SNOW)));
    public static final RegistryObject<Block> CLOTH_BLACK = add("royal_cloth_black", () -> new Block(cloth().mapColor(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> WARM_SPRING = BLOCKS.register("warm_spring", () -> new com.ssbleach.palace.Spring(true, Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1, 3600000).noLootTable().sound(SoundType.SLIME_BLOCK).noCollission().noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).lightLevel(s -> 8)));
    public static final RegistryObject<Block> COLD_SPRING = BLOCKS.register("cold_spring", () -> new com.ssbleach.palace.Spring(false, Properties.of().mapColor(MapColor.ICE).strength(-1, 3600000).noLootTable().sound(SoundType.SLIME_BLOCK).noCollission().noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).lightLevel(s -> 6)));
    public static final RegistryObject<Block> LOOM_CLOTH = BLOCKS.register("loom_cloth", () -> new com.ssbleach.palace.Cloth(Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000).noLootTable().sound(SoundType.WOOL).noOcclusion().lightLevel(s -> 6)));
    public static final RegistryObject<Block> FEAST_BASKET = BLOCKS.register("feast_basket", () -> new com.ssbleach.palace.Basket(Properties.of().mapColor(MapColor.WOOD).strength(-1, 3600000).noLootTable().sound(SoundType.BAMBOO).noOcclusion().lightLevel(s -> 9)));
    public static final RegistryObject<Block> PALACE_SEAL = BLOCKS.register("palace_seal", () -> new com.ssbleach.palace.Seal(Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000).noLootTable().sound(SoundType.METAL).lightLevel(s -> 9)));
    public static final RegistryObject<Block> PALACE_COLUMN = BLOCKS.register("palace_column", () -> new com.ssbleach.forest.MenosTrunk(stone().mapColor(MapColor.QUARTZ).noOcclusion()));

    // The Plummet
    public static final RegistryObject<Block> CINDER_ROCK = add("cinder_rock", () -> new Block(stone().mapColor(MapColor.TERRACOTTA_BLACK)));
    public static final RegistryObject<Block> BONE_ROCK = add("bone_rock", () -> new Block(stone().mapColor(MapColor.TERRACOTTA_BLACK)));
    public static final RegistryObject<Block> EMBER_VEIN = add("ember_vein", () -> new Block(stone().mapColor(MapColor.TERRACOTTA_BLACK).lightLevel(s -> 11)));
    public static final RegistryObject<Block> PACKED_ASH = add("packed_ash", () -> new Block(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.6f).sound(SoundType.SAND)));
    public static final RegistryObject<Block> CINDER_BRICKS = add("cinder_bricks", () -> new Block(stone().mapColor(MapColor.TERRACOTTA_BLACK)));
    public static final RegistryObject<Block> OLD_BONE = add("old_bone", () -> new Block(stone().mapColor(MapColor.SAND).sound(SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> FETTER_IRON = add("fetter_iron_block", () -> new Block(stone().mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK)));
    public static final RegistryObject<Block> FETTER_PLATE = add("fetter_plate", () -> new Block(stone().mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK)));
    public static final RegistryObject<Block> EMBER_LAMP = add("ember_lamp", () -> new Block(stone().mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK).lightLevel(s -> 15)));
    public static final RegistryObject<Block> HOT_CINDER = add("hot_cinder", () -> new com.ssbleach.plummet.HotCinder(stone().mapColor(MapColor.COLOR_ORANGE).lightLevel(s -> 13)));
    public static final RegistryObject<Block> FETTER_BARS = BLOCKS.register("fetter_bars", () -> new Block(Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.CHAIN).noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<Block> FETTER_RAIL = BLOCKS.register("fetter_rail", () -> new net.minecraft.world.level.block.IronBarsBlock(Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.CHAIN).noOcclusion()));
    public static final RegistryObject<Block> IRON_WEIGHT = BLOCKS.register("iron_weight", () -> new com.ssbleach.plummet.Laden(false, Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.ANVIL).noOcclusion().lightLevel(s -> 7)));
    public static final RegistryObject<Block> SCALES = BLOCKS.register("scales", () -> new com.ssbleach.plummet.Laden(true, Properties.of().mapColor(MapColor.METAL).strength(-1, 3600000).noLootTable().sound(SoundType.ANVIL).noOcclusion().lightLevel(s -> 7)));

    private static Properties cloth() {
        return Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.8f).sound(SoundType.WOOL);
    }

    private static Properties wood() {
        return Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.BASS).strength(2, 3).sound(SoundType.WOOD);
    }

    private static Properties tile() {
        return stone().mapColor(MapColor.COLOR_GRAY).noOcclusion();
    }

    private ModBlocks() {
    }

    private static Properties stone() {
        return Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5f, 6).requiresCorrectToolForDrops().sound(SoundType.CALCITE);
    }

    private static RegistryObject<Block> add(String name, Supplier<Block> b) {
        RegistryObject<Block> block = BLOCKS.register(name, b);
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
