package com.ssbleach.palace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One step of the loom: a sheet pulled tight. When it's about to be drawn in, it goes thin first. */
public final class Cloth extends Block {
    public static final BooleanProperty THIN = BooleanProperty.create("thin");
    private static final VoxelShape SHAPE = box(0, 12, 0, 16, 16, 16);

    public Cloth(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(THIN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(THIN);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState s, BlockGetter l, BlockPos p) {
        return Shapes.empty();
    }

    @Override
    public void fallOn(Level level, BlockState s, BlockPos p, Entity e, float far) {
        e.causeFallDamage(far, 0.2f, level.damageSources().fall());
    }
}
