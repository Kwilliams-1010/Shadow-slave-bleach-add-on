package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.item.ModItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The first boss. It hides under the sand with only its light showing, and waits for someone to come and look. */
public final class GrandFisher extends Hollow {
    public enum State { BURIED, RISING, HUNTING, SWIPE, LEAP, DIGGING, UNDER, ROAR }

    /** The tick of each move when it counts. The model reads the same numbers. */
    public static final int RISE = 24, SWIPE_HIT = 13, SWIPE_ALL = 27, LEAP_JUMP = 14, DIG = 20, TUNNEL = 55, ROAR = 34;
    private static final int LURE_RANGE = 8;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(GrandFisher.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LEFT = SynchedEntityData.defineId(GrandFisher.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.grand_fisher"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    private int ticks, swipeRest = 30, leapRest = 80, digRest = 240, alone;
    private boolean called;

    public GrandFisher(EntityType<? extends GrandFisher> type, Level level) {
        super(type, level);
        xpReward = 120;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 280).add(Attributes.ATTACK_DAMAGE, 18).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_KNOCKBACK, 1);
    }

    @Override
    protected void registerGoals() {
        targets(); // it makes every other choice itself, below
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, State.BURIED.ordinal());
        entityData.define(LEFT, false);
    }

    public State state() {
        return State.values()[Math.floorMod(entityData.get(STATE), State.values().length)];
    }

    /** How long it has been doing what it's doing. */
    public int stateTicks() {
        return ticks;
    }

    public boolean swipesLeft() {
        return entityData.get(LEFT);
    }

    public boolean isHidden() {
        return state() == State.BURIED || state() == State.UNDER;
    }

    private void go(State s) {
        entityData.set(STATE, s.ordinal());
        ticks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide) {
            ticks = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (level().isClientSide && state() == State.BURIED && random.nextInt(6) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextFloat() - 0.5), getY() + 0.8, getZ() + (random.nextFloat() - 0.5), 0, 0.02, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setVisible(state() != State.BURIED);
        LivingEntity t = getTarget();
        ServerLevel sl = (ServerLevel) level();
        switch (state()) {
            case BURIED -> {
                getNavigation().stop();
                Player near = level().getNearestPlayer(getX(), getY(), getZ(), LURE_RANGE, true);
                if (near != null) {
                    setTarget(near);
                    rise(sl);
                } else if (level().getNearestPlayer(this, 128) == null && ++alone > 2400) {
                    discard(); // nobody came to look
                }
            }
            case RISING -> {
                if (ticks < 14) {
                    sand(sl, 40, 2.6, 0.35);
                }
                if (ticks >= RISE) {
                    go(State.HUNTING);
                }
            }
            case HUNTING -> hunt(sl, t);
            case SWIPE -> {
                getNavigation().stop();
                if (t != null && ticks < SWIPE_HIT - 3) {
                    face(t, 14);
                }
                if (ticks == SWIPE_HIT) {
                    playSound(Sounds.SLASH_HEAVY.get(), 2, Sounds.near(0.5f));
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    for (LivingEntity e : near(6.2)) {
                        Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
                        if (to.lengthSqr() < 6 || to.normalize().dot(look) > 0.25) {
                            strike(e, 1, 1.1, 0.25);
                        }
                    }
                }
                if (ticks >= SWIPE_ALL) {
                    swipeRest = angry() ? 14 : 26;
                    go(State.HUNTING);
                }
            }
            case LEAP -> leap(sl, t);
            case DIGGING -> {
                getNavigation().stop();
                sand(sl, 14, 2.4, 0.3);
                if (ticks % 5 == 0) {
                    playSound(SoundEvents.SAND_BREAK, 2, 0.6f);
                }
                if (ticks >= DIG) {
                    go(State.UNDER);
                }
            }
            case UNDER -> tunnel(sl, t);
            case ROAR -> {
                getNavigation().stop();
                if (ticks == 8) {
                    playSound(Sounds.HOLLOW_ROAR.get(), 4, Sounds.near(0.55f));
                    near(9).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this));
                }
                if (ticks == 18) {
                    callOthers(sl);
                }
                if (ticks >= ROAR) {
                    go(State.HUNTING);
                }
            }
        }
        if (!isHidden() && level().getNearestPlayer(this, 64) == null) {
            if (++alone > 300) {
                // Everyone is dead or gone: it mends, and goes back to waiting.
                alone = 0;
                setHealth(getMaxHealth());
                called = false;
                fighters.clear();
                go(State.BURIED);
            }
        } else if (!isHidden()) {
            alone = 0;
        }
    }

    private boolean angry() {
        return getHealth() < getMaxHealth() / 2;
    }

    private void hunt(ServerLevel sl, LivingEntity t) {
        swipeRest--;
        leapRest--;
        digRest--;
        if (angry() && !called) {
            called = true;
            go(State.ROAR);
            return;
        }
        if (t == null || !t.isAlive()) {
            getNavigation().stop();
            return;
        }
        double far = horizontal(t);
        getLookControl().setLookAt(t, 20, 20);
        if (far < 5 && swipeRest <= 0) {
            entityData.set(LEFT, !swipesLeft());
            go(State.SWIPE);
        } else if (leapRest <= 0 && far > 6 && far < 18 && onGround()) {
            go(State.LEAP);
        } else if (digRest <= 0 || far > 26 && onGround()) {
            go(State.DIGGING);
        } else if (far > 3.4) {
            getNavigation().moveTo(t, angry() ? 1.35 : 1.1);
        } else {
            getNavigation().stop();
            face(t, 8);
        }
    }

    private void leap(ServerLevel sl, LivingEntity t) {
        getNavigation().stop();
        if (ticks < LEAP_JUMP) {
            if (t != null) {
                face(t, 16);
            }
        } else if (ticks == LEAP_JUMP) {
            Vec3 way = (t != null ? t.position().subtract(position()) : Vec3.directionFromRotation(0, getYRot()).scale(8)).multiply(1, 0, 1);
            double reach = Math.min(16, way.length());
            setDeltaMovement(way.normalize().scale(reach * 0.066).add(0, 0.85, 0));
            hasImpulse = true;
            playSound(SoundEvents.RAVAGER_ATTACK, 3, 0.6f);
        } else if (ticks > LEAP_JUMP + 4 && onGround() || ticks > 70) {
            sand(sl, 120, 4, 0.5);
            playSound(Sounds.BLAST.get(), 2, Sounds.near(0.6f));
            near(5).forEach(e -> strike(e, 1.2f, 0.7, 0.55));
            leapRest = angry() ? 70 : 130;
            swipeRest = 18;
            go(State.HUNTING);
        } else {
            // Mobs lose most of their speed in the air; keep the arc it aimed for.
            setDeltaMovement(getDeltaMovement().multiply(1.09, 1, 1.09));
        }
    }

    private void tunnel(ServerLevel sl, LivingEntity t) {
        if (t == null || !t.isAlive() || horizontal(t) > 60) {
            setHealth(Math.max(getHealth(), getMaxHealth() * 0.5f));
            go(State.BURIED);
            return;
        }
        if (ticks < TUNNEL - 12) {
            // Follows a little slower than a sprint, and stops short: that pause is the chance to get out of the way.
            Vec3 way = t.position().subtract(position()).multiply(1, 0, 1);
            Vec3 next = position().add(way.length() < 0.5 ? Vec3.ZERO : way.normalize().scale(Math.min(way.length(), 0.42)));
            int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor(next.x), floor(next.z));
            if (Math.abs(ground - t.getY()) < 24) {
                setPos(next.x, ground, next.z);
            }
        }
        sand(sl, ticks < TUNNEL - 12 ? 8 : 26, ticks < TUNNEL - 12 ? 1.1 : 2.4, 0.15);
        if (ticks % 6 == 0) {
            playSound(SoundEvents.SAND_STEP, 3, 0.5f);
        }
        if (ticks >= TUNNEL) {
            digRest = angry() ? 220 : 320;
            rise(sl);
        }
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }

    private void rise(ServerLevel sl) {
        go(State.RISING);
        sand(sl, 160, 3, 0.6);
        playSound(Sounds.HOLLOW_ROAR.get(), 3, Sounds.near(0.7f));
        playSound(Sounds.BLAST.get(), 1.5f, Sounds.near(0.7f));
        near(4.4).forEach(e -> strike(e, 0.9f, 0.5, 0.8));
    }

    private void callOthers(ServerLevel sl) {
        for (int i = 0; i < 2; i++) {
            Hollow h = ModEntities.LESSER_HOLLOW.get().create(sl);
            if (h == null) {
                return;
            }
            double a = random.nextDouble() * Math.PI * 2;
            double x = getX() + Math.cos(a) * 6, z = getZ() + Math.sin(a) * 6;
            h.moveTo(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor(x), floor(z)), z, random.nextFloat() * 360, 0);
            h.finalizeSpawn(sl, sl.getCurrentDifficultyAt(h.blockPosition()), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null, null);
            h.setTarget(getTarget());
            sl.addFreshEntity(h);
            sl.sendParticles(ParticleTypes.SOUL, x, h.getY() + 0.5, z, 20, 0.5, 0.5, 0.5, 0.05);
        }
    }

    private void strike(LivingEntity e, float share, double push, double up) {
        if (e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * share)) {
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : away.normalize();
            e.push(away.x * push, up, away.z * push);
            e.hurtMarked = true;
        }
    }

    private List<LivingEntity> near(double r) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e.isAlive() && !(e instanceof Hollow) && horizontal(e) <= r + 1 && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
    }

    private double horizontal(Entity e) {
        return Math.sqrt(distanceToSqr(e.getX(), getY(), e.getZ()));
    }

    private void face(LivingEntity t, float most) {
        float want = (float) (net.minecraft.util.Mth.atan2(t.getZ() - getZ(), t.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), want, most));
        yBodyRot = yHeadRot = getYRot();
    }

    private void sand(ServerLevel sl, int count, double spread, double speed) {
        BlockState under = sl.getBlockState(getOnPos());
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? com.ssbleach.hueco.ModBlocks.PALE_SAND.get().defaultBlockState() : under), getX(), getY() + 0.2, getZ(), count, spread * 0.5, 0.2, spread * 0.5, speed);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return state() == State.UNDER && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || s.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hurt = super.hurt(s, amount * Might.felt(this, s, Might.FISHER));
        if (hurt && s.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
        if (hurt && state() == State.BURIED && level() instanceof ServerLevel sl && isAlive()) {
            if (s.getEntity() instanceof LivingEntity by) {
                setTarget(by);
            }
            rise(sl);
        }
        return hurt;
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(2.1)).add(0, 2.25, 0);
        return new AABB(c, c).inflate(0.95, 0.75, 0.95);
    }

    @Override
    public ServerBossEvent bossBar() {
        return bar;
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level() instanceof ServerLevel sl) {
            for (UUID id : fighters) {
                // Everyone who fought gets their own, so nobody has to race for it.
                if (sl.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                    ItemStack a = new ItemStack(ModItems.ASAUCHI.get());
                    if (!p.getInventory().add(a)) {
                        p.drop(a, false);
                    }
                    p.sendSystemMessage(Component.translatable("entity.ssbleach.grand_fisher.beaten"));
                }
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            sand(sl, 24, 3.4, 0.25);
            if (deathTime >= 40) {
                sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 80, 1.6, 1.2, 1.6, 0.08);
                sl.broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
        if (!isHidden()) {
            super.doPush(e);
        }
    }

    @Override
    public boolean isPickable() {
        return state() != State.UNDER && super.isPickable();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isHidden() ? null : Sounds.HOLLOW_VOICE.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.RAVAGER_STEP, 0.8f, 0.6f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("called", called);
        t.putBoolean("buried", isHidden());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        called = t.getBoolean("called");
        // Whatever it was in the middle of, it starts again from the nearest resting state.
        go(!t.contains("buried") || t.getBoolean("buried") ? State.BURIED : State.HUNTING);
    }
}
