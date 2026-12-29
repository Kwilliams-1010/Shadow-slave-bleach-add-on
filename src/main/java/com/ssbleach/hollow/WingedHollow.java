package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Circles overhead, folds its wings and dives, then climbs away again. */
public final class WingedHollow extends Hollow {
    private static final EntityDataAccessor<Boolean> DIVING = SynchedEntityData.defineId(WingedHollow.class, EntityDataSerializers.BOOLEAN);

    public WingedHollow(EntityType<? extends WingedHollow> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    public int wildness() {
        return 1;
    }

    @Override
    protected int lineage() {
        return 1;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Hunt());
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DIVING, false);
    }

    public boolean isDiving() {
        return entityData.get(DIVING);
    }

    @Override
    public void travel(Vec3 input) {
        // It moves only by what Hunt gives it, so there is no walking or falling to work out.
        if (isControlledByLocalInstance()) {
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.94));
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float distance, float by, DamageSource s) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean ground, BlockState s, BlockPos pos) {
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(0.95)).add(0, getBbHeight() * 0.65, 0);
        return new AABB(c, c).inflate(0.48);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sounds.WINGED_VOICE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return Sounds.HOLLOW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Sounds.HOLLOW_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.65f + random.nextFloat() * 0.1f;
    }

    private void steer(Vec3 to, double speed, double turn) {
        Vec3 way = to.subtract(position());
        if (way.lengthSqr() > 1e-4) {
            setDeltaMovement(getDeltaMovement().add(way.normalize().scale(speed).subtract(getDeltaMovement()).scale(turn)));
        }
        Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1e-4) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90, 14));
            yBodyRot = yHeadRot = getYRot();
        }
        setXRot((float) -(Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private final class Hunt extends Goal {
        private double angle = random.nextDouble() * Math.PI * 2;
        private int wait = 60, diving;

        Hunt() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            entityData.set(DIVING, false);
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (diving > 0 && t != null) {
                diving--;
                steer(t.position().add(0, t.getBbHeight() * 0.6, 0), 0.85, 0.16);
                boolean touch = getBoundingBox().inflate(0.4).intersects(t.getBoundingBox());
                if (touch) {
                    doHurtTarget(t);
                }
                if (touch || diving == 0 || horizontalCollision || verticalCollision) {
                    diving = 0;
                    entityData.set(DIVING, false);
                    wait = 70 + random.nextInt(50);
                    setDeltaMovement(getDeltaMovement().multiply(0.6, 0, 0.6).add(0, 0.55, 0));
                }
                return;
            }
            entityData.set(DIVING, false);
            diving = 0;
            angle += 0.028;
            Vec3 middle = t != null ? t.position() : position();
            double radius = t != null ? 11 : 6;
            BlockPos under = BlockPos.containing(middle);
            double ground = t != null ? t.getY() : level().getHeight(Heightmap.Types.MOTION_BLOCKING, under.getX(), under.getZ());
            steer(new Vec3(middle.x + Math.cos(angle) * radius, ground + 9 + Math.sin(angle * 2.3) * 1.5, middle.z + Math.sin(angle) * radius), t != null ? 0.42 : 0.25, 0.09);
            if (t != null && --wait <= 0 && getSensing().hasLineOfSight(t)) {
                diving = 45;
                entityData.set(DIVING, true);
                playSound(Sounds.GALE.get(), 3, Sounds.near(0.7f));
            }
        }
    }
}
