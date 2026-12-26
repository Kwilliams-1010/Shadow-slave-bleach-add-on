package com.ssbleach.hueco;

import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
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

/** What Hueco Mundo is made of. */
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
