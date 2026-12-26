package com.ssbleach.court;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sand that never stops falling. You can walk through it. */
public final class FallingSand extends Block {
    public FallingSand(Properties p) {
        super(p);
    }

    @Override
    public boolean skipRendering(BlockState s, BlockState beside, Direction d) {
        return beside.is(this) || super.skipRendering(s, beside, d);
    }

    @Override
    public VoxelShape getVisualShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    public float getShadeBrightness(BlockState s, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter level, BlockPos pos) {
        return true;
    }
}
