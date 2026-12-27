package com.ssbleach.captain;

import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Someone who isn't there. It looks like whoever cast it, down to what they're wearing. */
public final class Decoy extends PathfinderMob implements OwnableEntity {
    static final double DRAWS = 18;
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Decoy.class, EntityDataSerializers.OPTIONAL_UUID);
    private int life = 160;
    private ServerPlayer caster;
    private Vec3 goal;

    public Decoy(EntityType<? extends Decoy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    static Decoy of(ServerPlayer sp, float health, int life) {
        Decoy d = ModEntities.DECOY.get().create(sp.serverLevel());
        d.entityData.set(OWNER, Optional.of(sp.getUUID()));
        d.life = life;
        d.caster = sp;
        d.setCustomName(sp.getName());
        d.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        d.setHealth(health);
        for (EquipmentSlot s : EquipmentSlot.values()) {
            d.setItemSlot(s, sp.getItemBySlot(s).copy());
            d.setDropChance(s, 0);
        }
        d.moveTo(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), 0);
        d.setYHeadRot(sp.getYRot());
        d.yBodyRot = sp.getYRot();
        sp.serverLevel().addFreshEntity(d);
        d.goal = sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(7));
        return d;
    }

    /** What somebody leaves behind when they step away: it stands there, and it's gone in a moment. */
    public static void left(ServerPlayer sp, Vec3 at, float yaw, int life) {
        Decoy d = of(sp, 12, life);
        d.goal = null;
        d.setNoAi(true);
        d.moveTo(at.x, at.y, at.z, yaw, 0);
        d.setYHeadRot(yaw);
        d.yBodyRot = yaw;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    public UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        ServerPlayer sp = caster == null || caster.isRemoved() || caster.level() != sl ? null : caster;
        if (tickCount > life || sp == null) {
            shatter();
            return;
        }
        if (goal != null && (onGround() || tickCount > 12)) { // it can't find its way until it has landed
            getNavigation().moveTo(goal.x, goal.y, goal.z, 1.15);
            goal = null;
        }
        if (tickCount % 4 == 0) {
            for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(DRAWS), m -> m != this && m.isAlive())) {
                boolean after = m.getTarget() == sp || m.getTarget() == null && m instanceof Enemy;
                if (after && m.canAttack(this)) {
                    m.setTarget(this);
                    Aizen.landed(sp);
                }
            }
        }
        if (tickCount % 22 == 0 && getNavigation().isDone()) {
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    void shatter() {
        if (level() instanceof ServerLevel sl && !isRemoved()) {
            sl.sendParticles(Spark.shard(0xE4D8FF, 2.2f), getX(), getY() + 1, getZ(), 46, 0.3, 0.6, 0.3, 0.16);
            sl.sendParticles(Spark.glow(0xC9A6FF, 1.8f), getX(), getY() + 1, getZ(), 8, 0.25, 0.6, 0.25, 0.02);
            playSound(SoundEvents.GLASS_BREAK, 1.4f, 0.8f);
            discard();
        }
    }

    @Override
    public void die(DamageSource s) {
        shatter();
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player p) {
        return false;
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        return e.getUUID().equals(getOwnerUUID()) || super.isAlliedTo(e);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        life = 0; // nobody left to believe in it
    }
}
