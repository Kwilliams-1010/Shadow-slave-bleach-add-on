package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.fx.Spark;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A soldier of the Court of Zero: a Hollow whose mask broke halfway through the count. It keeps its post, and fights with a long glaive. */
public final class Countsworn extends Fighter {
    public enum Move { GUARD, SWEEP, THRUST, GATHER, FIRE, PARRY }

    public static final int SWEEP_HIT = 12, SWEEP = 28, THRUST_HIT = 13, THRUST = 34, GATHER = 18, FIRE = 9, PARRY = 10;
    /** How often it catches a blow on the shaft while it isn't busy, and how much gets through. */
    static final float CATCHES = 0.35f, THROUGH = 0.25f;
    private static final int GOLD = 0xFFCE70;

    private int sweepRest = 14, thrustRest = 30, fireRest = 8, parryRest, post = -1;
    private Vec3 home, aim = new Vec3(0, 0, 1);
    private float homeYaw;

    public Countsworn(EntityType<? extends Countsworn> type, Level level) {
        super(type, level);
        xpReward = 45;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 170).add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.ARMOR, 11);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 14));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targets();
    }

    /** Gives it a place to stand. */
    public void station(int id, Vec3 at, float yaw) {
        post = id;
        home = at;
        homeYaw = yaw;
        moveTo(at.x, at.y, at.z, yaw, 0);
        yBodyRot = yHeadRot = yaw;
    }

    public int post() {
        return post;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** Nearly out of numbers, it stops being careful. */
    private boolean hurried() {
        return getHealth() < getMaxHealth() * 0.35f;
    }

    private Vec3 palm() {
        return position().add(forward().scale(1.0)).add(new Vec3(-forward().z, 0, forward().x).scale(-0.4)).add(0, 1.6, 0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        sweepRest--;
        thrustRest--;
        fireRest--;
        parryRest--;
        switch (state()) {
            case GUARD -> guard(t);
            case SWEEP -> {
                if (t != null && ticks < SWEEP_HIT - 3) {
                    face(t.position(), 14);
                }
                if (ticks == SWEEP_HIT) { // all the way round the front
                    playSound(Sounds.SLASH_HEAVY.get(), 1.6f, Sounds.near(0.6f));
                    Vec3 f = forward();
                    near(position(), 4).stream().filter(e -> e.position().subtract(position()).multiply(1, 0, 1).normalize().dot(f) > -0.25 && Math.abs(e.getY() - getY()) < 2.6).forEach(e -> strike(e, 0.85f, 0.6, 0.15));
                    for (int i = -6; i <= 6; i++) {
                        Vec3 p = position().add(f.yRot(i * 0.22f).scale(3.4)).add(0, 1.2, 0);
                        sl.sendParticles(Spark.glow(GOLD, 1.3f), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                    }
                }
                if (ticks >= SWEEP) {
                    sweepRest = hurried() ? 16 : 32;
                    go(Move.GUARD);
                }
            }
            case THRUST -> {
                if (t != null && ticks < THRUST_HIT - 4) {
                    face(t.position(), 12);
                }
                if (ticks == THRUST_HIT - 2) {
                    Vec3 f = forward().scale(0.95);
                    setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                }
                if (ticks == THRUST_HIT) {
                    playSound(Sounds.WAVE.get(), 1.2f, Sounds.near(1.3f));
                    Vec3 f = forward(), from = position().add(0, 1.3, 0);
                    java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
                    for (double k = 1; k <= 4.6; k += 0.9) {
                        near(position().add(f.scale(k)), 0.6).stream().filter(e -> Math.abs(e.getY() - getY()) < 2.4).forEach(hit::add);
                        Vec3 p = from.add(f.scale(k + 0.4));
                        sl.sendParticles(Spark.glow(GOLD, 1.1f), p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0.01);
                    }
                    hit.forEach(e -> strike(e, 1.25f, 0.9, 0.1));
                }
                if (ticks >= THRUST) { // the long recovery is when to hit back
                    thrustRest = hurried() ? 50 : 85;
                    go(Move.GUARD);
                }
            }
            case GATHER -> {
                if (t != null) {
                    face(t.position(), 12);
                    aim = t.getBoundingBox().getCenter().subtract(palm()).normalize();
                }
                gather(sl, palm(), ticks / (float) GATHER, GOLD, 0.5f);
                if (ticks >= GATHER) {
                    playSound(Sounds.FIRE.get(), 1.6f, Sounds.near(0.8f));
                    go(Move.FIRE);
                }
            }
            case FIRE -> {
                beam(sl, palm(), aim, 18, 0.28f, GOLD, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f);
                if (ticks >= FIRE) {
                    fireRest = 130 + random.nextInt(60);
                    go(Move.GUARD);
                }
            }
            case PARRY -> {
                if (ticks >= PARRY) {
                    sweepRest = Math.min(sweepRest, 2); // and answers
                    go(Move.GUARD);
                }
            }
        }
    }

    private void guard(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            if (home != null && tickCount % 20 == 0) {
                if (distanceToSqr(home) > 2.2) {
                    getNavigation().moveTo(home.x, home.y, home.z, 0.75);
                } else {
                    getNavigation().stop();
                    setYRot(homeYaw);
                    yBodyRot = homeYaw;
                }
            }
            return;
        }
        if (home != null && distanceToSqr(home) > 46 * 46) { // it won't be led away for ever
            setTarget(null);
            return;
        }
        double far = horizontal(t);
        getLookControl().setLookAt(t, 30, 30);
        boolean sees = getSensing().hasLineOfSight(t);
        if (sees && far < 3.7 && sweepRest <= 0) {
            getNavigation().stop();
            go(Move.SWEEP);
        } else if (sees && far > 2.6 && far < 5.6 && thrustRest <= 0) {
            getNavigation().stop();
            go(Move.THRUST);
        } else if (sees && far > 7 && far < 17 && fireRest <= 0) {
            getNavigation().stop();
            playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1, 1.3f);
            go(Move.GATHER);
        } else if (far > 3.2) {
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(t, hurried() ? 1.3 : 1.05);
            }
        } else {
            getNavigation().stop();
            face(t.position(), 10);
        }
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (level() instanceof ServerLevel sl && isAlive() && !isNoAi() && state() == Move.GUARD && parryRest <= 0 && s.getDirectEntity() instanceof LivingEntity by && by == s.getEntity() && by.position().subtract(position()).dot(forward()) > 0 && random.nextFloat() < CATCHES) {
            parryRest = 40;
            Vec3 p = position().add(forward().scale(0.9)).add(0, 1.5, 0);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, p.x, p.y, p.z, 12, 0.2, 0.3, 0.2, 0.25);
            playSound(Sounds.CLASH.get(), 1.2f, Sounds.near(1.2f));
            go(Move.PARRY);
            return super.hurt(s, amount * THROUGH);
        }
        return super.hurt(s, amount);
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level() instanceof ServerLevel sl) {
            CourtOfZero.fell(sl, post);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("post", post);
        if (home != null) {
            t.putDouble("homeX", home.x);
            t.putDouble("homeY", home.y);
            t.putDouble("homeZ", home.z);
            t.putFloat("homeYaw", homeYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        post = t.contains("post") ? t.getInt("post") : -1;
        if (t.contains("homeX")) {
            home = new Vec3(t.getDouble("homeX"), t.getDouble("homeY"), t.getDouble("homeZ"));
            homeYaw = t.getFloat("homeYaw");
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.8f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() == null ? null : SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.ARMOR_EQUIP_IRON, 0.18f, 0.9f);
    }
}
