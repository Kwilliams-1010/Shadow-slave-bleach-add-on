package com.ssbleach.combat;

import com.shadowslavemod.api.ability.AbilityHelpers;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A flying crescent. It cuts through every enemy once and breaks on walls; it never damages blocks. */
public final class SlashWave {
    /** @param halfWidth blocks to each side of the centre; @param halfHeight blocks above and below it */
    public record Shape(double speed, double range, double halfWidth, double halfHeight) {
    }

    private final ServerPlayer owner;
    private final ServerLevel level;
    private final Vec3 dir;
    private final Vec3 side;
    private final Vec3 up;
    private final Shape shape;
    private final float damage;
    private final ParticleOptions edge;
    private final ParticleOptions core;
    private final Consumer<LivingEntity> onHit;
    private final Set<UUID> struck = new HashSet<>();
    private Vec3 pos;
    private double travelled;

    public SlashWave(ServerPlayer owner, Shape shape, float damage, int edgeColor, int coreColor, Consumer<LivingEntity> onHit) {
        this.owner = owner;
        this.level = owner.serverLevel();
        this.dir = owner.getLookAngle().normalize();
        Vec3 s = this.dir.cross(new Vec3(0, 1, 0));
        // Looking straight up or down has no sideways of its own: use the body's.
        this.side = s.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, owner.getYRot() + 90) : s.normalize();
        this.up = this.side.cross(this.dir).normalize();
        this.shape = shape;
        this.damage = damage;
        this.edge = dust(edgeColor, 1.6f);
        this.core = dust(coreColor, 1.1f);
        this.onHit = onHit;
        this.pos = owner.getEyePosition().add(0, -0.3, 0);
    }

    public static ParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    ServerPlayer owner() {
        return owner;
    }

    /** @return false once the wave is spent */
    boolean tick() {
        if (owner.isRemoved() || owner.level() != level) {
            return false;
        }
        double step = Math.min(shape.speed, shape.range - travelled);
        Vec3 next = pos.add(dir.scale(step));
        if (!level.hasChunkAt(net.minecraft.core.BlockPos.containing(next))) {
            return false;
        }
        BlockHitResult wall = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        boolean blocked = wall.getType() != HitResult.Type.MISS;
        if (blocked) {
            step = wall.getLocation().distanceTo(pos);
            next = wall.getLocation();
        }
        strike(step);
        draw(next);
        pos = next;
        travelled += step;
        if (blocked) {
            level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        }
        return !blocked && travelled < shape.range - 1.0e-3;
    }

    private void strike(double step) {
        double reach = Math.max(shape.halfWidth, shape.halfHeight) + step + 3;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(reach), t -> AbilityHelpers.isEnemy(owner, t))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(pos);
            double w = e.getBbWidth() / 2, h = e.getBbHeight() / 2;
            double f = to.dot(dir);
            if (f < -w - 0.3 || f > step + w + 0.3 || Math.abs(to.dot(side)) > shape.halfWidth + w || Math.abs(to.dot(up)) > shape.halfHeight + h) {
                continue;
            }
            if (!struck.add(e.getUUID())) {
                continue;
            }
            e.invulnerableTime = 0;
            if (e.hurt(owner.damageSources().playerAttack(owner), damage)) {
                onHit.accept(e);
            }
        }
    }

    private void draw(Vec3 at) {
        int n = Math.max(6, (int) (shape.halfWidth * 6));
        for (int i = 0; i <= n; i++) {
            double t = -1 + 2.0 * i / n;
            // The tips trail behind the middle, which makes the crescent.
            Vec3 p = at.add(side.scale(t * shape.halfWidth)).add(dir.scale(-t * t * shape.halfWidth * 0.7));
            level.sendParticles(edge, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
            if (Math.abs(t) < 0.75) {
                Vec3 q = p.subtract(dir.scale(0.35));
                level.sendParticles(core, q.x, q.y, q.z, 1, 0.05, shape.halfHeight * 0.25, 0.05, 0);
            }
        }
    }
}
