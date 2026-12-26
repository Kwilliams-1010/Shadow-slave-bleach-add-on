package com.ssbleach.plummet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something with a weight on it, or without one: the stands the iron weights wait on, and the scales they're for. */
public final class Laden extends Block {
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape WEIGHT = Block.box(1, 0, 1, 15, 18, 15), STAND = Block.box(3, 0, 3, 13, 2, 13), SCALES = Block.box(1, 0, 1, 15, 20, 15);

    private final boolean scales;

    public Laden(boolean scales, Properties p) {
        super(p);
        this.scales = scales;
        registerDefaultState(stateDefinition.any().setValue(FULL, !scales));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FULL);
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (p instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            if (scales) {
                Plummet.weigh(sp, pos);
            } else {
                Plummet.take(sp, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return scales ? SCALES : s.getValue(FULL) ? WEIGHT : STAND;
    }
}
