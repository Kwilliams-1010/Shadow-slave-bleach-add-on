package com.ssbleach.seireitei;

import com.ssbleach.SsBleach;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays down the part of the town that falls in one chunk. Each chunk does its own, so the town arrives with the land. */
public final class TownFeature extends Feature<NoneFeatureConfiguration> {
    public TownFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel w = c.level();
        int cx = c.origin().getX() >> 4, cz = c.origin().getZ() >> 4;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = cx * 16; x < cx * 16 + 16; x++) {
            for (int z = cz * 16; z < cz * 16 + 16; z++) {
                if (!Town.inside(x, z, 2)) {
                    continue;
                }
                any = true;
                for (int y = Town.GROUND - 9; y < Town.TOP; y++) {
                    BlockState s = Town.at(x, y, z);
                    p.set(x, y, z);
                    if (s != null) {
                        w.setBlock(p, s, Block.UPDATE_CLIENTS);
                        if (s.is(Blocks.CHEST)) {
                            RandomizableContainerBlockEntity.setLootTable(w, c.random(), p, SsBleach.id("chests/archive"));
                        }
                    } else if (y >= Town.GROUND && !w.getBlockState(p).isAir()) {
                        w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return any;
    }
}
