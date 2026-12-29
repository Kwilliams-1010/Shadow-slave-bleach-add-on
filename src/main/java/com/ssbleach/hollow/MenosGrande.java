package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Conjured;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Hundreds of Hollows under one cloth. Slow, taller than a house, and it can reach you from anywhere it can see you. */
public final class MenosGrande extends Fighter {
    public enum Move { WALK, GATHER, FIRE, SPENT, STAMP }

    public static final int GATHER = 40, FIRE = 34, SPENT = 64, STAMP_HIT = 18, STAMP = 34, REACH = 44;
    private static final int RED = 0xFF3A2C;

    private int ceroRest = 60, stampRest = 20;
    private Vec3 aim = new Vec3(0, 0, 1);
    private Conjured weak;

    public MenosGrande(EntityType<? extends MenosGrande> type, Level level) {
        super(type, level);
        xpReward = 40;
        setMaxUpStep(1.6f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 240).add(Attributes.ATTACK_DAMAGE, 13).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 6);
    }

    @Override
    public int wildness() {
        return 2;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }
        });
        targets();
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** Where its mouth is while it stands up straight. */
    private Vec3 mouth() {
        return position().add(forward().scale(1.35)).add(0, 8.7, 0);
    }

    @Override
    protected AABB mask() {
        // Bent over, the mask hangs well in front of it, low enough to reach.
        boolean low = state() == Move.SPENT && ticks > 12 && ticks < SPENT - 10;
        Vec3 c = position().add(forward().scale(low ? 5.2 : 1)).add(0, low ? 2.7 : 9.6, 0);
        return new AABB(c, c).inflate(1.15, low ? 1.2 : 1.4, 1.15);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        if (weak == null || weak.isRemoved()) {
            weak = Conjured.make(sl, Conjured.Kind.WEAK, mask().getCenter(), 0, this, Integer.MAX_VALUE, 2.4f, w -> isAlive() && !isRemoved());
        }
        Vec3 c = mask().getCenter();
        weak.setPos(c.x, c.y - 1.2, c.z);
        LivingEntity t = getTarget();
        ceroRest--;
        stampRest--;
        switch (state()) {
            case WALK -> {
                if (t == null || !t.isAlive()) {
                    return;
                }
                double far = horizontal(t);
                getLookControl().setLookAt(t, 8, 30);
                if (far < 4.6 && stampRest <= 0) {
                    getNavigation().stop();
                    go(Move.STAMP);
                } else if (ceroRest <= 0 && far > 6 && far < REACH - 4 && getSensing().hasLineOfSight(t)) {
                    getNavigation().stop();
                    aim = t.getBoundingBox().getCenter().subtract(mouth()).normalize();
                    playSound(Sounds.CERO_CHARGE.get(), 4, Sounds.near(0.6f));
                    go(Move.GATHER);
                } else if (far > 3.4) {
                    if (tickCount % 10 == 0) {
                        getNavigation().moveTo(t, 1.15);
                    }
                } else {
                    getNavigation().stop();
                }
            }
            case GATHER -> {
                if (t != null && t.isAlive() && ticks < GATHER - 6) {
                    face(t.position(), 5);
                    aim = turn(aim, t.getBoundingBox().getCenter().subtract(mouth()).normalize(), 6);
                }
                gather(sl, mouth(), ticks / (float) GATHER, RED, 1.3f);
                if (ticks >= GATHER) {
                    playSound(Sounds.CERO.get(), 5, Sounds.near(0.6f));
                    go(Move.FIRE);
                }
            }
            case FIRE -> {
                if (t != null && t.isAlive()) {
                    aim = turn(aim, t.getBoundingBox().getCenter().subtract(mouth()).normalize(), 1.15);
                    face(position().add(aim), 1.5f);
                }
                beam(sl, mouth(), aim, REACH, 0.95f, RED, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f);
                if (ticks >= FIRE) {
                    ceroRest = 150 + random.nextInt(60);
                    playSound(SoundEvents.RAVAGER_STUNNED, 3, 0.5f);
                    go(Move.SPENT);
                }
            }
            case SPENT -> {
                if (ticks >= SPENT) {
                    go(Move.WALK);
                }
            }
            case STAMP -> {
                if (t != null && ticks < STAMP_HIT - 6) {
                    face(t.position(), 6);
                }
                if (ticks == STAMP_HIT) {
                    dust(sl, position(), 90, 4.6);
                    playSound(Sounds.BLAST.get(), 2, Sounds.near(0.5f));
                    near(position(), 5).stream().filter(e -> e.onGround() || e.getY() - getY() < 1.2).forEach(e -> strike(e, 1, 0.8, 0.6));
                }
                if (ticks >= STAMP) {
                    stampRest = 50;
                    go(Move.WALK);
                }
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || super.isInvulnerableTo(s);
    }

    @Override
    protected float getStandingEyeHeight(Pose p, EntityDimensions d) {
        return 9.6f;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (weak != null) {
            weak.discard();
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.45f;
    }

    @Override
    protected float getSoundVolume() {
        return 2.5f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sounds.GIANT_VOICE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return Sounds.HOLLOW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Sounds.GIANT_VOICE.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.WARDEN_STEP, 2.4f, 0.55f);
    }
}
