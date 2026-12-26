package com.ssbleach.seireitei;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A round lamp smaller than its block. */
public final class Lantern extends Block {
    private final VoxelShape shape;

    public Lantern(VoxelShape shape, Properties p) {
        super(p);
        this.shape = shape;
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return shape;
    }
}
