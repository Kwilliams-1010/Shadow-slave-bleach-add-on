package com.ssbleach.kin;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Fighter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The other half of somebody. A Reaper has to beat theirs and then stop. A Hollow has to break the mask off theirs, and every crack is a crack in their own. */
public final class Within extends Fighter {
    public enum Move { RISE, STANCE, CUTS, LUNGE, HOWL, SINK, EMERGE, CRACK, KNEEL, UP, FADE }

    public static final int RISE = 50, CUT_ONE = 9, CUT_TWO = 19, CUT_THREE = 31, CUTS = 32, LONG_CUTS = 44, LUNGE_GO = 14, LUNGE = 32, HOWL_HIT = 24, HOWL = 42, SINK = 16, EMERGE_HIT = 12, EMERGE = 28, CRACK = 44, UP = 24, FADE = 50;
    public static final int CRACKS = 3;
    /** How far its howl goes, the most one blow can take off it, how little anything but the mask counts, and what each crack costs. */
    public static final float REACH = 7, MOST = 0.09f, DULL = 0.35f, PRICE = 0.25f;
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Within.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(Within.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CRACKED = SynchedEntityData.defineId(Within.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MASKED = SynchedEntityData.defineId(Within.class, EntityDataSerializers.BOOLEAN);

    private int rest = 10, lungeRest = 60, howlRest = 140, sinkRest = 200, hint;
    private float might = 8;
    private boolean struck;

    public Within(EntityType<? extends Within> type, Level level) {
        super(type, level);
        xpReward = 0;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 260).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.ARMOR, 6);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
        entityData.define(SHAPE, 0);
        entityData.define(CRACKED, 0);
        entityData.define(MASKED, false);
    }

    @Override
    protected void registerGoals() { // it only ever wants one person
    }

    /** Becomes theirs: their height, their sword, and about their strength. */
    void of(ServerPlayer p) {
        entityData.set(OWNER, Optional.of(p.getUUID()));
        boolean hollow = Kindred.of(p) == Kin.HOLLOW;
        entityData.set(SHAPE, hollow ? Kindred.stage(p) : 0);
        entityData.set(MASKED, hollow);
        setItemSlot(EquipmentSlot.MAINHAND, p.getMainHandItem().copyWithCount(1));
        double hits = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Mth.clamp(160 + hits * 8, 200, 600));
        setHealth(getMaxHealth());
        might = Mth.clamp(p.getMaxHealth() * 0.24f, 6, 24);
        setCustomName(Component.translatable("entity.ssbleach.within." + (hollow ? "hollow" : "reaper")));
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    private ServerPlayer who() {
        UUID id = owner();
        return id != null && level().getPlayerByUUID(id) instanceof ServerPlayer p ? p : null;
    }

    /** 0 for a Reaper's, otherwise which shape the Hollow has. */
    public int shape() {
        return entityData.get(SHAPE);
    }

    public boolean masked() {
        return entityData.get(MASKED);
    }

    public int cracks() {
        return entityData.get(CRACKED);
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    public boolean kneeling() {
        return state() == Move.KNEEL;
    }

    void fade() {
        go(Move.FADE);
    }

    private void say(String what) {
        ServerPlayer p = who();
        if (p != null) {
            p.sendSystemMessage(Component.translatable("within.ssbleach." + (shape() > 0 ? "hollow." : "reaper.") + what).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(0, kneeling() ? 1.15 : 1.62, 0).add(forward().scale(0.15));
        return new AABB(c, c).inflate(0.36);
    }

    // ---- it can't be killed

    private float floor() {
        return shape() == 0 || cracks() >= CRACKS - 1 ? 1 : getMaxHealth() * (CRACKS - 1 - cracks()) / CRACKS;
    }

    @Override
    public void setHealth(float h) {
        super.setHealth(level() == null || level().isClientSide || tickCount == 0 ? h : Math.max(h, floor()));
    }

    @Override
    public void kill() {
        discard();
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (level().isClientSide || s.getEntity() != who() || s.getEntity() == null) {
            return false;
        }
        Move m = state();
        if (m == Move.KNEEL && shape() == 0) { // it had stopped
            say("struck");
            playSound(Sounds.HOLLOW_ROAR.get(), 1, Sounds.near(1.3f));
            go(Move.UP);
            setHealth(getMaxHealth() * 0.35f);
            return false;
        }
        if (m == Move.RISE || m == Move.CRACK || m == Move.KNEEL || m == Move.UP || m == Move.FADE || m == Move.SINK && ticks > 4 || m == Move.EMERGE && ticks < 3) {
            return false;
        }
        boolean on = hitsMask(s);
        float a = Math.min(amount, getMaxHealth() * MOST / (on ? MASK_BONUS : 1)) * (shape() > 0 && !on ? DULL : 1);
        if (shape() > 0 && !on && hint-- <= 0 && s.getEntity() instanceof ServerPlayer p) {
            hint = 6;
            p.displayClientMessage(Component.translatable("within.ssbleach.hollow.aim"), true);
        }
        boolean hurt = super.hurt(s, a);
        if (hurt && getHealth() <= floor() + 0.01f) {
            if (shape() > 0) {
                crack();
            } else {
                say("kneels");
                go(Move.KNEEL);
            }
        } else if (hurt && shape() == 0 && !masked() && getHealth() < getMaxHealth() * 0.5f) {
            entityData.set(MASKED, true);
            say("mask");
            go(Move.HOWL);
        }
        return hurt;
    }

    private void crack() {
        entityData.set(CRACKED, cracks() + 1);
        ServerLevel sl = (ServerLevel) level();
        Vec3 c = mask().getCenter();
        sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BONE_BLOCK.defaultBlockState()), c.x, c.y, c.z, 50, 0.3, 0.3, 0.3, 0.15);
        sl.sendParticles(Spark.glow(Kin.HOLLOW.color, 2.6f), c.x, c.y, c.z, 30, 0.2, 0.2, 0.2, 0.16);
        playSound(SoundEvents.TOTEM_USE, 1, 0.6f);
        ServerPlayer p = who();
        if (p != null) { // and yours
            p.setHealth(Math.max(1, p.getHealth() * (1 - PRICE)));
            p.playNotifySound(Sounds.MASK_CRACK.get(), net.minecraft.sounds.SoundSource.PLAYERS, 2, Sounds.near(0.5f));
            sl.sendParticles(Spark.glow(Kin.HOLLOW.color, 1.8f), p.getX(), p.getEyeY(), p.getZ(), 14, 0.2, 0.2, 0.2, 0.1);
            Vec3 away = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            p.push(away.x * 0.9, 0.3, away.z * 0.9);
            p.hurtMarked = true;
        }
        say("crack." + cracks());
        go(cracks() >= CRACKS ? Move.KNEEL : Move.CRACK);
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (!kneeling() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (p instanceof ServerPlayer sp && sp.getUUID().equals(owner())) {
            Inside.accept(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---- what it does

    private boolean blow(LivingEntity e, float share, double push, double up) {
        if (!e.hurt(damageSources().mobAttack(this), might * share)) {
            return false;
        }
        Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-3 ? forward() : away.normalize();
        e.push(away.x * push, up, away.z * push);
        e.hurtMarked = true;
        if (masked()) {
            setHealth(Math.min(getMaxHealth() * (shape() > 0 ? (CRACKS - cracks()) / (float) CRACKS : 0.5f), getHealth() + might * share * 0.5f));
        }
        return true;
    }

    private void burst(float share, double r) {
        near(position().add(forward().scale(1.4)), r).forEach(e -> {
            e.invulnerableTime = 0;
            blow(e, share, 0.25, 0.08);
        });
        Vec3 at = position().add(forward().scale(1.5)).add(0, 1.1, 0);
        ((ServerLevel) level()).sendParticles(Spark.glow(glow(), 1.4f), at.x, at.y, at.z, 9, 0.6, 0.25, 0.6, 0.04);
    }

    private int glow() {
        return shape() > 0 ? Kin.HOLLOW.color : Kin.BEARER.color;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        ServerPlayer t = who();
        if (getTarget() != t) {
            setTarget(t);
        }
        rest--;
        lungeRest--;
        howlRest--;
        sinkRest--;
        if (tickCount % 4 == 0 && state() != Move.SINK) {
            sl.sendParticles(Spark.glow(0x101018, 2.4f), getX(), getY() + 0.9, getZ(), 2, 0.25, 0.6, 0.25, 0.01);
        }
        switch (state()) {
            case RISE -> {
                hold(t, 20);
                if (ticks == 20) {
                    say("hello");
                }
                next(RISE);
            }
            case STANCE -> stance(t);
            case CUTS -> {
                hold(t, ticks == CUT_ONE || ticks == CUT_TWO || ticks == CUT_THREE ? 0 : 13);
                if (t != null && ticks < CUT_THREE && horizontal(t) > 2.2 && horizontal(t) < 7) {
                    Vec3 f = forward().scale(masked() ? 0.26 : 0.2);
                    setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                }
                if (ticks == CUT_ONE || ticks == CUT_TWO || ticks == CUT_THREE && masked()) {
                    playSound(Sounds.SLASH.get(), 1, Sounds.near(ticks == CUT_THREE ? 0.6f : 1));
                    burst(ticks == CUT_THREE ? 1.2f : 0.75f, 1.8);
                }
                if (ticks >= (masked() ? LONG_CUTS : CUTS)) {
                    rest = 14 + random.nextInt(14);
                    go(Move.STANCE);
                }
            }
            case LUNGE -> {
                hold(t, ticks < LUNGE_GO ? 14 : 0);
                if (ticks == LUNGE_GO) {
                    struck = false;
                    playSound(Sounds.WAVE.get(), 1, Sounds.near(0.9f));
                    Vec3 f = forward().scale(1.6);
                    setDeltaMovement(f.x, 0.12, f.z);
                    hasImpulse = true;
                }
                if (ticks >= LUNGE_GO && ticks < LUNGE_GO + 8 && !struck) {
                    for (LivingEntity e : near(position().add(forward().scale(1.1)), 1.2)) {
                        struck |= blow(e, 1.3f, 0.8, 0.25);
                    }
                }
                if (ticks >= LUNGE) {
                    lungeRest = 90;
                    rest = 14;
                    go(Move.STANCE);
                }
            }
            case HOWL -> { // jump over it, or be somewhere else
                hold(t, 6);
                if (ticks < HOWL_HIT) {
                    gather(sl, position().add(0, 1.6, 0), ticks / (float) HOWL_HIT, glow(), 0.7f);
                }
                if (ticks == HOWL_HIT) {
                    playSound(Sounds.HOLLOW_ROAR.get(), 1.4f, Sounds.near(0.8f));
                    Conjured.make(sl, Conjured.Kind.RIPPLE, position().add(0, 0.1, 0), 0, null, 14, REACH, null).painted(glow(), 0xFFFFFF, 1);
                    for (LivingEntity e : near(position(), REACH)) {
                        if (e.onGround() || e.getY() < getY() + 0.5) {
                            blow(e, 1.1f, 0.7, 0.3);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
                        }
                    }
                }
                if (ticks >= HOWL) {
                    howlRest = 200;
                    rest = 12;
                    go(Move.STANCE);
                }
            }
            case SINK -> {
                getNavigation().stop();
                sl.sendParticles(Spark.glow(0x08080E, 3), getX(), getY() + 0.2, getZ(), 6, 0.4, 0.05, 0.4, 0.01);
                if (ticks >= SINK) {
                    if (t != null) { // out of your own shadow
                        Vec3 back = Vec3.directionFromRotation(0, t.getYRot()).scale(-2.1), at = Inside.onFloor(t.position().add(back), t.position());
                        teleportTo(at.x, at.y, at.z);
                        face(t.position(), 360);
                    }
                    playSound(SoundEvents.WARDEN_DIG, 0.7f, 1.6f);
                    go(Move.EMERGE);
                }
            }
            case EMERGE -> {
                hold(t, ticks < EMERGE_HIT - 3 ? 9 : 0);
                sl.sendParticles(Spark.glow(0x08080E, 3), getX(), getY() + 0.2, getZ(), 4, 0.5, 0.05, 0.5, 0.02);
                if (ticks == EMERGE_HIT) {
                    playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 0.7f);
                    burst(1.15f, 1.9);
                }
                if (ticks >= EMERGE) {
                    sinkRest = masked() ? 160 : 240;
                    rest = 12;
                    go(Move.STANCE);
                }
            }
            case CRACK -> {
                hold(t, 4);
                next(CRACK);
            }
            case KNEEL -> {
                getNavigation().stop();
                if (ticks % 12 == 0) {
                    sl.sendParticles(Spark.glow(glow(), 1.6f), getX(), getY() + 1.3, getZ(), 4, 0.3, 0.4, 0.3, 0.02);
                }
                if (t != null && ticks % 30 == 5) {
                    t.displayClientMessage(Component.translatable("within.ssbleach." + (shape() > 0 ? "hollow" : "reaper") + ".hand"), true);
                }
            }
            case UP -> next(UP);
            case FADE -> {
                getNavigation().stop();
                if (t != null) { // and it comes home
                    Vec3 at = position().add(0, 1, 0).lerp(t.position().add(0, 1.1, 0), Math.min(1, ticks / 36.0));
                    sl.sendParticles(Spark.glow(glow(), 2), at.x, at.y, at.z, 7, 0.25, 0.35, 0.25, 0.02);
                }
                if (ticks >= FADE) {
                    discard();
                }
            }
        }
    }

    private void hold(LivingEntity t, float most) {
        getNavigation().stop();
        if (t != null && most > 0) {
            face(t.position(), most);
        }
    }

    private void next(int at) {
        if (ticks >= at) {
            rest = 10;
            go(Move.STANCE);
        }
    }

    private void stance(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        double far = horizontal(t);
        face(t.position(), 16);
        getLookControl().setLookAt(t, 40, 40);
        if (rest <= 0 && sinkRest <= 0 && far > 3) {
            playSound(SoundEvents.WARDEN_DIG, 0.7f, 1.3f);
            go(Move.SINK);
        } else if (rest <= 0 && howlRest <= 0 && far < REACH - 1.5) {
            playSound(Sounds.CERO_CHARGE.get(), 1, Sounds.near(1.5f));
            go(Move.HOWL);
        } else if (far < 3 && rest <= 0) {
            go(Move.CUTS);
        } else if (far > 4.5 && far < 12 && lungeRest <= 0) {
            go(Move.LUNGE);
        } else if (far > 2.6 && tickCount % 4 == 0) {
            getNavigation().moveTo(t, masked() ? 1.3 : far > 8 ? 1.25 : 1);
        } else if (far <= 2.6) {
            getNavigation().stop();
        }
    }

    // ---- it was never really there

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected void dropEquipment() {
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource s, int looting, boolean player) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.PLAYER_HURT;
    }

    static List<Move> moves() {
        return List.of(Move.CUTS, Move.LUNGE, Move.HOWL, Move.SINK, Move.EMERGE);
    }
}
