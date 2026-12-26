package com.ssbleach.hueco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A piece of a dead quartz tree. It reaches back, at any angle, to the piece it grew from, so branches come out smooth. */
public final class DeadQuartz extends Block {
    /** Which of the 26 neighbours it grew from; 13, the middle, is none. */
    public static final IntegerProperty FROM = IntegerProperty.create("from", 0, 26);
    /** 0 is the thickest. */
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 3);
    private static final double[] RADIUS = {0.42, 0.28, 0.17, 0.09};
    private static final VoxelShape[] SHAPES = new VoxelShape[27 * 4];

    static {
        for (int from = 0; from < 27; from++) {
            for (int size = 0; size < 4; size++) {
                double r = RADIUS[size];
                int[] d = {from / 9 - 1, from / 3 % 3 - 1, from % 3 - 1};
                double[] low = new double[3], high = new double[3];
                for (int i = 0; i < 3; i++) {
                    low[i] = d[i] < 0 ? 0 : 0.5 - r;
                    high[i] = d[i] > 0 ? 1 : 0.5 + r;
                }
                SHAPES[from * 4 + size] = Shapes.box(low[0], low[1], low[2], high[0], high[1], high[2]);
            }
        }
    }

    public DeadQuartz(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FROM, 13).setValue(SIZE, 1));
    }

    /** @param dx where it grew from, each -1 to 1 */
    public BlockState grown(int dx, int dy, int dz, int size) {
        return defaultBlockState().setValue(FROM, (dx + 1) * 9 + (dy + 1) * 3 + dz + 1).setValue(SIZE, size);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction d = c.getClickedFace().getOpposite();
        BlockState on = c.getLevel().getBlockState(c.getClickedPos().relative(d));
        int size = on.is(this) ? on.getValue(SIZE) : 1;
        // Building on: sneaking makes the next piece thinner.
        return grown(d.getStepX(), d.getStepY(), d.getStepZ(), c.isSecondaryUseActive() ? Math.min(3, size + 1) : size);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return SHAPES[s.getValue(FROM) * 4 + s.getValue(SIZE)];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FROM, SIZE);
    }

    @Override
    public boolean isPathfindable(BlockState s, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
