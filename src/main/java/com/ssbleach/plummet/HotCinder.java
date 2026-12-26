package com.ssbleach.plummet;

import com.ssbleach.hollow.Hollow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Ground that's still burning underneath. Only what belongs down here can stand on it. */
public final class HotCinder extends Block {
    public HotCinder(Properties p) {
        super(p);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState s, Entity e) {
        if (!level.isClientSide && e instanceof LivingEntity who && !(e instanceof Hollow) && !who.fireImmune()) {
            who.hurt(level.damageSources().hotFloor(), 4);
        }
        super.stepOn(level, pos, s, e);
    }
}
