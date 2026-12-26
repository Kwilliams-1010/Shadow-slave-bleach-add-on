package com.ssbleach.seam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Threads that hang across the way. You can push through them, slowly. */
public final class LooseThread extends Block {
    public LooseThread(Properties p) {
        super(p);
    }

    @Override
    public void entityInside(BlockState s, Level level, BlockPos pos, Entity e) {
        if (!(e instanceof Mender)) {
            e.makeStuckInBlock(s, new Vec3(0.4, 0.55, 0.4));
        }
    }
}
