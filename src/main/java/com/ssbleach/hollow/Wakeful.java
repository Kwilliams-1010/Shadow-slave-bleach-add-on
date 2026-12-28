package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.watch.LongWatch;
import com.ssbleach.watch.Shaft;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An archer of the Long Watch. They swore never to sleep, and pinned their eyes open so they couldn't break it. The eye is where to hit them. */
public final class Wakeful extends Fighter {
    public enum Move { WATCH, SHOT, FAN, SLIP, KICK }

    public static final int DRAW = 22, SHOT = 32, FAN_FROM = 14, FAN = 36, SLIP = 12, KICK_HIT = 7, KICK = 18;
    private static final int ROSE = 0xFFB0C4;

    private int shotRest = 20, fanRest = 70, slipRest = 40, kickRest, post = -1, side = 1;
    private Vec3 home;
    private float homeYaw;
    private boolean rooted;

    public Wakeful(EntityType<? extends Wakeful> type, Level level) {
        super(type, level);
        xpReward = 50;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 180).add(Attributes.ATTACK_DAMAGE, 16).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.ARMOR, 9);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        targets();
    }

    /** Gives it a place to stand. The ones up on the lookouts never leave them. */
    public void station(int id, Vec3 at, float yaw) {
        post = id;
        home = at;
        homeYaw = yaw;
        rooted = id >= 0 && at.z > 30 && at.y > 70;
        moveTo(at.x, at.y, at.z, yaw, 0);
        yBodyRot = yHeadRot = yaw;
    }

    public int post() {
        return post;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(Vec3.directionFromRotation(0, yHeadRot).scale(0.2)).add(0, 1.98, 0);
        return new AABB(c, c).inflate(0.26);
    }

    private Vec3 string() {
        return position().add(forward().scale(0.8)).add(0, 1.6, 0);
    }

    private void loose(ServerLevel sl, LivingEntity t, float turn, double speed, float share, boolean lead) {
        Vec3 from = string(), to = t.getBoundingBox().getCenter();
        if (lead) {
            to = to.add(t.getDeltaMovement().multiply(1, 0, 1).scale(from.distanceTo(to) / speed * 0.8));
        }
        Shaft.loose(sl, this, from, to.subtract(from).normalize().yRot(turn), speed, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * share, ROSE, false, this::fair);
        playSound(SoundEvents.ARROW_SHOOT, 1.3f, 1.3f);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        shotRest--;
        fanRest--;
        slipRest--;
        kickRest--;
        switch (state()) {
            case WATCH -> watch(t);
            case SHOT -> {
                if (t != null) {
                    face(t.position(), ticks < DRAW ? 20 : 4);
                }
                if (ticks == DRAW - 6) { // a glint, just before
                    Vec3 p = string();
                    sl.sendParticles(Spark.glow(ROSE, 2.6f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.8f);
                }
                if (ticks == DRAW && t != null) {
                    loose(sl, t, 0, 2.6, 0.85f, true);
                }
                if (ticks >= SHOT) {
                    shotRest = 26 + random.nextInt(18);
                    go(Move.WATCH);
                }
            }
            case FAN -> {
                if (t != null) {
                    face(t.position(), 14);
                    if (ticks >= FAN_FROM && ticks < FAN_FROM + 15 && (ticks - FAN_FROM) % 5 == 0) {
                        loose(sl, t, ((ticks - FAN_FROM) / 5 - 1) * 0.13f, 2, 0.55f, false);
                    }
                }
                if (ticks >= FAN) {
                    fanRest = 110 + random.nextInt(50);
                    shotRest = 20;
                    go(Move.WATCH);
                }
            }
            case SLIP -> {
                if (t != null) {
                    face(t.position(), 25);
                }
                if (ticks >= SLIP) {
                    shotRest = Math.min(shotRest, 4);
                    go(Move.WATCH);
                }
            }
            case KICK -> {
                if (t != null && ticks < KICK_HIT) {
                    face(t.position(), 20);
                }
                if (ticks == KICK_HIT) {
                    playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.8f);
                    near(position().add(forward().scale(1.2)), 1.4).forEach(e -> strike(e, 0.5f, 1.1, 0.25));
                }
                if (ticks >= KICK) {
                    kickRest = 40;
                    go(Move.WATCH);
                }
            }
        }
    }

    private void watch(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            if (home != null && tickCount % 20 == 0) {
                if (!rooted && distanceToSqr(home) > 2.2) {
                    getNavigation().moveTo(home.x, home.y, home.z, 0.75);
                } else {
                    getNavigation().stop();
                    setYRot(homeYaw);
                    yBodyRot = homeYaw;
                }
            }
            return;
        }
        if (home != null && post >= 0 && distanceToSqr(home) > 50 * 50) {
            setTarget(null);
            return;
        }
        double far = horizontal(t);
        getLookControl().setLookAt(t, 30, 30);
        boolean sees = getSensing().hasLineOfSight(t);
        if (sees && far < 2.6 && kickRest <= 0) {
            getNavigation().stop();
            go(Move.KICK);
        } else if (!rooted && sees && far < 5 && slipRest <= 0 && onGround()) {
            slipRest = 70;
            springBack(t, 1.15);
            playSound(Sounds.GALE.get(), 1, Sounds.near(1.6f));
            go(Move.SLIP);
        } else if (sees && far > 5 && far < 22 && fanRest <= 0) {
            getNavigation().stop();
            playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.2f, 1.3f);
            go(Move.FAN);
        } else if (sees && far > 2.4 && far < 42 && shotRest <= 0) {
            getNavigation().stop();
            playSound(SoundEvents.CROSSBOW_LOADING_START, 1.2f, 1.2f);
            go(Move.SHOT);
        } else if (!rooted && tickCount % 8 == 0) {
            if (!sees || far > 16) {
                getNavigation().moveTo(t, 1.05);
            } else { // sideways, and keeping its distance
                if (random.nextInt(6) == 0) {
                    side = -side;
                }
                Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize(), to = t.position().add(out.yRot(side * 0.45f).scale(Math.max(9, Math.min(13, far))));
                getNavigation().moveTo(to.x, getY(), to.z, 0.9);
            }
        }
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (level() instanceof ServerLevel sl) {
            LongWatch.fell(sl, post);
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
            t.putBoolean("rooted", rooted);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        post = t.contains("post") ? t.getInt("post") : -1;
        if (t.contains("homeX")) {
            home = new Vec3(t.getDouble("homeX"), t.getDouble("homeY"), t.getDouble("homeZ"));
            homeYaw = t.getFloat("homeYaw");
            rooted = t.getBoolean("rooted");
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.75f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.15f, 1);
    }
}
