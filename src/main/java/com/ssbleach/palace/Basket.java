package com.ssbleach.palace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something for Dama's pot. It's only there while somebody is cooking against the clock. */
public final class Basket extends Block {
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 13, 14);

    public Basket(Properties p) {
        super(p);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player who, InteractionHand hand, BlockHitResult hit) {
        if (who instanceof ServerPlayer sp) {
            Trials.basket(sp, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
