package com.ssbleach.hollow;

import com.ssbleach.SsBleach;
import com.ssbleach.captain.Aizen;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A Hollow that fights in moves: it's always doing one thing, and the model can see which and for how long. */
public abstract class Fighter extends Hollow {
    public static final ResourceKey<DamageType> CERO = ResourceKey.create(Registries.DAMAGE_TYPE, SsBleach.id("cero"));
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Fighter.class, EntityDataSerializers.INT);

    protected int ticks;
    private Conjured beam;

    protected Fighter(EntityType<? extends Fighter> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOVE, 0);
    }

    protected final int move() {
        return entityData.get(MOVE);
    }

    protected final void go(Enum<?> move) {
        entityData.set(MOVE, move.ordinal());
        ticks = 0;
        if (beam != null) {
            beam.finish();
            beam = null;
        }
    }

    public final int moveTicks() {
        return ticks;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOVE.equals(key) && level().isClientSide) {
            ticks = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
    }

    @Override
    public void remove(RemovalReason why) {
        if (beam != null) {
            beam.discard();
        }
        super.remove(why);
    }

    protected final double horizontal(Entity e) {
        return Math.sqrt(distanceToSqr(e.getX(), getY(), e.getZ()));
    }

    protected final void face(Vec3 at, float most) {
        float want = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), want, most));
        yBodyRot = yHeadRot = getYRot();
    }

    protected final Vec3 forward() {
        return Vec3.directionFromRotation(0, yBodyRot);
    }

    protected final boolean fair(LivingEntity e) {
        // Under Kyoka Suigetsu it can't tell its own kind apart.
        return e != this && e.isAlive() && (!(e instanceof Hollow) || Aizen.deceived(this)) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    protected final List<LivingEntity> near(Vec3 at, double r) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, r + 1, r), e -> fair(e) && e.distanceToSqr(at.x, e.getY(), at.z) <= (r + e.getBbWidth() / 2) * (r + e.getBbWidth() / 2));
    }

    protected final boolean strike(LivingEntity e, float share, double push, double up) {
        if (!e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * share)) {
            return false;
        }
        Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-3 ? forward() : away.normalize();
        e.push(away.x * push, up, away.z * push);
        e.hurtMarked = true;
        return true;
    }

    protected final DamageSource cero() {
        return new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CERO), this);
    }

    /** One direction turned towards another by at most this many degrees. */
    protected static Vec3 turn(Vec3 from, Vec3 to, double degrees) {
        double angle = Math.toDegrees(Math.acos(Mth.clamp(from.dot(to), -1, 1)));
        return angle < 1e-3 ? to : from.lerp(to, Math.min(1, degrees / angle)).normalize();
    }

    /** Springs away from someone, to get room for something bigger. */
    protected final void springBack(LivingEntity from, double speed) {
        Vec3 away = position().subtract(from.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-3 ? forward().scale(-1) : away.normalize();
        getNavigation().stop();
        setDeltaMovement(away.x * speed, 0.38, away.z * speed);
        hasImpulse = true;
    }

    /** Soft grey dust off the ground. */
    protected final void dust(ServerLevel sl, Vec3 at, int n, double spread) {
        sl.sendParticles(Spark.glow(0x43454C, 3.6f), at.x, at.y + 0.25, at.z, n, spread * 0.55, 0.15, spread * 0.55, 0.05);
    }

    /** Light gathers at a point: call every tick while it does. */
    protected final void gather(ServerLevel sl, Vec3 at, float done, int color, float size) {
        for (int i = 0; i < 4; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(size * (1.6 + random.nextDouble()));
            sl.sendParticles(Spark.glow(color, 1.2f * size), at.x + out.x, at.y + out.y, at.z + out.z, 0, -out.x, -out.y, -out.z, 0.11);
        }
        sl.sendParticles(Spark.glow(color, (1.5f + 5 * done) * size), at.x, at.y, at.z, 2, 0.03, 0.03, 0.03, 0);
        sl.sendParticles(Spark.glow(0xFFFFFF, (0.8f + 2.6f * done) * size), at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
    }

    /** A Cero for this tick: burns everything on the line, up to the first wall. Trunks and rock stop it. */
    protected final void beam(ServerLevel sl, Vec3 from, Vec3 dir, double far, float wide, int color, float damage) {
        Vec3 to = sl.clip(new ClipContext(from, from.add(dir.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        float length = (float) from.distanceTo(to);
        if (beam == null || beam.isRemoved()) {
            beam = Conjured.make(sl, Conjured.Kind.BEAM, from, 0, this, 200, wide, null).painted(color, 0xFFFFFF, length);
        }
        beam.setPos(from);
        beam.point(dir, length);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide + 0.5), this::fair)) {
            if (e.getBoundingBox().inflate(wide * 0.8).clip(from, to).isPresent() || e.getBoundingBox().inflate(wide * 0.8).contains(from)) {
                if (e.hurt(cero(), damage)) {
                    e.setSecondsOnFire(2);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            Vec3 p = from.lerp(to, random.nextDouble());
            sl.sendParticles(Spark.glow(color, 1.8f), p.x, p.y, p.z, 1, wide * 0.4, wide * 0.4, wide * 0.4, 0.02);
        }
        sl.sendParticles(Spark.glow(color, 3.2f), to.x, to.y, to.z, 6, wide * 0.6, wide * 0.6, wide * 0.6, 0.12);
    }
}
