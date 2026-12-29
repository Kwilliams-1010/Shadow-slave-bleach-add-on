package com.ssbleach.forest;

import com.ssbleach.hollow.Hollow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of a trunk's rim. Its model is the piece of the round trunk that passes through it, so the whole comes out smooth. */
public class MenosTrunk extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, TrunkShape.PARTS.length - 1);
    /** Which quarter of the bark picture, which is four blocks tall. */
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, 3);
    /** How many quarter turns from the part that was modelled. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);
    private static final VoxelShape[] SHAPES = new VoxelShape[TrunkShape.PARTS.length * 8];

    public MenosTrunk(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(STEP, 0).setValue(TURN, 0));
    }

    /** The part's place, turned. */
    public static int[] turned(int x, int z, int turn) {
        for (int i = 0; i < turn; i++) {
            int was = x;
            x = -z;
            z = was;
        }
        return new int[] {x, z};
    }

    public static double radius(int size, int form) {
        double r = TrunkShape.RADIUS[size][0], foot = TrunkShape.RADIUS[size][1];
        return form == 0 ? r : r + (foot - r) * Math.pow(1 - (form - 0.5) / TrunkShape.RISE, 1.8);
    }

    private static VoxelShape shape(int part, int turn, boolean tight) {
        int k = (part * 4 + turn) * 2 + (tight ? 1 : 0);
        if (SHAPES[k] == null) {
            int[] p = TrunkShape.PARTS[part], at = turned(p[2], p[3], turn);
            double r = radius(p[0], tight ? 0 : p[1]);
            VoxelShape s = Shapes.empty();
            for (int x = 0; x < 8; x++) {
                int from = -1, to = -1;
                for (int z = 0; z < 8; z++) {
                    if (Math.hypot(at[0] - 0.5 + (x + 0.5) / 8, at[1] - 0.5 + (z + 0.5) / 8) <= r) {
                        from = from < 0 ? z : from;
                        to = z + 1;
                    }
                }
                if (from >= 0) {
                    s = Shapes.joinUnoptimized(s, Shapes.box(x / 8.0, 0, from / 8.0, (x + 1) / 8.0, 1, to / 8.0), BooleanOp.OR);
                }
            }
            SHAPES[k] = s.isEmpty() ? tight ? s : Shapes.box(0.4, 0, 0.4, 0.6, 1, 0.6) : s.optimize();
        }
        return SHAPES[k];
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return shape(s.getValue(PART), s.getValue(TURN), false);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        // Hollows push past the spreading foot. Otherwise the big ones end up standing on it.
        return shape(s.getValue(PART), s.getValue(TURN), c instanceof EntityCollisionContext e && e.getEntity() instanceof Hollow);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState s, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PART, STEP, TURN);
    }

    @Override
    public boolean isPathfindable(BlockState s, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    /** What's inside a trunk. Nobody can see where it touches the bark, so that isn't drawn. */
    public static final class Heart extends Block {
        public Heart(Properties p) {
            super(p);
        }

        @Override
        public boolean skipRendering(BlockState s, BlockState other, net.minecraft.core.Direction d) {
            return d.getAxis().isHorizontal() && other.getBlock() instanceof MenosTrunk || super.skipRendering(s, other, d);
        }
    }
}
