package com.ssbleach.palace;

import com.ssbleach.fx.Spark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pool you can sit in, hot or cold. It soaks out fire, and falls into it don't hurt. */
public final class Spring extends Block {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 13, 16);
    final boolean hot;

    public Spring(boolean hot, Properties p) {
        super(p);
        this.hot = hot;
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public boolean skipRendering(BlockState s, BlockState next, Direction d) {
        return next.is(this) || super.skipRendering(s, next, d);
    }

    @Override
    public void entityInside(BlockState s, Level level, BlockPos p, Entity e) {
        e.resetFallDistance();
        if (e instanceof LivingEntity l) {
            l.clearFire();
            l.makeStuckInBlock(s, new net.minecraft.world.phys.Vec3(0.86, 1, 0.86));
        }
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos p, RandomSource r) {
        if (r.nextInt(hot ? 5 : 9) == 0) {
            level.addParticle(Spark.glow(hot ? 0xF6E2D0 : 0xCDEBFF, hot ? 2.6f : 1.5f), p.getX() + r.nextFloat(), p.getY() + 0.9, p.getZ() + r.nextFloat(), 0, hot ? 0.035 : 0.008, 0);
        }
    }
}
