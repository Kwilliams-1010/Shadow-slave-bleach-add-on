package com.ssbleach.combat;

import com.ssbleach.fx.Spark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The short, instant dash every Shinigami shares. */
public final class FlashStep {
    private static final double SHORTEST = 1.5;

    private FlashStep() {
    }

    /** Moves the player up to {@code range} blocks where they look, never into or through a wall. */
    public static boolean dash(ServerPlayer sp, double range) {
        Vec3 look = sp.getLookAngle();
        if (sp.onGround() && look.y < 0.25) {
            // On foot, looking a little down should still carry you forward.
            look = Vec3.directionFromRotation(0, sp.getYRot());
        }
        return dash(sp, look, range);
    }

    /** The same, whichever way they happen to be looking. */
    public static boolean dash(ServerPlayer sp, Vec3 way, double range) {
        Vec3 to = landing(sp, way.normalize(), range);
        if (to == null) {
            return false;
        }
        Vec3 from = sp.position();
        ServerLevel level = sp.serverLevel();
        sp.stopRiding();
        level.sendParticles(Spark.glow(0xF2F4FA, 1.8f), from.x, from.y + 1, from.z, 12, 0.2, 0.5, 0.2, 0.02);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 1.8f);
        sp.teleportTo(to.x, to.y, to.z);
        sp.resetFallDistance();
        var own = com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem());
        com.ssbleach.fx.Conjured.streak(level, from, to, own == null ? 0xBFD6FF : own.color(), 0xFFFFFF);
        level.sendParticles(Spark.glow(0xF2F4FA, 1.8f), to.x, to.y + 1, to.z, 8, 0.2, 0.5, 0.2, 0.02);
        return true;
    }

    private static Vec3 landing(ServerPlayer sp, Vec3 dir, double range) {
        ServerLevel level = sp.serverLevel();
        Vec3 from = sp.position();
        double open = Math.min(clear(sp, sp.getEyePosition(), dir, range), clear(sp, from.add(0, 0.65, 0), dir, range));
        for (double d = open; d >= SHORTEST; d -= 0.5) {
            Vec3 at = from.add(dir.scale(d));
            // The second height lets the dash climb a one-block step.
            for (double lift : new double[]{0, 0.6, 1.0}) {
                Vec3 p = at.add(0, lift, 0);
                BlockPos b = BlockPos.containing(p);
                if (level.hasChunkAt(b) && level.getWorldBorder().isWithinBounds(b) && level.isInWorldBounds(b)
                        && level.noCollision(sp, sp.getBoundingBox().move(p.subtract(from)))) {
                    return p;
                }
            }
        }
        return null;
    }

    private static double clear(ServerPlayer sp, Vec3 start, Vec3 dir, double range) {
        HitResult hit = sp.level().clip(new ClipContext(start, start.add(dir.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        return hit.getType() == HitResult.Type.MISS ? range : Math.max(0, hit.getLocation().distanceTo(start) - 0.4);
    }
}
