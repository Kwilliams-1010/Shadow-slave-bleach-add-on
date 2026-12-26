package com.ssbleach.plummet;

import com.ssbleach.hueco.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays down the part of the Plummet that falls in one chunk. */
public final class ShaftFeature extends Feature<NoneFeatureConfiguration> {
    public ShaftFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel w = c.level();
        int cx = c.origin().getX() >> 4 << 4, cz = c.origin().getZ() >> 4 << 4;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState rock = ModBlocks.CINDER_ROCK.get().defaultBlockState();
        boolean any = false;
        for (int x = cx; x < cx + 16; x++) {
            for (int z = cz; z < cz + 16; z++) {
                if (!ShaftShape.inside(x, z)) {
                    continue;
                }
                BlockState[] all = ShaftShape.column(x, z);
                for (int i = 0; i < all.length; i++) {
                    if (all[i] != rock) { // it's solid rock to begin with
                        w.setBlock(p.set(x, ShaftShape.LOW + i, z), all[i], Block.UPDATE_CLIENTS);
                    }
                }
                any = true;
            }
        }
        for (BlockPos q : ShaftShape.chests()) {
            if (q.getX() >> 4 << 4 == cx && q.getZ() >> 4 << 4 == cz) {
                w.setBlock(q, ShaftShape.chest(q), Block.UPDATE_CLIENTS);
                RandomizableContainerBlockEntity.setLootTable(w, c.random(), q, Plummet.LOOT);
            }
        }
        for (int n = 0; n < ShaftShape.TURNS; n++) {
            for (BlockPos q : new BlockPos[] {ShaftShape.weight(n), ShaftShape.scales(n)}) {
                if (q.getX() >> 4 << 4 == cx && q.getZ() >> 4 << 4 == cz) {
                    w.setBlock(q, (q.equals(ShaftShape.weight(n)) ? ModBlocks.IRON_WEIGHT : ModBlocks.SCALES).get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return any;
    }
}
