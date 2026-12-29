package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Small, quick and clever. It lets its pack go first, steps out of the way of swords, and throws light from a distance. */
public final class Adjuchas extends Fighter {
    public enum Move { HUNT, SLASH, BOLT, DODGE }

    public static final int SLASH_ONE = 9, SLASH_TWO = 18, SLASH = 30, BOLT_THROW = 16, BOLT = 26, DODGE = 9;
    /** How often it steps aside while it has a pack to hide behind, and once it's alone. */
    static final float WITH_PACK = 0.6f, ALONE = 0.25f;
    private static final int GREEN = 0x5CFFA0;

    private int slashRest = 20, boltRest = 12, springing, dodgeRest;

    public Adjuchas(EntityType<? extends Adjuchas> type, Level level) {
        super(type, level);
        xpReward = 35;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 150).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.ARMOR, 8);
    }

    @Override
    public int wildness() {
        return 3;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.55) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }
        });
        goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));
        targets();
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor w, DifficultyInstance d, MobSpawnType why, @Nullable SpawnGroupData g, @Nullable CompoundTag tag) {
        if (why == MobSpawnType.NATURAL || why == MobSpawnType.SPAWN_EGG) {
            for (int i = 0; i < 2; i++) {
                Hollow h = ModEntities.LESSER_HOLLOW.get().create(w.getLevel());
                if (h != null) {
                    h.moveTo(getX() + (i == 0 ? 1.6 : -1.6), getY(), getZ() + random.nextDouble() - 0.5, getYRot(), 0);
                    if (w.noCollision(h)) {
                        h.finalizeSpawn(w, d, MobSpawnType.MOB_SUMMONED, null, null);
                        w.addFreshEntity(h);
                    }
                }
            }
        }
        return super.finalizeSpawn(w, d, why, g, tag);
    }

    private boolean hasPack() {
        return !level().getEntitiesOfClass(Hollow.class, getBoundingBox().inflate(18), h -> h.getType() == ModEntities.LESSER_HOLLOW.get() && h.isAlive()).isEmpty();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        slashRest--;
        boltRest--;
        dodgeRest--;
        switch (state()) {
            case HUNT -> {
                if (t == null || !t.isAlive()) {
                    return;
                }
                double far = horizontal(t);
                getLookControl().setLookAt(t, 30, 30);
                boolean sees = getSensing().hasLineOfSight(t);
                if (--springing > 0) {
                    face(t.position(), 20);
                    return;
                }
                if (boltRest < -40 && far < 5 && onGround()) {
                    springBack(t, 1.35);
                    playSound(Sounds.GALE.get(), 1.2f, Sounds.near(1.5f));
                    springing = 11;
                    boltRest = 0;
                    return;
                }
                if (far < 3.4 && slashRest <= 0 && sees) {
                    getNavigation().stop();
                    go(Move.SLASH);
                } else if (far > 6 && far < 26 && boltRest <= 0 && sees) {
                    getNavigation().stop();
                    playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.2f, 1.6f);
                    go(Move.BOLT);
                } else if (tickCount % 5 == 0) {
                    // While its pack is busy with someone, it hangs back.
                    if (far < 7 && slashRest > 10 && hasPack()) {
                        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1).normalize().yRot((getId() & 1) == 0 ? 1.1f : -1.1f), to = position().add(away.scale(5));
                        getNavigation().moveTo(to.x, to.y, to.z, 1.1);
                    } else {
                        getNavigation().moveTo(t, 1.2);
                    }
                }
            }
            case SLASH -> {
                if (t != null && ticks < SLASH_TWO) {
                    face(t.position(), 14);
                }
                if (ticks == SLASH_ONE - 4 || ticks == SLASH_TWO - 4) {
                    Vec3 f = forward().scale(0.42);
                    setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                }
                if (ticks == SLASH_ONE || ticks == SLASH_TWO) {
                    playSound(Sounds.SLASH_HEAVY.get(), 1.2f, Sounds.near(0.7f));
                    Vec3 at = position().add(forward().scale(1.7));
                    near(at, 1.9).forEach(e -> strike(e, ticks == SLASH_ONE ? 0.8f : 1, 0.35, 0.12));
                }
                if (ticks >= SLASH) {
                    slashRest = 34 + random.nextInt(16);
                    go(Move.HUNT);
                }
            }
            case BOLT -> {
                Vec3 hand = position().add(forward().scale(1)).add(0, 2.4, 0);
                if (t != null && ticks < BOLT_THROW) {
                    face(t.position(), 14);
                    gather(sl, hand, ticks / (float) BOLT_THROW, GREEN, 0.5f);
                }
                if (ticks == BOLT_THROW && t != null) {
                    bolt(sl, hand, t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(5, 0, 5)).subtract(hand).normalize());
                }
                if (ticks >= BOLT) {
                    boltRest = 80 + random.nextInt(50);
                    go(Move.HUNT);
                }
            }
            case DODGE -> {
                if (ticks >= DODGE) {
                    slashRest = Math.min(slashRest, 4); // and straight back in
                    go(Move.HUNT);
                }
            }
        }
    }

    private void bolt(ServerLevel sl, Vec3 from, Vec3 dir) {
        playSound(Sounds.FIRE.get(), 1.4f, Sounds.near(1.3f));
        Conjured.make(sl, Conjured.Kind.ORB, from, 0, this, 60, 0.5f, k -> {
            Vec3 at = k.position(), to = at.add(dir.scale(1.15));
            HitResult wall = sl.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, k));
            boolean hit = wall.getType() != HitResult.Type.MISS || !near(to, 0.7).isEmpty() && near(to, 0.7).stream().anyMatch(e -> e.getBoundingBox().inflate(0.6).contains(to));
            sl.sendParticles(Spark.glow(GREEN, 1.6f), at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.01);
            if (hit || isRemoved()) {
                Vec3 end = wall.getLocation();
                near(end, 2.2).forEach(e -> {
                    if (Math.abs(e.getBoundingBox().getCenter().y - end.y) < 3) {
                        e.hurt(cero(), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.85f);
                    }
                });
                sl.sendParticles(Spark.glow(GREEN, 3.4f), end.x, end.y, end.z, 30, 0.6, 0.6, 0.6, 0.1);
                sl.sendParticles(Spark.glow(0xFFFFFF, 2), end.x, end.y, end.z, 12, 0.3, 0.3, 0.3, 0.12);
                sl.playSound(null, end.x, end.y, end.z, Sounds.BLAST.get(), getSoundSource(), 1, Sounds.near(1.6f));
                return false;
            }
            k.setDeltaMovement(dir.scale(1.15));
            return true;
        }).painted(GREEN, 0xFFFFFF, 0);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        // It can only step aside while it isn't busy: hit it as it attacks.
        if (level() instanceof ServerLevel && isAlive() && state() == Move.HUNT && dodgeRest <= 0 && s.getDirectEntity() instanceof LivingEntity by && by == s.getEntity() && !isNoAi() && by.distanceToSqr(this) < 36 && random.nextFloat() < (hasPack() ? WITH_PACK : ALONE)) {
            sidestep(by);
            return false;
        }
        return super.hurt(s, amount);
    }

    void sidestep(LivingEntity by) {
        Vec3 way = position().subtract(by.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x).scale(random.nextBoolean() ? 1 : -1);
        getNavigation().stop();
        setDeltaMovement(side.scale(0.95).add(way.scale(0.2)).add(0, 0.16, 0));
        hasImpulse = true;
        dodgeRest = 30;
        playSound(Sounds.GALE.get(), 1.2f, Sounds.near(1.7f));
        ((ServerLevel) level()).sendParticles(Spark.glow(0x2A2436, 2.4f), getX(), getY() + 1.3, getZ(), 14, 0.3, 0.7, 0.3, 0.02);
        go(Move.DODGE);
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        swing(InteractionHand.MAIN_HAND);
        return super.doHurtTarget(e);
    }

    @Override
    public float getVoicePitch() {
        return 1.1f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sounds.HOLLOW_VOICE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return Sounds.HOLLOW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Sounds.HOLLOW_DEATH.get();
    }
}
