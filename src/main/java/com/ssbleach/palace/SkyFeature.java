package com.ssbleach.palace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays down the part of the Falling Palace that falls in one chunk. */
public final class SkyFeature extends Feature<NoneFeatureConfiguration> {
    public SkyFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel w = c.level();
        int cx = c.origin().getX() >> 4 << 4, cz = c.origin().getZ() >> 4 << 4;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = cx; x < cx + 16; x++) {
            for (int z = cz; z < cz + 16; z++) {
                if (!Skyhold.inside(x, z)) {
                    continue;
                }
                for (int y = Skyhold.LOW; y < Skyhold.HIGH; y++) {
                    BlockState s = Skyhold.at(x, y, z);
                    if (s != null) {
                        w.setBlock(p.set(x, y, z), s, Block.UPDATE_CLIENTS);
                        if (s.is(Blocks.CHEST)) {
                            RandomizableContainerBlockEntity.setLootTable(w, c.random(), p, Palace.LOOT);
                        }
                        any = true;
                    }
                }
            }
        }
        return any;
    }
}
