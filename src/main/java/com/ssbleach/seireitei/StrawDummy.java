package com.ssbleach.seireitei;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Hit it and it shows how hard, and how much you've done over the last few seconds. It never breaks. */
public final class StrawDummy extends PathfinderMob {
    private static final EntityDataAccessor<Float> SWAY = SynchedEntityData.defineId(StrawDummy.class, EntityDataSerializers.FLOAT);
    private static final int REST = 60;
    private String post = "";
    private float faces, total;
    private long began, last = -1000;

    public StrawDummy(EntityType<? extends StrawDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    void settle(Town.Post p) {
        post = p.id();
        faces = p.yaw();
        moveTo(p.at().x, p.at().y, p.at().z, faces, 0);
        yBodyRot = yHeadRot = faces;
    }

    public String post() {
        return post;
    }

    /** The size of the last blow: how far it rocks. */
    public float sway() {
        return entityData.get(SWAY);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SWAY, 0f);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void actuallyHurt(DamageSource s, float amount) {
        super.actuallyHurt(s, amount);
        float took = getMaxHealth() - getHealth();
        setHealth(getMaxHealth());
        if (level().isClientSide || took <= 0) {
            return;
        }
        long now = level().getGameTime();
        if (now - last > REST) {
            began = now;
            total = 0;
        }
        last = now;
        total += took;
        entityData.set(SWAY, Math.min(1, 0.25f + took / 40));
        double seconds = Math.max(1, (now - began) / 20.0);
        setCustomName(Component.translatable("entity.ssbleach.straw_dummy.hit", String.format(java.util.Locale.ROOT, "%.1f", took), String.format(java.util.Locale.ROOT, "%.1f", total / seconds)));
        setCustomNameVisible(true);
    }

    @Override
    public void die(DamageSource s) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(s);
        } else {
            setHealth(getMaxHealth()); // even a blow bigger than its health only rocks it
        }
    }

    @Override
    protected void customServerAiStep() {
        if (isCustomNameVisible() && level().getGameTime() - last > REST) {
            setCustomNameVisible(false);
            setCustomName(null);
        }
        setYRot(faces);
        yBodyRot = yHeadRot = faces;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("post", post);
        t.putFloat("faces", faces);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        post = t.getString("post");
        faces = t.getFloat("faces");
        setCustomNameVisible(false);
    }
}
