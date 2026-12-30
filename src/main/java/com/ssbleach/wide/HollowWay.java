package com.ssbleach.wide;

import com.ssbleach.forest.MenosForest;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where the sand has fallen through. Step in, and you come down in the Forest of Menos. No key. */
public final class HollowWay extends Block {
    public HollowWay(Properties p) {
        super(p);
    }

    @Override
    public void entityInside(BlockState s, Level level, BlockPos pos, Entity e) {
        if (!(e instanceof ServerPlayer sp) || level.dimension() != HuecoMundo.LEVEL || sp.isSpectator() || !sp.isAlive() || sp.isOnPortalCooldown()) {
            return;
        }
        sp.setPortalCooldown();
        String no = MenosForest.refuses(sp);
        if (no != null) { // it breathes out, and they're standing on the edge again
            sp.displayClientMessage(Component.translatable("block.ssbleach.hollow_way.not_yet").append(" ").append(Component.translatable(no)), false);
            sp.push(sp.getRandom().nextGaussian() * 0.3, 1.5, sp.getRandom().nextGaussian() * 0.3);
            sp.hurtMarked = true;
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, false, false));
            level.playSound(null, pos, com.ssbleach.fx.Sounds.GALE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.5f, 0.6f);
            return;
        }
        sp.server.execute(() -> MenosForest.descend(sp));
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
            level.addParticle(ParticleTypes.SOUL, pos.getX() + r.nextDouble(), pos.getY() + 1, pos.getZ() + r.nextDouble(), 0, 0.03, 0);
        }
    }
}
