package com.ssbleach.seireitei;

import com.ssbleach.hueco.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** The blossom trees on the hills outside the wall. */
public final class BlossomTree extends Feature<NoneFeatureConfiguration> {
    public BlossomTree() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        BlockPos at = c.origin();
        if (Town.inside(at.getX(), at.getZ(), 12) || !c.level().getBlockState(at.below()).is(ModBlocks.TURF.get())) {
            return false;
        }
        Town.tree(at.getX(), at.getY(), at.getZ(), c.random().nextLong(), (x, y, z, s) -> {
            BlockPos p = new BlockPos(x, y, z);
            if (Math.abs(x - at.getX()) <= 8 && Math.abs(z - at.getZ()) <= 8 && c.level().getBlockState(p).canBeReplaced()) {
                c.level().setBlock(p, s, Block.UPDATE_CLIENTS);
            }
        });
        return true;
    }
}
