package com.ssbleach.court;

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

/** Lays down the part of the court that falls in one chunk. */
public final class CourtFeature extends Feature<NoneFeatureConfiguration> {
    public CourtFeature() {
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
                if (!Court.inside(x, z)) {
                    continue;
                }
                any = true;
                for (int y = Court.GROUND - 9; y < Court.TOP; y++) {
                    BlockState s = Court.at(x, y, z);
                    p.set(x, y, z);
                    if (s != null) {
                        w.setBlock(p, s, Block.UPDATE_CLIENTS);
                        if (s.is(Blocks.CHEST)) {
                            RandomizableContainerBlockEntity.setLootTable(w, c.random(), p, CourtOfZero.LOOT);
                        }
                    } else if (y >= Court.GROUND && !w.getBlockState(p).isAir()) {
                        w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return any;
    }
}
