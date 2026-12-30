package com.ssbleach.nine;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays down the part of a drawing that falls in one chunk. */
public final class NineFeature extends Feature<NoneFeatureConfiguration> {
    /** One of the two drawings, a column at a time. Null in a column means it's as the world made it. */
    interface Drawing {
        boolean inside(int x, int z);

        int low();

        BlockState[] column(int x, int z);

        List<BlockPos> chests();

        BlockState chest(BlockPos p);
    }

    private final Supplier<Drawing> what;
    private final ResourceLocation loot;

    private NineFeature(Supplier<Drawing> what, ResourceLocation loot) {
        super(NoneFeatureConfiguration.CODEC);
        this.what = what;
        this.loot = loot;
    }

    public static NineFeature hall() {
        return new NineFeature(() -> HallShape.IT, Hall.LOOT);
    }

    public static NineFeature room() {
        return new NineFeature(() -> RoomShape.IT, Room.LOOT);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel w = c.level();
        Drawing d = what.get();
        int cx = c.origin().getX() >> 4 << 4, cz = c.origin().getZ() >> 4 << 4;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = cx; x < cx + 16; x++) {
            for (int z = cz; z < cz + 16; z++) {
                if (d.inside(x, z)) {
                    BlockState[] all = d.column(x, z);
                    for (int i = 0; i < all.length; i++) {
                        if (all[i] != null) {
                            w.setBlock(p.set(x, d.low() + i, z), all[i], Block.UPDATE_CLIENTS);
                            any = true;
                        }
                    }
                }
            }
        }
        for (BlockPos q : d.chests()) {
            if (q.getX() >> 4 << 4 == cx && q.getZ() >> 4 << 4 == cz) {
                w.setBlock(q, d.chest(q), Block.UPDATE_CLIENTS);
                RandomizableContainerBlockEntity.setLootTable(w, c.random(), q, loot);
            }
        }
        return any;
    }
}
