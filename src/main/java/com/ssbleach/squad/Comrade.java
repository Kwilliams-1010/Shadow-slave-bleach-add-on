package com.ssbleach.squad;

import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Townsfolk;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Somebody out in the open who can be hurt: a squadmate who came when called, a guard holding a line, or a person who got lost. Never saved. */
public class Comrade extends Townsfolk {
    public enum Duty { FOLLOW, HOLD, LOST }

    private Duty duty = Duty.LOST;
    private UUID owner;
    private int stays = 2400;
    private Component called;

    public Comrade(EntityType<? extends Comrade> type, Level level) {
        super(type, level);
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    /** @param stays how many ticks before they go home by themselves */
    static Comrade make(ServerLevel w, Duty duty, Role looks, Component name, @Nullable ServerPlayer owner, double health, double hits, int stays) {
        Comrade c = com.ssbleach.hollow.ModEntities.COMRADE.get().create(w);
        c.duty = duty;
        c.owner = owner == null ? null : owner.getUUID();
        c.stays = stays;
        c.called = name;
        c.looks(looks);
        c.setCustomName(name);
        c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        c.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(hits);
        if (duty != Duty.FOLLOW) {
            c.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        }
        c.setHealth(c.getMaxHealth());
        return c;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override
            public boolean canUse() {
                return duty != Duty.LOST && super.canUse() && near();
            }

            @Override
            public boolean canContinueToUse() {
                return super.canContinueToUse() && near();
            }

            /** Whoever is holding a line only fights what comes to it. */
            private boolean near() {
                LivingEntity t = getTarget();
                return duty != Duty.HOLD || t != null && t.distanceToSqr(Comrade.this) < 9;
            }
        });
        goalSelector.addGoal(3, new Goal() { // they keep up
            {
                setFlags(java.util.EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                return duty == Duty.FOLLOW && owner() != null && distanceToSqr(owner()) > 36;
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true; // or half of them never see the tick they're waiting for
            }

            @Override
            public void tick() {
                ServerPlayer o = owner();
                if (o != null && tickCount % 8 == 0) {
                    getNavigation().moveTo(o, 1.25);
                }
            }

            @Override
            public boolean canContinueToUse() {
                return owner() != null && distanceToSqr(owner()) > 12;
            }
        });
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Hollow.class, 5, true, false, null) {
            @Override
            public boolean canUse() {
                return duty != Duty.LOST && super.canUse();
            }
        });
    }

    private ServerPlayer owner() {
        return owner != null && level() instanceof ServerLevel w && w.getPlayerByUUID(owner) instanceof ServerPlayer sp ? sp : null;
    }

    public boolean of(ServerPlayer sp) {
        return sp.getUUID().equals(owner);
    }

    public Duty duty() {
        return duty;
    }

    @Override
    protected void customServerAiStep() {
        if (tickCount > stays) {
            leave();
            return;
        }
        if (duty == Duty.FOLLOW) {
            ServerPlayer o = owner();
            if (o == null || !o.isAlive()) {
                leave();
            } else if (distanceToSqr(o) > 900) { // left behind: they find a quicker way
                moveTo(o.getX() + random.nextDouble() * 3 - 1.5, o.getY(), o.getZ() + random.nextDouble() * 3 - 1.5, o.getYRot(), 0);
                getNavigation().stop();
            }
        }
    }

    /** Gone the way they came: with a butterfly. */
    void leave() {
        if (level() instanceof ServerLevel w && !isRemoved()) {
            w.sendParticles(Spark.glow(0x2A2A3A, 2), getX(), getY() + 1, getZ(), 24, 0.3, 0.7, 0.3, 0.05);
            w.sendParticles(Spark.glow(0xFFFFFF, 1.2f), getX(), getY() + 1, getZ(), 12, 0.3, 0.7, 0.3, 0.05);
            w.playSound(null, blockPosition(), SoundEvents.ENDER_EYE_DEATH, SoundSource.NEUTRAL, 0.8f, 1.4f);
        }
        discard();
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        swing(InteractionHand.MAIN_HAND);
        return super.doHurtTarget(e);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.getEntity() instanceof Player || s.getEntity() instanceof Townsfolk || s.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || invulnerable(s);
    }

    private boolean invulnerable(DamageSource s) {
        return isRemoved() || isInvulnerable() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp) {
            String who = duty == Duty.LOST ? "lost" : duty == Duty.HOLD ? "hold" : "mate";
            sp.displayClientMessage(Component.translatable("squad.ssbleach.says." + who + "." + random.nextInt(3), getName()), false);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public Component getName() {
        Component n = getCustomName();
        return n != null ? n : called != null ? called : super.getName();
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        return e instanceof Player || e instanceof Townsfolk || super.isAlliedTo(e);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }
}
