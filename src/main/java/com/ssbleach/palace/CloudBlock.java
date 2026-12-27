package com.ssbleach.palace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Cloud thick enough to stand on. Nobody has ever been hurt landing on one. */
public final class CloudBlock extends Block {
    public CloudBlock(Properties p) {
        super(p);
    }

    @Override
    public void fallOn(Level level, BlockState s, BlockPos p, Entity e, float far) {
        e.resetFallDistance();
    }
}
