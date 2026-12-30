package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A Lesser Hollow, and what every Hollow shares: a mask that breaks if you hit it. */
public class Hollow extends Monster {
    /** How much more a blow to the mask hurts. */
    public static final float MASK_BONUS = 1.5f;

    private int maskHits;

    public Hollow(EntityType<? extends Hollow> type, Level level) {
        super(type, level);
        xpReward = 6;
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.42f));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targets();
    }

    protected final void targets() {
        // Hollows don't turn on each other over a stray claw.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Hollow.class) {
            @Override
            public boolean canUse() {
                return getLastHurtByMob() instanceof Hollow h && preyOn(h) ? bite(h) : super.canUse();
            }

            private boolean bite(Hollow h) {
                if (getTarget() != null || !h.isAlive()) {
                    return false;
                }
                targetMob = h;
                return true;
            }

            @Override
            public void start() {
                if (targetMob instanceof Hollow) {
                    setTarget(targetMob);
                }
                super.start();
            }
        }.setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, com.ssbleach.squad.Comrade.class, true));
        if (wildness() > 0 && wildness() < 5) { // the last of them isn't hungry any more
            targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Hollow.class, 60, true, false, h -> preys((Hollow) h)) {
                @Override
                protected double getFollowDistance() {
                    return 14;
                }
            });
        }
    }

    /** How far up the ladder a wild Hollow is. 0 for everyone who isn't one: guards, giants, and things that only look like it. */
    public int wildness() {
        return getType() == ModEntities.LESSER_HOLLOW.get() ? 1 : 0;
    }

    private boolean echo() {
        return getTags().contains("shadowslave.echo");
    }

    /** They eat each other, but only at home. Anywhere else they hunt together. */
    private boolean preyOn(Hollow h) {
        return h != this && level().dimension() == com.ssbleach.hueco.HuecoMundo.LEVEL && wildness() > 0 && h.wildness() > 0 && !echo() && !h.echo() && (wildness() != h.wildness() || lineage() != h.lineage());
    }

    /** Which of its kind's faces it wears, out of this many. The same for everybody who looks, and for as long as it lives. */
    public final int face(int of) {
        return Math.floorMod(getUUID().hashCode() * 31 >> 3, of);
    }

    /** Kinds of the same strength, told apart. */
    protected int lineage() {
        return 0;
    }

    /** What it goes after without being asked: anything weaker, and now and then its equal. */
    private boolean preys(Hollow h) {
        return preyOn(h) && h.wildness() <= wildness();
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        return e instanceof Hollow h && !preyOn(h) && echo() == h.echo() || super.isAlliedTo(e);
    }

    /** Killed by another of them, with no player having had a hand in it: there's nothing left to pick up. */
    boolean eaten(DamageSource s) {
        return s.getEntity() instanceof Hollow h && !h.echo() && lastHurtByPlayerTime <= 0;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return super.doHurtTarget(target);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    /** Where the mask is, in the world. */
    protected AABB mask() {
        Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.6)).add(0, getBbHeight() * 0.8, 0);
        return new AABB(c, c).inflate(getBbWidth() * 0.42);
    }

    /** True if this blow or shot lands on the mask. */
    public boolean hitsMask(DamageSource s) {
        Entity by = s.getDirectEntity();
        if (by == null) {
            return false;
        }
        // From behind, the body is in the way.
        if (by.position().subtract(position()).dot(Vec3.directionFromRotation(0, yBodyRot)) <= 0) {
            return false;
        }
        AABB mask = mask();
        if (by == s.getEntity() && by instanceof LivingEntity who) {
            Vec3 eye = who.getEyePosition();
            return mask.contains(eye) || mask.clip(eye, eye.add(who.getViewVector(1).scale(7))).isPresent();
        }
        Vec3 at = by.position();
        return mask.inflate(0.25).clip(at.subtract(by.getDeltaMovement()), at.add(by.getDeltaMovement())).isPresent();
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        return hurt(s, amount, !level().isClientSide && hitsMask(s));
    }

    /** A blow that is known to have landed on the mask. */
    public final boolean hurtMask(DamageSource s, float amount) {
        return hurt(s, amount, true);
    }

    private boolean hurt(DamageSource s, float amount, boolean mask) {
        boolean hurt = super.hurt(s, mask ? amount * MASK_BONUS : amount);
        if (hurt && mask && level() instanceof ServerLevel sl) {
            Vec3 c = mask().getCenter();
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), c.x, c.y, c.z, 14, 0.25, 0.25, 0.25, 0.05);
            sl.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 8, 0.3, 0.3, 0.3, 0.2);
            playSound(Sounds.MASK_CRACK.get(), 1, 0.85f + 0.1f * (maskHits++ % 4));
        }
        return hurt;
    }

    /** What's shown at the top of the screen, for those that have one. */
    @javax.annotation.Nullable
    public net.minecraft.server.level.ServerBossEvent bossBar() {
        return null;
    }

    private Vec3 stood;

    private boolean boss() {
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(getType());
        return id != null && com.ssbleach.zanpakuto.Scenes.bosses().contains(id.getPath());
    }

    /** A boss that's knocked out of the world climbs back to where it last stood, or it would fall for ever with its name still up. */
    @Override
    protected void onBelowWorld() {
        if (!boss() || level().isClientSide || isDeadOrDying()) {
            super.onBelowWorld();
        } else if (stood == null) {
            discard();
        } else {
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
            teleportTo(stood.x, stood.y + 0.1, stood.z);
        }
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (!level().isClientSide && (stood == null && getY() > level().getMinBuildHeight() || tickCount % 10 == 0 && onGround()) && boss()) { // some of them never touch the ground
            stood = position();
        }
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (level() instanceof ServerLevel sl && deathTime % 3 == 0) {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + getBbHeight() * 0.5, getZ(), 2, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.02);
        }
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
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

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.35f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.HOGLIN_STEP, 0.15f, 0.9f);
    }
}
