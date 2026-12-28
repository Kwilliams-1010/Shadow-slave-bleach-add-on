package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.plummet.Plummet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One of the chained dead. It swings what it was made to carry, and hauls you in with it. Put it down and it gets up again, once. */
public final class Tethered extends Fighter {
    public enum Move { TRUDGE, SMASH, SWING, FLING, HAUL, FALLEN, RISING }

    public static final int SMASH_HIT = 19, SMASH = 42, SWING_FROM = 12, SWING_TO = 26, SWING = 40, FLING_LET_GO = 14, FLING = 34, HAUL = 26, FALLEN = 70, RISING = 26;
    private static final int EMBER = 0xFF9A3C;
    private static final double REACH = 15;

    private int smashRest = 10, swingRest = 40, flingRest = 50, post = -1, bored;
    private boolean fallen, stray;
    private Vec3 home;
    private float homeYaw;
    private Conjured weight, chain;
    private LivingEntity caught;

    public Tethered(EntityType<? extends Tethered> type, Level level) {
        super(type, level);
        xpReward = 55;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 190).add(Attributes.ATTACK_DAMAGE, 19).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 30).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.ARMOR, 11);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16));
        targets();
    }

    public void station(int id, Vec3 at, float yaw) {
        post = id;
        home = at;
        homeYaw = yaw;
        moveTo(at.x, at.y, at.z, yaw, 0);
        yBodyRot = yHeadRot = yaw;
    }

    /** This one was only woken by a weight going past. It lies down again if there's nobody left to follow. */
    public void stray() {
        stray = true;
    }

    /** Comes up out of the ground. */
    public void rise() {
        go(Move.RISING);
    }

    public int post() {
        return post;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.42)).add(0, 1.72, 0); // the lock on its chest
        return new AABB(c, c).inflate(0.28);
    }

    private Vec3 hand() {
        return position().add(forward().scale(0.7)).add(forward().yRot(-1.57f).scale(0.4)).add(0, 1.4, 0);
    }

    private void letGo() {
        if (weight != null) {
            weight.discard();
            weight = null;
        }
        if (chain != null) {
            chain.discard();
            chain = null;
        }
        caught = null;
    }

    private void begin(Move m) {
        letGo();
        go(m);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        smashRest--;
        swingRest--;
        flingRest--;
        if (stray && (bored = t == null ? bored + 1 : 0) > 400) {
            sl.sendParticles(Spark.glow(0x5A5048, 3), getX(), getY() + 0.8, getZ(), 24, 0.5, 0.8, 0.5, 0.03);
            discard();
            return;
        }
        switch (state()) {
            case TRUDGE -> trudge(t);
            case SMASH -> {
                getNavigation().stop();
                if (t != null && ticks < SMASH_HIT - 6) {
                    face(t.position(), 14);
                }
                if (ticks == SMASH_HIT) {
                    Vec3 at = position().add(forward().scale(2));
                    playSound(SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
                    dust(sl, at, 18, 1.6);
                    sl.sendParticles(Spark.glow(EMBER, 1.4f), at.x, at.y + 0.2, at.z, 14, 0.6, 0.1, 0.6, 0.12);
                    near(at, 2.3).forEach(e -> strike(e, 1.15f, 0.5, 0.45));
                }
                if (ticks >= SMASH) {
                    smashRest = 30;
                    begin(Move.TRUDGE);
                }
            }
            case SWING -> {
                getNavigation().stop();
                if (t != null && ticks < SWING_FROM) {
                    face(t.position(), 10);
                }
                if (ticks == SWING_FROM) {
                    playSound(Sounds.SLASH_HEAVY.get(), 1.6f, Sounds.near(0.4f));
                }
                if (ticks >= SWING_FROM && ticks <= SWING_TO) { // once all the way round
                    double a = Math.toRadians(yBodyRot) - 1.4 + (ticks - SWING_FROM) / (double) (SWING_TO - SWING_FROM) * Math.PI * 2;
                    Vec3 at = position().add(-Math.sin(a) * 2.7, 0, Math.cos(a) * 2.7);
                    near(at, 1.2).forEach(e -> strike(e, 0.8f, 1.1, 0.25));
                    sl.sendParticles(Spark.glow(EMBER, 0.9f), at.x, at.y + 0.7, at.z, 2, 0.1, 0.1, 0.1, 0.02);
                }
                if (ticks >= SWING) {
                    swingRest = 90 + random.nextInt(40);
                    begin(Move.TRUDGE);
                }
            }
            case FLING -> fling(sl, t);
            case HAUL -> haul(sl);
            case FALLEN -> {
                getNavigation().stop();
                if (ticks % 12 == 0) {
                    sl.sendParticles(Spark.glow(EMBER, 1.2f), getX(), getY() + 0.5, getZ(), 6, 0.5, 0.2, 0.5, 0.03);
                }
                if (ticks == FALLEN - 14) {
                    playSound(SoundEvents.CHAIN_PLACE, 2, 0.5f);
                }
                if (ticks >= FALLEN) {
                    setHealth(getMaxHealth() * 0.55f);
                    playSound(Sounds.HEARTBEAT.get(), 2, Sounds.near(0.7f));
                    begin(Move.RISING);
                }
            }
            case RISING -> {
                getNavigation().stop();
                if (ticks % 4 == 0) {
                    dust(sl, position(), 6, 0.9);
                }
                if (ticks >= RISING) {
                    begin(Move.TRUDGE);
                }
            }
        }
    }

    private void trudge(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            if (home != null && tickCount % 20 == 0) {
                if (distanceToSqr(home) > 2.2) {
                    getNavigation().moveTo(home.x, home.y, home.z, 0.8);
                } else {
                    getNavigation().stop();
                    setYRot(homeYaw);
                    yBodyRot = homeYaw;
                }
            }
            return;
        }
        if (home != null && distanceToSqr(home) > 45 * 45) {
            setTarget(null);
            return;
        }
        double far = horizontal(t), up = Math.abs(t.getY() - getY());
        getLookControl().setLookAt(t, 20, 20);
        boolean sees = getSensing().hasLineOfSight(t);
        if (sees && far < 3.6 && up < 2.5 && swingRest <= 0) {
            begin(Move.SWING);
        } else if (sees && far < 3.2 && up < 2.5 && smashRest <= 0) {
            begin(Move.SMASH);
        } else if (sees && far > 4.5 && far < REACH - 1 && flingRest <= 0) {
            playSound(SoundEvents.CHAIN_STEP, 2, 0.5f);
            begin(Move.FLING);
        } else if (tickCount % 6 == 0) {
            getNavigation().moveTo(t, far > 7 ? 1.25 : 1);
        }
    }

    /** Throws the weight on its chain. Whoever it catches is dragged back with it. */
    private void fling(ServerLevel sl, LivingEntity t) {
        getNavigation().stop();
        if (t != null && ticks < FLING_LET_GO) {
            face(t.position(), ticks < FLING_LET_GO - 4 ? 18 : 3);
        }
        if (ticks == FLING_LET_GO) {
            Vec3 from = hand(), aim = t != null ? t.getBoundingBox().getCenter() : from.add(forward());
            Vec3 dir = aim.subtract(from).normalize();
            playSound(Sounds.WAVE.get(), 1.6f, Sounds.near(0.5f));
            weight = Conjured.make(sl, Conjured.Kind.SINKER, from, 0, this, 200, 0.62f, k -> isAlive()).painted(EMBER, 0, 1);
            weight.setDeltaMovement(dir.scale(1.05));
        }
        if (weight != null) {
            Vec3 at = weight.position();
            tie(sl, at);
            LivingEntity e = near(at.add(0, -0.4, 0), 1.1).stream().filter(x -> Math.abs(x.getBoundingBox().getCenter().y - at.y) < 1.8).findFirst().orElse(null);
            boolean wall = sl.clip(new ClipContext(at, at.add(weight.getDeltaMovement()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
            if (e != null) {
                strike(e, 0.55f, 0, 0);
                playSound(SoundEvents.CHAIN_BREAK, 1.8f, 0.6f);
                Conjured w = weight, c = chain;
                weight = null; // begin() mustn't take them away
                chain = null;
                begin(Move.HAUL);
                weight = w;
                chain = c;
                caught = e;
                w.setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (wall || at.distanceTo(hand()) > REACH) {
                sl.sendParticles(Spark.glow(EMBER, 1), at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.06);
                flingRest = 100;
                begin(Move.TRUDGE);
                return;
            }
        }
        if (ticks >= FLING) {
            flingRest = 100;
            begin(Move.TRUDGE);
        }
    }

    private void tie(ServerLevel sl, Vec3 to) {
        Vec3 from = hand();
        if (chain == null || chain.isRemoved()) {
            chain = Conjured.make(sl, Conjured.Kind.CHAIN, from, 0, this, 200, 0.16f, k -> isAlive()).painted(0xFFFFFF, 0, 1);
        }
        chain.setPos(from);
        chain.point(to.add(0, 0.4, 0).subtract(from).normalize(), (float) from.distanceTo(to.add(0, 0.4, 0)));
    }

    private void haul(ServerLevel sl) {
        getNavigation().stop();
        if (caught == null || !caught.isAlive() || weight == null || caught.level() != level()) {
            flingRest = 130;
            begin(Move.TRUDGE);
            return;
        }
        face(caught.position(), 12);
        Vec3 way = position().subtract(caught.position());
        weight.setPos(caught.position().add(0, caught.getBbHeight() * 0.45, 0));
        tie(sl, weight.position());
        double far = way.horizontalDistance();
        if (far > 2.4) {
            double pull = Math.min(0.62, 0.16 + far * 0.05) * (1 - 0.8 * caught.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            Vec3 d = way.multiply(1, 0, 1).normalize();
            caught.setDeltaMovement(d.x * pull, Math.max(caught.getDeltaMovement().y, Math.min(0.32, 0.08 + way.y * 0.1)), d.z * pull);
            caught.hurtMarked = true;
        }
        if (ticks % 6 == 0) {
            playSound(SoundEvents.CHAIN_STEP, 1.8f, 0.6f);
        }
        if (far < 2.6 || ticks >= HAUL) {
            caught.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            flingRest = 130;
            boolean close = far < 3;
            begin(close ? Move.SMASH : Move.TRUDGE);
        }
    }

    @Override
    public void die(DamageSource s) {
        if (level() instanceof ServerLevel sl && !fallen && !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            fallen = true;
            setHealth(getMaxHealth() * 0.22f); // what it takes to keep it down
            invulnerableTime = 10;
            playSound(SoundEvents.ANVIL_LAND, 1.2f, 0.6f);
            dust(sl, position(), 14, 1);
            begin(Move.FALLEN);
            return;
        }
        super.die(s);
        if (level() instanceof ServerLevel sl) {
            letGo();
            Plummet.fell(sl, post);
        }
    }

    @Override
    public void remove(RemovalReason why) {
        letGo();
        super.remove(why);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("post", post);
        t.putBoolean("fallen", fallen);
        t.putBoolean("stray", stray);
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
        fallen = t.getBoolean("fallen");
        stray = t.getBoolean("stray");
        if (t.contains("homeX")) {
            home = new Vec3(t.getDouble("homeX"), t.getDouble("homeY"), t.getDouble("homeZ"));
            homeYaw = t.getFloat("homeYaw");
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public float getVoicePitch() {
        return 0.55f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHAIN_FALL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.NETHERITE_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHAIN_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.CHAIN_STEP, 0.5f, 0.6f);
    }
}
