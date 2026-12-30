package com.ssbleach.hollow;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.nine.Hall;
import com.ssbleach.nine.Nine;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Hitotsu, who was many. He's never full. Whoever he calls comes to be eaten, and if nobody gets there he has nothing left to stand up with. */
public final class Hitotsu extends Fighter {
    public enum Move { IDLE, RISE, CLAWS, LEAP, FACES, CERO, CALL, STARVE, CROWD, DYING }

    public static final int RISE = 56, CLAWS = 48, LEAP_FROM = 12, LEAP_HIT = 32, LEAP = 50, FACES_FROM = 16, FACES = 42, CERO_FROM = 28, CERO_TO = 78, CERO = 92, CALL = 220, STARVE = 140, CROWD = 74, DYING = 90;
    public static final int[] HITS = {12, 22, 35};
    static final float OPEN = 1.6f, KNEELS = 0.4f;
    /** How much of him one of them is worth, to eat. */
    static final float MEAL = 0.045f;
    private static final int VIOLET = 0xB48CFF, PALE = 0xF2EAFF;
    /** How many got to him before it started. */
    private static final EntityDataAccessor<Integer> FED = SynchedEntityData.defineId(Hitotsu.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.hitotsu"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    private final Set<UUID> fighters = new HashSet<>();
    private final List<Hollow> meals = new ArrayList<>();
    private final Ground ground = new Ground(this, VIOLET, PALE);
    private int rest = 20, ceroRest = 160, facesRest = 60, crowdRest = 100, callRest, calls, eaten, alone;
    private Vec3 from, to, aim;
    private Move last = Move.IDLE;
    private Conjured open;

    public Hitotsu(EntityType<? extends Hitotsu> type, Level level) {
        super(type, level);
        xpReward = 500;
        noCulling = true;
        setMaxUpStep(1.6f);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 940).add(Attributes.ATTACK_DAMAGE, 32).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 12);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FED, 0);
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    public int fed() {
        return entityData.get(FED);
    }

    public void rise(int fed) {
        entityData.set(FED, fed);
        begin(Move.RISE);
    }

    /** For tests: makes him do one thing now. */
    public void now(Move m) {
        if (m == Move.CROWD) {
            crowd((ServerLevel) level(), getTarget());
        }
        begin(m);
    }

    /** For tests: whoever is on the way to be eaten. */
    public List<Hollow> meals() {
        return meals;
    }

    private void begin(Move m) {
        if (open != null) {
            open.discard();
            open = null;
        }
        last = m == Move.IDLE ? last : m;
        go(m);
    }

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private boolean hungry() {
        return getHealth() < getMaxHealth() * 0.5f;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel w = (ServerLevel) level();
        LivingEntity t = getTarget();
        bar.setProgress(getHealth() / getMaxHealth());
        rest--;
        ceroRest--;
        facesRest--;
        crowdRest--;
        callRest--;
        ground.tick();
        alone = t == null || !t.isAlive() || horizontal(t) > 70 ? alone + 1 : 0;
        if (alone > 500) {
            discard();
            return;
        }
        if (state() != Move.IDLE) {
            getNavigation().stop();
        }
        switch (state()) {
            case IDLE -> choose(t);
            case RISE -> {
                if (ticks % 6 == 0) {
                    dust(w, position(), 14, 2.2);
                }
                if (ticks >= RISE) {
                    begin(Move.IDLE);
                }
            }
            case CLAWS -> claws(w, t);
            case LEAP -> leap(w, t);
            case FACES -> faces(w, t);
            case CERO -> cero(w, t);
            case CALL -> call(w, t);
            case STARVE -> {
                if (ticks == 6) {
                    open = Conjured.make(w, Conjured.Kind.WEAK, position().add(0, 0.1, 0), 0, this, STARVE - 6, 2.4f, k -> isAlive() && state() == Move.STARVE);
                }
                if (ticks % 8 == 0) {
                    w.sendParticles(Spark.glow(PALE, 1.6f), getX(), getY() + 2.2, getZ(), 5, 0.7, 0.8, 0.7, 0.05);
                }
                if (ticks >= STARVE) {
                    rest = 16;
                    begin(Move.IDLE);
                }
            }
            case CROWD -> {
                if (ticks >= CROWD) {
                    rest = 14;
                    begin(Move.IDLE);
                }
            }
            default -> { }
        }
    }

    private void choose(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        double far = horizontal(t);
        face(t.position(), 14);
        if (far > 2.6) {
            getNavigation().moveTo(t, hungry() ? 1.35 : 1.15);
        } else {
            getNavigation().stop();
        }
        if (rest > 0) {
            return;
        }
        float left = getHealth() / getMaxHealth();
        if (hungry() && crowdRest <= 0) {
            crowdRest = 340;
            crowd((ServerLevel) level(), t);
            begin(Move.CROWD);
        } else if (calls < 3 && callRest <= 0 && left < 0.78f - 0.25f * calls) { // not all at once, however fast it's going
            calls++;
            callRest = CALL + 420;
            begin(Move.CALL);
        } else if (ceroRest <= 0 && far > 5) {
            ceroRest = 380;
            aim = eye().subtract(position()).lengthSqr() > 0 ? t.getEyePosition().subtract(eye()).normalize() : forward();
            playSound(Sounds.CERO_CHARGE.get(), 4, Sounds.near(0.7f));
            tell("entity.ssbleach.hitotsu.cero");
            begin(Move.CERO);
        } else if (facesRest <= 0 && far > 4) {
            facesRest = hungry() ? 130 : 190;
            begin(Move.FACES);
        } else if (far > 7 || last == Move.CLAWS && random.nextInt(3) == 0) {
            begin(Move.LEAP);
        } else if (far < 5) {
            begin(Move.CLAWS);
        }
    }

    /** Between the horns, where the light gathers. */
    private Vec3 eye() {
        return position().add(0, 5.1, 0).add(forward().scale(0.7));
    }

    private void claws(ServerLevel w, LivingEntity t) {
        for (int i = 0; i < HITS.length; i++) {
            if (ticks < HITS[i] - 2 && (i == 0 || ticks > HITS[i - 1] + 2) && t != null) {
                face(t.position(), i == 2 ? 9 : 12);
            }
            if (ticks == HITS[i] - 4) { // he comes with it
                Vec3 by = forward().scale(t == null ? 0.4 : Mth.clamp(horizontal(t) * 0.28, 0.25, 1.15));
                setDeltaMovement(by.x, getDeltaMovement().y, by.z);
                hasImpulse = true;
            }
            if (ticks == HITS[i]) {
                playSound(i == 2 ? Sounds.SLASH_HEAVY.get() : Sounds.SLASH.get(), 3, Sounds.near(i == 2 ? 0.6f : 0.8f));
                Vec3 at = position().add(forward().scale(2.4));
                near(at, i == 2 ? 3.3 : 2.8).forEach(e -> strike(e, HARD[Math.min(2, ticks == HITS[2] ? 2 : 0)], ticks == HITS[2] ? 1.1 : 0.25, ticks == HITS[2] ? 0.5 : 0.1));
                for (int k = -4; k <= 4; k++) {
                    Vec3 p = position().add(forward().yRot(k * 0.22f).scale(2.8)).add(0, 1.6 + (i == 1 ? -1 : 1) * k * 0.2, 0);
                    w.sendParticles(Spark.glow(k % 2 == 0 ? PALE : VIOLET, 2.2f), p.x, p.y, p.z, 3, 0.1, 0.1, 0.1, 0.03);
                }
                if (i == 2) { // all four at once
                    dust(w, at, 20, 2);
                    ground.ring(position(), 0.55, hungry() ? 13 : 8, 0.5f);
                }
            }
        }
        if (ticks >= CLAWS) {
            rest = hungry() ? 8 : 18;
            begin(Move.IDLE);
        }
    }

    private static final float[] HARD = {0.7f, 0.7f, 1.15f};

    private void leap(ServerLevel w, LivingEntity t) {
        if (ticks < LEAP_FROM && t != null) {
            face(t.position(), 20);
        }
        if (ticks == LEAP_FROM) {
            from = position();
            Vec3 want = t == null ? position().add(forward().scale(6)) : t.position().add(t.getDeltaMovement().multiply(1, 0, 1).scale(5));
            Vec3 way = want.subtract(from);
            to = com.ssbleach.zanpakuto.Arts.floor(w, from.add(way.scale(Math.min(1, 17 / Math.max(1, way.length())))).add(0, 2, 0), 10);
            if (!w.noCollision(this, getBoundingBox().move(to.subtract(from)).deflate(0.2))) {
                to = from; // straight up, then
            }
            playSound(Sounds.HOLLOW_ROAR.get(), 2, 0.8f);
            Conjured.make(w, Conjured.Kind.MARK, to.add(0, 0.05, 0), 0, null, LEAP_HIT - LEAP_FROM, 4.2f, null).painted(VIOLET, PALE, 0);
        }
        if (from != null && ticks > LEAP_FROM && ticks <= LEAP_HIT) {
            double k = (ticks - LEAP_FROM) / (double) (LEAP_HIT - LEAP_FROM);
            Vec3 p = from.lerp(to, k);
            setDeltaMovement(Vec3.ZERO);
            setPos(p.x, p.y + 7 * Math.sin(Math.PI * Math.pow(k, 0.8)), p.z);
            fallDistance = 0;
        }
        if (ticks == LEAP_HIT) {
            playSound(Sounds.BLAST.get(), 4, Sounds.near(0.6f));
            dust(w, position(), 40, 3.6);
            near(position(), 4.2).forEach(e -> strike(e, 1.3f, 1.2, 0.6));
            ground.ring(position(), 0.6, 17, 0.6f);
        }
        if (ticks >= LEAP) {
            rest = hungry() ? 10 : 20;
            begin(Move.IDLE);
        }
    }

    /** He takes nine of them off and throws them. They still want something. */
    private void faces(ServerLevel w, LivingEntity t) {
        if (t != null) {
            face(t.position(), 8);
        }
        if (ticks >= FACES_FROM && (ticks - FACES_FROM) % 2 == 0 && (ticks - FACES_FROM) / 2 < 9) {
            int i = (ticks - FACES_FROM) / 2;
            List<LivingEntity> all = near(position(), 34);
            LivingEntity at = all.isEmpty() ? t : all.get(i % all.size());
            double a = (i - 4) * 0.27;
            Vec3 start = position().add(0, 3.6 + 1.6 * Math.cos(a), 0).add(forward().yRot((float) Math.PI / 2).scale(-Math.sin(a) * 2.6));
            Vec3[] dir = {forward().yRot((float) (-a * 1.1)).add(0, 0.12, 0).normalize()};
            playSound(Sounds.WAVE.get(), 1.6f, Sounds.near(1.3f));
            Conjured.make(w, Conjured.Kind.ORB, start, 0, null, 62, 0.42f, k -> {
                if (!isAlive()) {
                    return false;
                }
                if (at != null && at.isAlive() && k.tickCount > 6 && k.tickCount < 34) {
                    dir[0] = turn(dir[0], at.position().add(0, 1, 0).subtract(k.position()).normalize(), 3.2);
                }
                Vec3 p = k.position().add(dir[0].scale(0.62));
                k.setPos(p);
                if (k.tickCount % 2 == 0) {
                    w.sendParticles(Spark.glow(VIOLET, 1.3f), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                }
                List<LivingEntity> hit = w.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p, p).inflate(0.55), this::fair);
                if (!hit.isEmpty() || w.getBlockState(BlockPos.containing(p)).blocksMotion()) {
                    hit.forEach(e -> strike(e, 0.5f, 0.2, 0.15));
                    w.sendParticles(Spark.glow(PALE, 2), p.x, p.y, p.z, 10, 0.2, 0.2, 0.2, 0.1);
                    return false;
                }
                return true;
            }).painted(VIOLET, PALE, 1);
        }
        if (ticks >= FACES) {
            rest = 12;
            begin(Move.IDLE);
        }
    }

    private void cero(ServerLevel w, LivingEntity t) {
        Vec3 want = t == null ? forward() : t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(eye()).normalize();
        if (aim == null) {
            aim = want;
        }
        if (ticks < CERO_FROM) {
            aim = turn(aim, want, 7);
            gather(w, eye(), ticks / (float) CERO_FROM, VIOLET, 1.1f);
        } else if (ticks < CERO_TO) {
            if (ticks == CERO_FROM) {
                playSound(Sounds.CERO.get(), 5, Sounds.near(0.7f));
            }
            aim = turn(aim, want, hungry() ? 1.75 : 1.4); // slower than anybody who's running sideways
            beam(w, eye(), aim, 44, 0.9f, VIOLET, power() * 0.6f);
        }
        face(position().add(aim), 30);
        if (ticks >= CERO) {
            rest = 14;
            begin(Move.IDLE);
        }
    }

    /** They get up from wherever they are and come to him. He waits on his knees with his mouth open. */
    private void call(ServerLevel w, LivingEntity t) {
        if (ticks == 1) {
            tell("entity.ssbleach.hitotsu.call");
            playSound(Sounds.HOLLOW_ROAR.get(), 5, 0.5f);
            eaten = 0;
            meals.clear();
            int n = 4 + calls + 2 * Math.max(0, near(position(), 40).size() - 1);
            for (int i = 0; i < Math.min(12, n); i++) {
                double a = i * Math.PI * 2 / n + random.nextDouble() * 0.4;
                Vec3 p = position();
                for (double d = 15; d > 5; d -= 2.5) { // somewhere with a floor
                    Vec3 q = com.ssbleach.zanpakuto.Arts.floor(w, position().add(Math.cos(a) * d, 2, Math.sin(a) * d), 6);
                    if (w.getBlockState(BlockPos.containing(q).below()).blocksMotion() && Math.abs(q.y - getY()) < 6) {
                        p = q;
                        break;
                    }
                }
                Hollow h = (i % 3 == 2 ? ModEntities.PROWLER.get() : ModEntities.LESSER_HOLLOW.get()).create(w);
                if (h == null) {
                    continue;
                }
                h.moveTo(p.x, p.y, p.z, 0, 0);
                if (!w.noCollision(h)) {
                    p = position().add(p.subtract(position()).scale(0.6));
                    h.moveTo(p.x, position().y, p.z, 0, 0);
                }
                Nine.walks(h, w, t instanceof ServerPlayer sp ? com.ssbleach.combat.Power.scale(sp) : 1);
                w.addFreshEntity(h);
                meals.add(h);
                Conjured.make(w, Conjured.Kind.RIPPLE, p.add(0, 0.1, 0), 0, null, 14, 1.6f, null).painted(VIOLET, PALE, 1);
            }
        }
        for (Hollow h : List.copyOf(meals)) {
            if (!h.isAlive()) {
                meals.remove(h);
                continue;
            }
            if (ticks % 5 == 0) {
                Nine.on(h, position(), 0.62);
            }
            if (horizontal(h) < 2.6 && ticks > 20) {
                meals.remove(h);
                eaten++;
                heal(getMaxHealth() * MEAL);
                playSound(Sounds.MASK_CRACK.get(), 2, 0.6f);
                w.sendParticles(Spark.glow(PALE, 2), h.getX(), h.getY(0.6), h.getZ(), 16, 0.3, 0.4, 0.3, 0.08);
                h.discard();
            }
        }
        if (ticks > 24 && meals.isEmpty() || ticks >= CALL) {
            meals.forEach(h -> h.discard());
            meals.clear();
            if (eaten == 0) {
                tell("entity.ssbleach.hitotsu.starve");
                playSound(Sounds.HOLLOW_HURT.get(), 5, 0.5f);
                begin(Move.STARVE);
            } else {
                tell("entity.ssbleach.hitotsu.ate");
                rest = 8;
                begin(Move.IDLE);
            }
        }
    }

    /** Everybody who's under this floor puts a hand up. */
    private void crowd(ServerLevel w, LivingEntity t) {
        tell("entity.ssbleach.hitotsu.crowd");
        playSound(Sounds.GIANT_VOICE.get(), 4, 0.6f);
        int hands = Ground.art("bonehand");
        Vec3 c = position();
        for (int ring = 0; ring < 4; ring++) { // outwards, and then back in where they weren't
            double r = 4 + 4 * ring;
            int n = 6 + 5 * ring;
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n + ring * 0.35;
                ground.spot(c.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.75, ring * 9, 22, 0.6f, hands);
            }
        }
        for (LivingEntity e : near(c, 30)) {
            ground.spot(e.position(), 2.2, 44, 22, 0.75f, hands);
        }
    }

    private void tell(String key) {
        if (level() instanceof ServerLevel w) {
            w.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || state() == Move.RISE && !s.is(DamageTypes.GENERIC_KILL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        float how = state() == Move.STARVE ? OPEN : state() == Move.CALL ? KNEELS : 1;
        boolean hurt = super.hurt(s, s.is(DamageTypes.GENERIC_KILL) ? amount : Might.felt(this, s, Might.HITOTSU * (1 + 0.04f * fed())) * amount * how);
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
        if (!(level() instanceof ServerLevel w)) {
            return;
        }
        begin(Move.DYING);
        ground.clear();
        meals.forEach(h -> h.discard());
        meals.clear();
        Hall.beaten(w);
        for (UUID id : fighters) {
            if (w.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, Nine.FACES, 1);
                Realms.mark(p, "hitotsu");
                if (fed() <= 2 && level().dimension() == Hall.LEVEL) {
                    Realms.mark(p, "hall_empty");
                }
                p.sendSystemMessage(Component.translatable("entity.ssbleach.hitotsu.beaten"));
                Nine.book(p, "hitotsu/the_first_of_us");
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel w) {
            if (deathTime % 6 == 0) { // one at a time, they let go
                w.sendParticles(Spark.glow(PALE, 2.6f), getX() + random.nextGaussian() * 0.8, getY() + 1 + random.nextDouble() * 3, getZ() + random.nextGaussian() * 0.8, 10, 0.3, 0.3, 0.3, 0.12);
                playSound(Sounds.MASK_CRACK.get(), 2, 0.6f + deathTime * 0.006f);
            }
            if (deathTime >= DYING && !isRemoved()) {
                w.sendParticles(Spark.glow(VIOLET, 4), getX(), getY() + 2, getZ(), 90, 1.4, 1.8, 1.4, 0.2);
                playSound(Sounds.HOLLOW_DEATH.get(), 5, 0.5f);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide) {
            ground.clear();
            meals.forEach(h -> h.discard());
            if (open != null) {
                open.discard();
            }
        }
        super.remove(why);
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
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sounds.HOLLOW_VOICE.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState s) {
        playSound(SoundEvents.HOGLIN_STEP, 0.8f, 0.6f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("fed", fed());
        t.putInt("calls", calls);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(FED, t.getInt("fed"));
        calls = t.getInt("calls");
    }
}
