package com.ssbleach.watch;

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

/** Lays down the part of the Long Watch that falls in one chunk. */
public final class WatchFeature extends Feature<NoneFeatureConfiguration> {
    public WatchFeature() {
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
                if (!Watch.inside(x, z)) {
                    continue;
                }
                any = true;
                for (int y = Watch.GROUND - 12; y < Watch.TOP; y++) {
                    BlockState s = Watch.at(x, y, z);
                    p.set(x, y, z);
                    if (s != null) {
                        w.setBlock(p, s, Block.UPDATE_CLIENTS);
                        if (s.is(Blocks.CHEST)) {
                            RandomizableContainerBlockEntity.setLootTable(w, c.random(), p, LongWatch.LOOT);
                        }
                    } else if (y > Watch.ICE && !w.getBlockState(p).isAir()) {
                        w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return any;
    }
}
