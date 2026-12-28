package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.palace.Palace;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What's left of somebody who gave the voice what it asked for. Hit one hard and it comes apart into two smaller ones, so it pays to be gentle. */
public final class Murmur extends Fighter {
    public enum Move { DRIFT, CLAW, WAIL, RUSH, FORMING }

    public static final int CLAW_HIT = 9, CLAW = 22, WAIL_HIT = 26, WAIL = 44, RUSH_GO = 12, RUSH_END = 24, RUSH = 36, FORMING = 20;
    /** A single blow worth this much of its health splits it. */
    public static final float HARD = 0.3f;
    private static final float[] SCALE = {0, 0.82f, 1.08f, 1.5f}, HEALTH = {0, 85, 160, 280}, HURT = {0, 16, 20, 25};
    private static final int PALE = 0xFFE2A8;
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(Murmur.class, EntityDataSerializers.INT);

    private int clawRest = 10, wailRest = 60, rushRest = 40, post = -1;
    private Vec3 home;
    private float homeYaw;
    private boolean struck;
    /** The trial that called it, so its halves are counted too. */
    private List<Mob> kin;

    public Murmur(EntityType<? extends Murmur> type, Level level) {
        super(type, level);
        xpReward = 45;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH[2]).add(Attributes.ATTACK_DAMAGE, HURT[2]).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.FOLLOW_RANGE, 30).add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.ARMOR, 10);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16));
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SIZE, 2);
    }

    public int size() {
        return Math.max(1, Math.min(3, entityData.get(SIZE)));
    }

    public float big() {
        return SCALE[size()];
    }

    /** 1, 2 or 3. Also fills its health. */
    public void size(int n) {
        entityData.set(SIZE, n);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[size()]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(HURT[size()]);
        setHealth(getMaxHealth());
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose p) {
        return super.getDimensions(p).scale(big());
    }

    public void station(int id, Vec3 at, float yaw) {
        post = id;
        home = at;
        homeYaw = yaw;
        moveTo(at.x, at.y, at.z, yaw, 0);
        yBodyRot = yHeadRot = yaw;
    }

    public void called(List<Mob> by) {
        kin = by;
    }

    public int post() {
        return post;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    public void form() {
        go(Move.FORMING);
    }

    @Override
    protected AABB mask() { // the mouth
        Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.36 * big())).add(0, 1.48 * big(), 0);
        return new AABB(c, c).inflate(0.24 * big());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        clawRest--;
        wailRest--;
        rushRest--;
        switch (state()) {
            case DRIFT -> drift(t);
            case CLAW -> {
                if (t != null && ticks < CLAW_HIT) {
                    face(t.position(), 16);
                    getNavigation().moveTo(t, 1.1);
                }
                if (ticks == CLAW_HIT) {
                    getNavigation().stop();
                    playSound(Sounds.SLASH.get(), 1, Sounds.near(1.3f));
                    near(position().add(forward().scale(1.3 * big())), 1.5 * big()).forEach(e -> strike(e, 1, 0.4, 0.1));
                }
                if (ticks >= CLAW) {
                    clawRest = 14;
                    go(Move.DRIFT);
                }
            }
            case WAIL -> {
                getNavigation().stop();
                if (ticks == 1) {
                    Conjured.make(sl, Conjured.Kind.MARK, position(), 0, null, WAIL_HIT, 3.4f * big(), null).painted(PALE, 0xFFFFFF, 0);
                    playSound(SoundEvents.GHAST_WARN, 0.8f, 1.5f / big());
                }
                if (ticks < WAIL_HIT) {
                    gather(sl, position().add(0, 1.5 * big(), 0), ticks / (float) WAIL_HIT, PALE, 0.4f * big());
                }
                if (ticks == WAIL_HIT) {
                    playSound(SoundEvents.GHAST_SCREAM, 1, 1.4f / big());
                    Conjured.make(sl, Conjured.Kind.RIPPLE, position().add(0, 0.1, 0), 0, null, 12, 3.6f * big(), null).painted(PALE, 0xFFFFFF, 1);
                    near(position(), 3.4 * big()).forEach(e -> {
                        if (strike(e, 1.1f, 1, 0.3)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), this);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0), this);
                        }
                    });
                }
                if (ticks >= WAIL) {
                    wailRest = 150 + random.nextInt(60);
                    go(Move.DRIFT);
                }
            }
            case RUSH -> {
                getNavigation().stop();
                if (t != null && ticks < RUSH_GO) {
                    face(t.position(), 20);
                }
                if (ticks == RUSH_GO) {
                    struck = false;
                    playSound(Sounds.GALE.get(), 1.4f, Sounds.near(0.9f));
                }
                if (ticks >= RUSH_GO && ticks < RUSH_END) {
                    Vec3 f = forward().scale(0.72);
                    setDeltaMovement(f.x, Math.min(0.05, getDeltaMovement().y), f.z);
                    sl.sendParticles(Spark.glow(PALE, 1.4f), getX(), getY() + 1, getZ(), 2, 0.3, 0.5, 0.3, 0.01);
                    if (!struck) {
                        for (LivingEntity e : near(position().add(forward().scale(0.6)), 1.1 * big())) {
                            struck |= strike(e, 1.2f, 0.9, 0.3);
                        }
                    }
                }
                if (ticks >= RUSH) {
                    rushRest = 90 + random.nextInt(50);
                    go(Move.DRIFT);
                }
            }
            case FORMING -> {
                getNavigation().stop();
                if (ticks >= FORMING) {
                    go(Move.DRIFT);
                }
            }
        }
    }

    private void drift(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            if (home != null && tickCount % 20 == 0) {
                if (distanceToSqr(home) > 2.2) {
                    getNavigation().moveTo(home.x, home.y, home.z, 0.7);
                } else {
                    getNavigation().stop();
                    setYRot(homeYaw);
                    yBodyRot = homeYaw;
                }
            }
            return;
        }
        if (home != null && distanceToSqr(home) > 40 * 40) {
            setTarget(null);
            return;
        }
        double far = horizontal(t), up = Math.abs(t.getY() - getY());
        getLookControl().setLookAt(t, 30, 30);
        boolean sees = getSensing().hasLineOfSight(t);
        if (sees && far < 3 * big() && up < 2.5 && wailRest <= 0) {
            go(Move.WAIL);
        } else if (sees && far < 1.9 * big() + 0.4 && up < 2 && clawRest <= 0) {
            go(Move.CLAW);
        } else if (sees && far > 4 && far < 10 && up < 1.5 && rushRest <= 0 && floorAhead(far)) {
            go(Move.RUSH);
        } else if (tickCount % 5 == 0) {
            getNavigation().moveTo(t, 1.05);
        }
    }

    /** It won't throw itself off the edge after you. */
    private boolean floorAhead(double far) {
        for (double d = 1; d < Math.min(9, far + 3); d++) {
            BlockPos p = BlockPos.containing(position().add(forward().scale(d)));
            if (!level().getBlockState(p.below()).blocksMotion() && !level().getBlockState(p.below(2)).blocksMotion()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void actuallyHurt(DamageSource s, float amount) {
        float was = getHealth();
        super.actuallyHurt(s, amount);
        if (level() instanceof ServerLevel sl && size() > 1 && was - Math.max(0, getHealth()) >= Math.min(was, getMaxHealth() * HARD) && was - getHealth() >= getMaxHealth() * 0.12f && !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD) && !isRemoved()) {
            split(sl);
        }
    }

    private void split(ServerLevel sl) {
        playSound(SoundEvents.WOOL_BREAK, 2, 0.6f);
        playSound(SoundEvents.VEX_DEATH, 1.2f, 0.7f);
        sl.sendParticles(Spark.glow(PALE, 2.4f), getX(), getY() + 1.4 * big(), getZ(), 26, 0.5, 0.9, 0.5, 0.1);
        Vec3 side = forward().yRot(1.57f);
        for (int k = -1; k <= 1; k += 2) {
            Murmur m = ModEntities.MURMUR.get().create(sl);
            if (m == null) {
                continue;
            }
            Vec3 at = position().add(side.scale(0.7 * k));
            m.moveTo(at.x, at.y, at.z, getYRot(), 0);
            m.size(size() - 1);
            if (!sl.noCollision(m)) {
                m.moveTo(getX(), getY(), getZ(), getYRot(), 0);
            }
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            m.setDeltaMovement(side.x * 0.35 * k, 0.3, side.z * 0.35 * k);
            m.kin = kin;
            m.home = home;
            m.homeYaw = homeYaw;
            m.form();
            m.setTarget(getTarget());
            m.invulnerableTime = 12;
            sl.addFreshEntity(m);
            if (kin != null) {
                kin.add(m);
            }
        }
        Palace.fell(sl, post);
        setHealth(1); // the halves carry on; this one is only gone, and leaves nothing behind
        discard();
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level() instanceof ServerLevel sl) {
            Palace.fell(sl, post);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return kin == null && super.shouldBeSaved();
    }

    @Override
    public boolean causeFallDamage(float far, float by, DamageSource s) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("post", post);
        t.putInt("size", size());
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
        if (t.contains("size")) {
            entityData.set(SIZE, t.getInt("size"));
            refreshDimensions();
        }
        if (t.contains("homeX")) {
            home = new Vec3(t.getDouble("homeX"), t.getDouble("homeY"), t.getDouble("homeZ"));
            homeYaw = t.getFloat("homeYaw");
        }
    }

    @Override
    public float getVoicePitch() {
        return 1.5f / big();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.WOOL_STEP, 0.2f, 1.4f);
    }
}
