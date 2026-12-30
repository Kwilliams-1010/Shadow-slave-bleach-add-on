package com.ssbleach.hollow;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.nine.Nine;
import com.ssbleach.nine.Room;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Kudaki, who broke it. Nine pieces go round him and take half of everything. For every three that break, whatever holds him down there notices, and pulls. */
public final class Kudaki extends Fighter {
    public enum Move { IDLE, COME, SHARDS, WALL, ASK, HOOKS, RINGS, STEP, CHAINED, DYING }

    public static final int COME = 70, SHARDS_OUT = 26, SHARDS_BACK = 48, SHARDS = 76, WALL = 84, ASK_LANDS = 74, ASK = 92, HOOKS = 86, RINGS = 104, STEP = 14, CHAINED = 170, DYING = 130;
    static final int[] TOLLS = {26, 50, 74};
    static final float HELD = 0.5f, OPEN = 1.45f;
    /** How near somebody has to be to one of his two answers. */
    static final double STAND = 3.1;
    private static final int VIOLET = 0xA884FF, PALE = 0xF4ECFF, GOLD = 0xFFC95C, EMBER = 0xFF9A3C;
    private static final EntityDataAccessor<Integer> PIECES = SynchedEntityData.defineId(Kudaki.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.kudaki"), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    private final Ground ground = new Ground(this, VIOLET, PALE), below = new Ground(this, EMBER, 0xFFE0A8);
    private final List<Conjured> holding = new ArrayList<>();
    private int rest = 30, askRest = 120, hooksRest = 90, ringsRest = 60, alone, asked;
    private boolean due;
    private Move last = Move.IDLE;
    private Vec3 more, other;
    private double floor = Double.NaN;

    public Kudaki(EntityType<? extends Kudaki> type, Level level) {
        super(type, level);
        xpReward = 700;
        noCulling = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, 42).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 13).add(Attributes.ARMOR_TOUGHNESS, 6);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PIECES, 9);
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** How many of the nine are still whole. */
    public int pieces() {
        return entityData.get(PIECES);
    }

    public void come() {
        begin(Move.COME);
    }

    /** For tests: makes him do one thing now. */
    public void now(Move m) {
        start(m, getTarget());
    }

    /** For tests: where his two answers are, the good one first. */
    public Vec3[] answers() {
        return new Vec3[] {more, other};
    }

    private void begin(Move m) {
        holding.forEach(Conjured::finish);
        holding.clear();
        last = m == Move.IDLE ? last : m;
        go(m);
    }

    private boolean late() {
        return pieces() <= 5;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    private void hover(LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        if (tickCount % 5 == 0 || Double.isNaN(floor)) {
            floor = Arts.floor(w, position().add(0, 1, 0), 12).y;
        }
        double up = state() == Move.CHAINED || state() == Move.DYING ? floor : floor + 1.3 + 0.25 * Math.sin(tickCount * 0.06);
        Vec3 by = new Vec3(0, (up - getY()) * 0.12, 0);
        if (state() == Move.IDLE && t != null) { // he keeps his distance, and never the same side of it
            Vec3 way = t.position().subtract(position()).multiply(1, 0, 1);
            double far = way.length();
            Vec3 on = far < 1e-3 ? Vec3.ZERO : way.scale(1 / far);
            Vec3 want = on.scale(far > 12 ? 0.22 : far < 7 ? -0.2 : 0).add(on.yRot((float) Math.PI / 2).scale(tickCount / 80 % 2 == 0 ? 0.13 : -0.13));
            Vec3 next = position().add(want.scale(8));
            if (Arts.floor(w, next.add(0, 1, 0), 12).y > floor - 4) { // not off the edge
                by = by.add(want);
            }
        }
        setDeltaMovement(by);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel w = (ServerLevel) level();
        LivingEntity t = getTarget();
        bar.setProgress(getHealth() / getMaxHealth());
        rest--;
        askRest--;
        hooksRest--;
        ringsRest--;
        ground.tick();
        below.tick();
        hover(t);
        alone = t == null || !t.isAlive() || horizontal(t) > 70 ? alone + 1 : 0;
        if (alone > 500) {
            discard();
            return;
        }
        breaking(w);
        switch (state()) {
            case IDLE -> choose(w, t);
            case COME -> {
                if (ticks % 4 == 0) {
                    w.sendParticles(Spark.glow(VIOLET, 2), getX(), getY() + 2.5, getZ(), 8, 1.8, 1.8, 1.8, 0.02);
                }
                over(COME, 10);
            }
            case SHARDS -> shards(w, t);
            case ASK -> ask(w);
            case RINGS -> {
                for (int k : TOLLS) {
                    if (ticks == k) {
                        playSound(Sounds.GONG.get(), 4, Sounds.near(1.4f));
                        ground.ring(new Vec3(getX(), floor, getZ()), late() ? 0.66 : 0.56, 30, 0.7f);
                    }
                }
                over(RINGS, 16);
            }
            case STEP -> {
                if (ticks == STEP / 2 && t != null) {
                    step(w, t);
                }
                over(STEP, 4);
            }
            case WALL -> over(WALL, 14);
            case HOOKS -> over(HOOKS, 14);
            case CHAINED -> {
                if (ticks % 10 == 0) {
                    playSound(SoundEvents.CHAIN_STEP, 3, 0.5f);
                    w.sendParticles(Spark.glow(EMBER, 2), getX(), floor + 0.2, getZ(), 12, 1.6, 0.1, 1.6, 0.05);
                }
                if (ticks >= CHAINED) {
                    tell("entity.ssbleach.kudaki.free");
                    playSound(SoundEvents.CHAIN_BREAK, 4, 0.5f);
                    rest = 10;
                    begin(Move.STEP);
                }
            }
            default -> { }
        }
    }

    private void over(int at, int then) {
        if (ticks >= at) {
            rest = late() ? then * 2 / 3 : then;
            begin(Move.IDLE);
        }
    }

    /** One for every tenth of him that's gone. The last tenth he has to do himself. */
    private void breaking(ServerLevel w) {
        int left = Math.max(0, Math.min(9, (int) Math.ceil(getHealth() / getMaxHealth() * 10 - 1.001)));
        if (left < pieces()) {
            int was = pieces();
            entityData.set(PIECES, left);
            due |= (was + 2) / 3 != (left + 2) / 3;
            playSound(SoundEvents.GLASS_BREAK, 4, 0.6f);
            playSound(Sounds.MASK_CRACK.get(), 3, 1.3f);
            w.sendParticles(Spark.glow(PALE, 2.6f), getX(), getY() + 3.2, getZ(), 40, 1.4, 1.4, 1.4, 0.25);
            if (!due) {
                tellAll("entity.ssbleach.kudaki.piece", left);
            }
        }
        if (due && state() == Move.IDLE) {
            due = false;
            start(Move.CHAINED, getTarget());
        }
    }

    private void choose(ServerLevel w, LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        face(t.position(), 10);
        if (rest > 0) {
            return;
        }
        double far = horizontal(t);
        if (askRest <= 0) {
            askRest = late() ? 360 : 440;
            start(Move.ASK, t);
        } else if (far < 4.5 && last != Move.STEP) {
            start(Move.STEP, t);
        } else if (late() && ringsRest <= 0) {
            ringsRest = 380;
            start(Move.RINGS, t);
        } else if (hooksRest <= 0) {
            hooksRest = 300;
            start(Move.HOOKS, t);
        } else {
            start(last == Move.SHARDS ? Move.WALL : Move.SHARDS, t);
        }
    }

    private void start(Move m, LivingEntity t) {
        ServerLevel w = (ServerLevel) level();
        if (Double.isNaN(floor)) {
            floor = Arts.floor(w, position().add(0, 1, 0), 12).y;
        }
        begin(m);
        switch (m) {
            case SHARDS -> {
                aimed.clear();
                playSound(Sounds.CERO_CHARGE.get(), 3, Sounds.near(1.4f));
            }
            case WALL -> wall(t);
            case ASK -> {
                List<LivingEntity> all = near(position(), 40);
                Vec3 c = t != null ? t.position() : all.isEmpty() ? position().add(forward().scale(6)) : all.get(0).position();
                double a = random.nextDouble() * Math.PI * 2;
                for (int go = 0; go < 8; go++, a += Math.PI / 8) { // both of them have to be somewhere you can stand
                    more = Arts.floor(w, c.add(Math.cos(a) * 6.5, 2, Math.sin(a) * 6.5), 10);
                    other = Arts.floor(w, c.add(-Math.cos(a) * 6.5, 2, -Math.sin(a) * 6.5), 10);
                    if (Math.abs(more.y - c.y) < 3 && Math.abs(other.y - c.y) < 3 && solid(w, more) && solid(w, other)) {
                        break;
                    }
                }
                Conjured.make(w, Conjured.Kind.MARK, more.add(0, 0.06, 0), 0, null, ASK_LANDS, (float) STAND, null).painted(VIOLET, PALE, 0);
                Conjured.make(w, Conjured.Kind.MARK, other.add(0, 0.06, 0), 0, null, ASK_LANDS, (float) STAND, null).painted(GOLD, 0xFFFFFF, 0);
                tell("entity.ssbleach.kudaki.ask." + asked++ % 3);
                playSound(Sounds.HEARTBEAT.get(), 4, 0.7f);
            }
            case HOOKS -> {
                tell("entity.ssbleach.kudaki.hooks");
                playSound(SoundEvents.CHAIN_FALL, 4, 0.4f);
            }
            case CHAINED -> {
                tell("entity.ssbleach.kudaki.pulled");
                playSound(Sounds.BIND.get(), 4, Sounds.near(0.5f));
                playSound(SoundEvents.CHAIN_PLACE, 4, 0.4f);
                Vec3 at = new Vec3(getX(), floor, getZ());
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5 + 0.3;
                    Vec3 foot = at.add(Math.cos(a) * 4.6, 0, Math.sin(a) * 4.6), up = at.add(Math.cos(a) * 0.5, 2.8, Math.sin(a) * 0.5);
                    Conjured c = Conjured.make(w, Conjured.Kind.CHAIN, foot, 0, this, CHAINED, 0.2f, k -> isAlive() && state() == Move.CHAINED).painted(0xFFFFFF, 0, 1);
                    c.point(up.subtract(foot).normalize(), (float) up.distanceTo(foot));
                    holding.add(c);
                }
                holding.add(Conjured.make(w, Conjured.Kind.WEAK, at.add(0, 0.1, 0), 0, this, CHAINED, 2.6f, k -> isAlive() && state() == Move.CHAINED));
            }
            default -> { }
        }
        if (m == Move.HOOKS) {
            int chains = Ground.art("chains");
            for (int i = 0; i < 5; i++) {
                int n = i;
                next.add(() -> {
                    for (LivingEntity e : near(position(), 40)) {
                        below.spot(e.position().add(e.getDeltaMovement().multiply(1, 0, 1).scale(n % 2 == 0 ? 0 : 7)), 2, 0, 17, 0.55f, chains);
                    }
                });
            }
        }
    }

    private final List<Runnable> next = new ArrayList<>();
    private final List<Vec3> aimed = new ArrayList<>();

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !next.isEmpty()) {
            if (state() != Move.HOOKS) {
                next.clear();
            } else if (ticks % 13 == 2) {
                next.remove(0).run();
            }
        }
    }

    private static boolean solid(ServerLevel w, Vec3 p) {
        return w.getBlockState(net.minecraft.core.BlockPos.containing(p).below()).blocksMotion();
    }

    /** They go out in a fan, wait, and come back the same way. */
    private void shards(ServerLevel w, LivingEntity t) {
        if (ticks == 4) {
            Vec3 on = t == null ? forward() : t.position().subtract(position()).multiply(1, 0, 1).normalize();
            int n = Math.max(3, pieces());
            for (int i = 0; i < n; i++) {
                Vec3 dir = on.yRot((float) Math.toRadians((i - (n - 1) / 2.0) * (n > 6 ? 15 : 19)));
                aimed.add(dir);
                Vec3 low = new Vec3(getX(), floor + 0.12, getZ());
                Conjured.make(w, Conjured.Kind.BEAM, low, 0, this, SHARDS_OUT - 4, 0.09f, null).painted(VIOLET, PALE, 24).point(dir, 24);
            }
        }
        if (ticks == SHARDS_OUT) {
            playSound(Sounds.SLASH_HEAVY.get(), 3, Sounds.near(1.5f));
            Vec3 mid = new Vec3(getX(), floor + 1.1, getZ());
            for (Vec3 dir : aimed) {
                Set<UUID> hit = new HashSet<>();
                Conjured.make(w, Conjured.Kind.ORB, mid, 0, null, SHARDS - SHARDS_OUT, 0.5f, k -> {
                    if (!isAlive()) {
                        return false;
                    }
                    int n = k.tickCount, back = SHARDS_BACK - SHARDS_OUT;
                    double d = n < 14 ? 24 * n / 14.0 : n < back ? 24 : 24 * (1 - (n - back) / 14.0);
                    if (n == back) {
                        hit.clear();
                    }
                    Vec3 p = mid.add(dir.scale(Math.max(0, d)));
                    k.setPos(p);
                    if (n % 2 == 0) {
                        w.sendParticles(Spark.glow(VIOLET, 1.8f), p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.02);
                    }
                    for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(0.9, 1.1, 0.9), this::fair)) {
                        if (hit.add(e.getUUID())) {
                            strike(e, 0.65f, 0.4, 0.2);
                        }
                    }
                    return d >= 0;
                }).painted(VIOLET, PALE, 1);
            }
        }
        over(SHARDS, 14);
    }

    /** There's one in everybody. This one comes at you, and there's always a way through. */
    private void wall(LivingEntity t) {
        Vec3 on = t == null ? forward() : t.position().subtract(position()).multiply(1, 0, 1).normalize(), side = on.yRot((float) Math.PI / 2);
        tell("entity.ssbleach.kudaki.wall");
        int gap = random.nextInt(5) - 2, ice = Ground.art("ice");
        for (int row = 0; row < 8; row++) {
            Vec3 c = new Vec3(getX(), floor, getZ()).add(on.scale(3 + 3.1 * row));
            for (int i = -5; i <= 5; i++) {
                if (i != gap) {
                    ground.spot(c.add(side.scale(i * 3)), 1.55, 4 + row * 6, 20, 0.7f, ice);
                }
            }
            gap = Math.max(-4, Math.min(4, gap + random.nextInt(3) - 1));
        }
    }

    /** The two answers. More of what you've got is the only one it was ever any good at. */
    private void ask(ServerLevel w) {
        if (ticks < ASK_LANDS && ticks % 3 == 0) {
            w.sendParticles(Spark.glow(VIOLET, 1.6f), more.x, more.y + 0.4, more.z, 5, 1.2, 0.5, 1.2, 0.03);
            w.sendParticles(Spark.glow(GOLD, 1.6f), other.x, other.y + 0.4, other.z, 5, 1.2, 0.5, 1.2, 0.03);
        }
        if (ticks == ASK_LANDS) {
            playSound(Sounds.ULTIMATE.get(), 4, Sounds.near(1.2f));
            Conjured.make(w, Conjured.Kind.RIPPLE, other.add(0, 0.1, 0), 0, null, 18, 26, null).painted(GOLD, 0xFFFFFF, 1);
            for (LivingEntity e : near(position(), 44)) {
                double good = e.position().subtract(more).horizontalDistance(), bad = e.position().subtract(other).horizontalDistance();
                if (good <= STAND + 0.3) {
                    e.heal(e.getMaxHealth() * 0.2f);
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1, false, false, true));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false, true));
                    w.sendParticles(Spark.glow(PALE, 2), e.getX(), e.getY() + 1, e.getZ(), 24, 0.4, 0.7, 0.4, 0.06);
                } else {
                    strike(e, bad <= STAND + 0.3 ? 1.6f : 0.9f, 0.8, 0.5);
                    if (bad <= STAND + 0.3) {
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0, false, false, true));
                    }
                }
            }
        }
        over(ASK, 12);
    }

    private void step(ServerLevel w, LivingEntity t) {
        for (int go = 0; go < 10; go++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 p = Arts.floor(w, t.position().add(Math.cos(a) * 10, 2, Math.sin(a) * 10), 8);
            if (solid(w, p) && Math.abs(p.y - t.getY()) < 5 && w.noCollision(this, getBoundingBox().move(p.add(0, 1.3, 0).subtract(position())))) {
                w.sendParticles(Spark.glow(VIOLET, 2.4f), getX(), getY() + 2, getZ(), 40, 0.6, 1.4, 0.6, 0.1);
                teleportTo(p.x, p.y + 1.3, p.z);
                floor = p.y;
                w.sendParticles(Spark.glow(PALE, 2.4f), getX(), getY() + 2, getZ(), 40, 0.6, 1.4, 0.6, 0.1);
                playSound(Sounds.FLASH_STEP.get(), 3, 0.7f);
                face(t.position(), 360);
                return;
            }
        }
    }

    private void tell(String key) {
        tellAll(key);
    }

    private void tellAll(String key, Object... with) {
        if (level() instanceof ServerLevel w) {
            w.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).forEach(p -> p.displayClientMessage(Component.translatable(key, with), true));
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || state() == Move.COME && !s.is(DamageTypes.GENERIC_KILL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        float how = state() == Move.CHAINED ? OPEN : pieces() > 0 ? HELD + (1 - HELD) * (9 - pieces()) / 9 : 1;
        boolean hurt = super.hurt(s, s.is(DamageTypes.GENERIC_KILL) ? amount : Might.felt(this, s, Might.KUDAKI) * amount * how);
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
        entityData.set(PIECES, 0);
        ground.clear();
        below.clear();
        Room.beaten(w);
        for (UUID id : fighters) {
            if (w.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, Nine.TENTH, 1);
                Realms.mark(p, "kudaki");
                p.sendSystemMessage(Component.translatable("entity.ssbleach.kudaki.beaten"));
                Nine.book(p, "kudaki/the_tenth");
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel w) {
            if (deathTime == 24 || deathTime == 66) {
                w.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.kudaki.last." + (deathTime == 24 ? 0 : 1)).withStyle(k -> k.withColor(PALE).withItalic(true))));
            }
            if (deathTime % 8 == 0) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.5f + deathTime * 0.007f);
                w.sendParticles(Spark.glow(deathTime % 16 == 0 ? GOLD : PALE, 2.4f), getX(), getY() + 1 + 0.03 * deathTime, getZ(), 14, 0.7, 1.2, 0.7, 0.08);
            }
            if (deathTime >= DYING && !isRemoved()) {
                w.sendParticles(Spark.glow(PALE, 5), getX(), getY() + 2.4, getZ(), 120, 1.6, 2.2, 1.6, 0.22);
                playSound(SoundEvents.CHAIN_BREAK, 5, 0.4f);
                playSound(SoundEvents.BEACON_DEACTIVATE, 4, 1.2f);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide) {
            ground.clear();
            below.clear();
            holding.forEach(Conjured::discard);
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
    public boolean causeFallDamage(float a, float b, DamageSource s) {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 1.6f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("pieces", pieces());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(PIECES, t.contains("pieces") ? t.getInt("pieces") : 9);
        setNoGravity(true);
    }
}
