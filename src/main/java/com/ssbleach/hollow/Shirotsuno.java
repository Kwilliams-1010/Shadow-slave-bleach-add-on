package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.realm.Realms;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The king of the forest: the first Hollow whose count reached zero. */
public final class Shirotsuno extends Fighter {
    public enum Move { HUNT, CLAWS, PAW, CHARGE, DAZED, REAR, SPLIT, GATHER, FIRE, DYING }

    public static final int CLAW_ONE = 10, CLAW_TWO = 20, CLAWS = 32, PAW = 26, CHARGE = 44, DAZED = 56, REAR_HIT = 22, REAR = 40, SPLIT = 44, GATHER = 28, FIRE = 40, DYING = 60;
    /** Dazed, everything hurts it this much more. */
    static final float DAZED_BONUS = 1.35f;
    private static final int RED = 0xFF4A38, LINES = 8;

    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(Shirotsuno.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.shirotsuno"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>(), trampled = new HashSet<>();
    private int clawRest = 20, chargeRest = 15, springing, rearRest = 120, ceroRest = 80, alone;
    private Vec3 aim = new Vec3(0, 0, 1);

    public Shirotsuno(EntityType<? extends Shirotsuno> type, Level level) {
        super(type, level);
        xpReward = 260;
        setMaxUpStep(1.6f);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 560).add(Attributes.ATTACK_DAMAGE, 23).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 9);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ANGRY, false);
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** True once its hide has split. */
    public boolean isAngry() {
        return entityData.get(ANGRY);
    }

    private Vec3 brow() {
        return position().add(forward().scale(3.1)).add(0, 4.3, 0);
    }

    @Override
    protected AABB mask() {
        boolean low = state() == Move.DAZED || state() == Move.PAW || state() == Move.CHARGE;
        Vec3 c = position().add(forward().scale(low ? 2.9 : 2.5)).add(0, low ? 1.9 : 3.6, 0);
        return new AABB(c, c).inflate(0.9);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity t = getTarget();
        clawRest--;
        chargeRest--;
        rearRest--;
        ceroRest--;
        if (!isAngry() && getHealth() < getMaxHealth() * 0.5f && state() != Move.SPLIT) {
            entityData.set(ANGRY, true);
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            playSound(Sounds.HOLLOW_ROAR.get(), 5, Sounds.near(1.2f));
            fighters.stream().map(sl::getPlayerByUUID).filter(java.util.Objects::nonNull).forEach(p -> p.displayClientMessage(Component.translatable("entity.ssbleach.shirotsuno.second"), true));
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.38);
            go(Move.SPLIT);
            return;
        }
        // Nobody left to fight: it goes back between the trees, and comes again when it's called.
        alone = t == null || !t.isAlive() || horizontal(t) > 90 ? alone + 1 : 0;
        if (alone > 600) {
            discard();
            return;
        }
        switch (state()) {
            case HUNT -> hunt(t);
            case CLAWS -> {
                if (t != null && ticks < CLAW_TWO) {
                    face(t.position(), 12);
                }
                if (ticks == CLAW_ONE || ticks == CLAW_TWO) {
                    playSound(Sounds.SLASH_HEAVY.get(), 2, Sounds.near(0.5f));
                    near(position().add(forward().scale(2.6)), 2.6).forEach(e -> strike(e, 0.9f, 0.6, 0.2));
                    Vec3 at = position().add(forward().scale(3.2)), side = new Vec3(-forward().z, 0, forward().x).scale(ticks == CLAW_ONE ? 1 : -1);
                    for (int i = -4; i <= 4; i++) {
                        Vec3 p = at.add(side.scale(i * 0.5)).add(0, 1.4 - i * 0.16, 0);
                        sl.sendParticles(Spark.glow(isAngry() ? RED : 0xF4F0EA, 2), p.x, p.y, p.z, 2, 0.1, 0.25, 0.1, 0.01);
                    }
                }
                if (ticks >= CLAWS) {
                    clawRest = isAngry() ? 14 : 28;
                    go(Move.HUNT);
                }
            }
            case PAW -> {
                if (t != null && ticks < PAW - 5) {
                    face(t.position(), 9);
                }
                if (ticks % 8 == 4) {
                    dust(sl, position().add(forward().scale(2)), 24, 0.6);
                    playSound(SoundEvents.RAVAGER_STEP, 2, 0.6f);
                }
                if (ticks >= PAW) {
                    aim = forward();
                    trampled.clear();
                    playSound(Sounds.HOLLOW_ROAR.get(), 3, Sounds.near(1.1f));
                    go(Move.CHARGE);
                }
            }
            case CHARGE -> charge(sl);
            case DAZED -> {
                if (ticks % 6 == 0) {
                    Vec3 m = mask().getCenter();
                    sl.sendParticles(ParticleTypes.CRIT, m.x, m.y + 1, m.z, 4, 0.6, 0.2, 0.6, 0.05);
                }
                if (ticks >= DAZED) {
                    go(Move.HUNT);
                }
            }
            case REAR -> {
                if (ticks == REAR_HIT) {
                    stamp(sl, 0);
                } else if (ticks == REAR_HIT + 12 && isAngry()) {
                    stamp(sl, Math.PI / LINES); // the gaps this time
                }
                if (ticks >= REAR) {
                    rearRest = isAngry() ? 130 : 190;
                    go(Move.HUNT);
                }
            }
            case SPLIT -> {
                if (ticks % 3 == 0) {
                    sl.sendParticles(Spark.glow(RED, 3), getX(), getY() + 2.4, getZ(), 12, 1.4, 1.2, 1.4, 0.06);
                }
                if (ticks == 16) {
                    near(position(), 6).forEach(e -> strike(e, 0.3f, 1.5, 0.5));
                }
                if (ticks >= SPLIT) {
                    ceroRest = 0;
                    go(Move.HUNT);
                }
            }
            case GATHER -> {
                if (t != null && ticks < GATHER - 5) {
                    face(t.position(), 8);
                    aim = turn(aim, t.getBoundingBox().getCenter().subtract(brow()).normalize(), 12);
                }
                gather(sl, brow(), ticks / (float) GATHER, RED, 1);
                if (ticks >= GATHER) {
                    playSound(Sounds.CERO.get(), 4, Sounds.near(0.9f));
                    go(Move.FIRE);
                }
            }
            case FIRE -> {
                if (t != null) {
                    aim = turn(aim, t.getBoundingBox().getCenter().subtract(brow()).normalize(), 1.7);
                    face(position().add(aim), 2);
                }
                beam(sl, brow(), aim, 40, 0.7f, RED, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.55f);
                if (ticks >= FIRE) {
                    ceroRest = 170;
                    go(Move.HUNT);
                }
            }
            default -> { }
        }
    }

    private void hunt(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            getNavigation().stop();
            return;
        }
        double far = horizontal(t);
        getLookControl().setLookAt(t, 20, 20);
        if (--springing > 0) {
            face(t.position(), 20);
            return;
        }
        if (chargeRest < -30 && far < 6 && onGround()) {
            springBack(t, 1.5);
            playSound(SoundEvents.RAVAGER_STEP, 2, 0.7f);
            springing = 14;
            chargeRest = 0;
            return;
        }
        boolean sees = getSensing().hasLineOfSight(t);
        if (rearRest <= 0 && far < 12) {
            getNavigation().stop();
            playSound(Sounds.HOLLOW_ROAR.get(), 3, Sounds.near(0.7f));
            go(Move.REAR);
        } else if (far < 4.6 && clawRest <= 0) {
            getNavigation().stop();
            go(Move.CLAWS);
        } else if (isAngry() && ceroRest <= 0 && far > 7 && far < 36 && sees) {
            getNavigation().stop();
            aim = t.getBoundingBox().getCenter().subtract(brow()).normalize();
            playSound(Sounds.CERO_CHARGE.get(), 4, Sounds.near(1));
            go(Move.GATHER);
        } else if (chargeRest <= 0 && far > 6 && far < 24 && sees && Math.abs(t.getY() - getY()) < 3) {
            getNavigation().stop();
            go(Move.PAW);
        } else if (far > 3.6) {
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(t, 1.15);
            }
        } else {
            getNavigation().stop();
            face(t.position(), 8);
        }
    }

    private void charge(ServerLevel sl) {
        setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        yBodyRot = yHeadRot = getYRot();
        double speed = isAngry() ? 1.05 : 0.86;
        setDeltaMovement(aim.x * speed, getDeltaMovement().y, aim.z * speed);
        dust(sl, position(), 6, 1);
        near(position().add(forward().scale(1.6)), 1.7).forEach(e -> {
            if (trampled.add(e.getUUID())) {
                strike(e, 1.5f, 1.3, 0.55);
            }
        });
        if (ticks > 2 && horizontalCollision) {
            setDeltaMovement(Vec3.ZERO);
            dust(sl, position().add(forward().scale(2)), 60, 1.8);
            playSound(Sounds.BLAST.get(), 2.4f, Sounds.near(0.7f));
            playSound(SoundEvents.RAVAGER_STUNNED, 3, 0.7f);
            chargeRest = 120;
            go(Move.DAZED);
        } else if (ticks >= CHARGE) {
            chargeRest = isAngry() ? 90 : 150;
            go(Move.HUNT);
        }
    }

    /** Antlers burst out of the ground in lines, one after another, away from it. */
    private void stamp(ServerLevel sl, double turn) {
        dust(sl, position(), 70, 3);
        playSound(Sounds.BLAST.get(), 2.6f, Sounds.near(0.6f));
        near(position(), 3.6).forEach(e -> strike(e, 1, 0.9, 0.5));
        Vec3 mid = position();
        double base = Math.toRadians(getYRot()) + turn;
        Set<UUID> hit = new HashSet<>();
        for (int line = 0; line < LINES; line++) {
            double a = base + line * Math.PI * 2 / LINES;
            for (int i = 0; i < 7; i++) {
                double far = 4 + i * 2.1;
                Vec3 at = ground(sl, mid.x - Math.sin(a) * far, mid.y, mid.z + Math.cos(a) * far);
                if (at == null) {
                    break; // a trunk or a wall ends the line
                }
                int wait = 2 + i * 2;
                Conjured.make(sl, Conjured.Kind.ANTLER, at, random.nextFloat() * 360, this, wait + 26, 0.85f + random.nextFloat() * 0.4f, k -> {
                    if (k.tickCount == wait) {
                        dust(sl, k.position(), 6, 0.6);
                        sl.playSound(null, k.blockPosition(), Sounds.MASK_CRACK.get(), getSoundSource(), 1.4f, Sounds.near(0.6f + random.nextFloat() * 0.3f));
                        near(k.position(), 1.0).forEach(e -> {
                            if (hit.add(e.getUUID())) {
                                strike(e, 1, 0.1, 0.75);
                            }
                        });
                    }
                    return !isRemoved();
                }).painted(wait, 0, 0);
            }
        }
    }

    private static Vec3 ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int h = (int) Math.floor(y) + 2; h >= y - 3; h--) {
            if (!level.getBlockState(p.set(Math.floor(x), h, Math.floor(z))).getCollisionShape(level, p).isEmpty()) {
                return level.getBlockState(p.set(Math.floor(x), h + 1, Math.floor(z))).getCollisionShape(level, p).isEmpty() ? new Vec3(x, h + 1, z) : null;
            }
        }
        return null;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hurt = super.hurt(s, Might.felt(this, s, Might.SHIROTSUNO) * (state() == Move.DAZED ? amount * DAZED_BONUS : state() == Move.SPLIT ? amount * 0.4f : amount));
        if (hurt && s.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
        return hurt;
    }

    @Override
    public ServerBossEvent bossBar() {
        return bar;
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        go(Move.DYING);
        for (UUID id : fighters) {
            // Everyone who fought gets the blade.
            if (sl.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, MenosForest.BLADE, 1);
                Realms.mark(p, "king");
                p.sendSystemMessage(Component.translatable("entity.ssbleach.shirotsuno.beaten"));
                try {
                    var id2 = SsBleach.id("shirotsuno/zero");
                    LoreBooks.Book b = LoreBooks.get(id2);
                    if (b != null && !LoreBooks.hasSeen(p, id2)) {
                        ItemStack book = LoreBooks.stack(b);
                        if (!p.getInventory().add(book)) {
                            p.drop(book, false);
                        }
                    }
                } catch (LinkageError changed) {
                    SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from Shirotsuno", changed);
                }
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(Spark.glow(deathTime < 30 ? RED : 0xF4F0EA, 2.6f), getX(), getY() + 1.6, getZ(), 8, 1.5, 1, 1.5, 0.04);
            if (deathTime >= DYING) {
                sl.sendParticles(Spark.glow(0xF4F0EA, 3.4f), getX(), getY() + 1.6, getZ(), 90, 1.8, 1.2, 1.8, 0.1);
                sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 60, 1.6, 1, 1.6, 0.08);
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
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 0.7f;
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return Sounds.HOLLOW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Sounds.HOLLOW_ROAR.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.RAVAGER_STEP, 0.7f, 0.8f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("angry", isAngry());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(ANGRY, t.getBoolean("angry"));
    }
}
