package com.ssbleach.forest;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Crystals that light the forest. They grow from any side of a block. */
public final class ReishiCluster extends DirectionalBlock {
    private static final VoxelShape UP = Block.box(3, 0, 3, 13, 12, 13), DOWN = Block.box(3, 4, 3, 13, 16, 13), NORTH = Block.box(3, 3, 4, 13, 13, 16), SOUTH = Block.box(3, 3, 0, 13, 13, 12), EAST = Block.box(0, 3, 3, 12, 13, 13), WEST = Block.box(4, 3, 3, 16, 13, 13);

    public ReishiCluster(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = defaultBlockState().setValue(FACING, c.getClickedFace());
        return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        Direction d = s.getValue(FACING);
        BlockPos on = pos.relative(d.getOpposite());
        return level.getBlockState(on).isFaceSturdy(level, on, d);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
        return d == s.getValue(FACING).getOpposite() && !s.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, @Nullable BlockPos pos, CollisionContext c) {
        return switch (s.getValue(FACING)) {
            case UP -> UP;
            case DOWN -> DOWN;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }
}
