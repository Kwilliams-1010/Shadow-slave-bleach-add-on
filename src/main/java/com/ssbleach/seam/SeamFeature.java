package com.ssbleach.seam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays down the part of the Seam that falls in one chunk. */
public final class SeamFeature extends Feature<NoneFeatureConfiguration> {
    public SeamFeature() {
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
                if (SeamShape.within(x, z)) {
                    int f = SeamShape.floor(z);
                    for (int y = f - 8; y < f + 14; y++) {
                        BlockState s = SeamShape.at(x, y, z);
                        if (s != null) {
                            w.setBlock(p.set(x, y, z), s, Block.UPDATE_CLIENTS);
                            any = true;
                        }
                    }
                }
            }
        }
        return any;
    }
}
