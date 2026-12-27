package com.ssbleach.palace;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The great door. It never opens. It lets people through, one at a time, once all five keepers have vouched for them. */
public final class Seal extends Block {
    public Seal(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player who, InteractionHand hand, BlockHitResult hit) {
        if (who instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            Palace.knock(sp, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
