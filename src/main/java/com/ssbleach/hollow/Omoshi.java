package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Omoshi, the one at the bottom, who holds all the weight there is. It can't leave its pit. Break the locks on its wrists and it comes down to where you can reach the keyhole. */
public final class Omoshi extends Fighter {
    public enum Move { IDLE, RISE, SLAM, SWEEP, RAIN, HEAVY, TOLL, DOWN, DYING }

    public static final int RISE = 60, SLAM_HIT = 28, SLAM_FREE = 88, SLAM = 104, SWEEP_FROM = 24, SWEEP_TO = 50, SWEEP = 70, RAIN = 96, HEAVY_FROM = 22, HEAVY_TO = 88, HEAVY = 112, TOLL = 128, DOWN = 180, DYING = 100;
    public static final int[] TOLLS = {30, 58, 86};
    /** The nearest and furthest its fist comes down. */
    public static final float NEAR = 6.8f, FAR = 11.2f;
    /** What the stone lets through, how much more it feels when it's down, and how much of its health one lock is worth. */
    static final float STONE = 0.5f, OPEN = 1.25f, LOCK = 0.055f;
    private static final int EMBER = 0xFF9A3C, HOT = 0xFFE0A8;
    private static final EntityDataAccessor<Float> TO = SynchedEntityData.defineId(Omoshi.class, EntityDataSerializers.FLOAT);
    /** Which hand is in use (0 is the right), and which locks are broken. */
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(Omoshi.class, EntityDataSerializers.INT), BROKEN = SynchedEntityData.defineId(Omoshi.class, EntityDataSerializers.INT);

    private record Patch(Vec3 at, double r, int until) {
    }

    private record Wave(int from, Conjured ring, Set<UUID> hit) {
    }

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.omoshi"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_12);
    private final Set<UUID> fighters = new HashSet<>(), swept = new HashSet<>();
    private final List<Patch> patches = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private Vec3 anchor;
    private int rest = 20, heavyRest = 200, rainRest = 60, tollRest = 0, alone;
    private int slams;
    private float stuckFrom;
    private boolean second;
    private Move last = Move.IDLE;
    private Conjured lock, hole;

    public Omoshi(EntityType<? extends Omoshi> type, Level level) {
        super(type, level);
        xpReward = 600;
        noCulling = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, 41).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 13);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TO, 9f);
        entityData.define(SIDE, 0);
        entityData.define(BROKEN, 0);
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    public float reach() {
        return entityData.get(TO);
    }

    public int side() {
        return entityData.get(SIDE);
    }

    public int broken() {
        return entityData.get(BROKEN);
    }

    public void rise() {
        begin(Move.RISE);
    }

    /** For tests: makes it do one thing now. */
    public void now(Move m) {
        begin(m);
    }

    /** For tests: brings this fist down now. */
    public void now(int side) {
        entityData.set(SIDE, side);
        begin(Move.SLAM);
    }

    private void begin(Move m) {
        if (lock != null) {
            lock.discard();
            lock = null;
        }
        if (hole != null) {
            hole.discard();
            hole = null;
        }
        swept.clear();
        if (m != Move.TOLL) {
            waves.forEach(w -> w.ring().finish());
            waves.clear();
        }
        last = m == Move.IDLE ? last : m;
        go(m);
    }

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private boolean home() {
        return level().dimension() == Plummet.LEVEL;
    }

    /** Where the fist in use lands. */
    public Vec3 fist() {
        return position().add(forward().scale(reach()));
    }

    @Override
    protected AABB mask() { // the keyhole: high up, unless it's down
        Vec3 c = state() == Move.DOWN ? position().add(forward().scale(6.2)).add(0, 1.9, 0) : position().add(forward().scale(2.2)).add(0, 9, 0);
        return new AABB(c, c).inflate(1.3);
    }

    @Override
    public void move(MoverType type, Vec3 by) { // it doesn't
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        if (anchor == null) {
            anchor = position();
        }
        setPos(anchor);
        setDeltaMovement(Vec3.ZERO);
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity t = getTarget();
        rest--;
        heavyRest--;
        rainRest--;
        tollRest--;
        second |= getHealth() < getMaxHealth() * 0.5f;
        alone = t == null || !t.isAlive() || horizontal(t) > 70 ? alone + 1 : 0;
        if (alone > 500) {
            discard();
            return;
        }
        for (Iterator<Patch> i = patches.iterator(); i.hasNext();) {
            Patch p = i.next();
            if (tickCount > p.until()) {
                Plummet.cool(sl, p.at(), p.r() + 1);
                i.remove();
            }
        }
        if (tickCount % 5 == 0) { // nobody stands in the pit with it
            near(position(), 4.6).stream().filter(e -> e.getY() < getY() + 9).forEach(e -> strike(e, 0.35f, 1.6, 0.4));
        }
        switch (state()) {
            case IDLE -> choose(t);
            case RISE -> {
                if (ticks % 5 == 0) {
                    dust(sl, position().add(random.nextGaussian() * 4, 0.2, random.nextGaussian() * 4), 12, 2.5);
                }
                if (ticks >= RISE) {
                    begin(Move.IDLE);
                }
            }
            case SLAM -> slam(sl, t);
            case SWEEP -> sweep(sl, t);
            case RAIN -> rain(sl, t);
            case HEAVY -> heavy(sl);
            case TOLL -> toll(sl);
            case DOWN -> {
                if (ticks == 24) {
                    playSound(SoundEvents.ANVIL_LAND, 5, 0.35f);
                    dust(sl, position().add(forward().scale(6)), 40, 3);
                    near(position().add(forward().scale(6.5)), 3).forEach(e -> strike(e, 0.5f, 1.2, 0.4));
                }
                if (ticks >= 24 && (hole == null || hole.isRemoved())) {
                    Vec3 at = position().add(forward().scale(7));
                    hole = Conjured.make(sl, Conjured.Kind.WEAK, at.add(0, 0.3, 0), 0, this, DOWN, 3.1f, k -> isAlive() && state() == Move.DOWN);
                }
                if (ticks % 6 == 0) {
                    Vec3 at = position().add(forward().scale(8.4)).add(0, 1.8, 0);
                    sl.sendParticles(Spark.glow(HOT, 2), at.x, at.y, at.z, 4, 0.5, 0.6, 0.5, 0.04);
                }
                if (ticks >= DOWN) {
                    entityData.set(BROKEN, 0);
                    tell("entity.ssbleach.omoshi.up");
                    playSound(SoundEvents.CHAIN_PLACE, 5, 0.4f);
                    rest = 25;
                    begin(Move.IDLE);
                }
            }
            default -> { }
        }
        for (Wave w : waves) {
            wave(w);
        }
    }

    private void choose(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        face(t.position(), 3.2f);
        if (rest > 0) {
            return;
        }
        double far = horizontal(t);
        if (second && tollRest <= 0) {
            tollRest = 520;
            tell("entity.ssbleach.omoshi.tolls");
            begin(Move.TOLL);
        } else if (heavyRest <= 0) {
            heavyRest = 460;
            tell("entity.ssbleach.omoshi.heavy");
            playSound(Sounds.CERO_CHARGE.get(), 5, Sounds.near(0.5f));
            begin(Move.HEAVY);
        } else if (far > 13.5 && rainRest <= 0 || rainRest <= -260) {
            rainRest = 200;
            begin(Move.RAIN);
        } else if (far < 13.5 && last == Move.SLAM && (++slams > 1 || random.nextInt(3) == 0)) {
            slams = 0;
            playSound(SoundEvents.CHAIN_STEP, 5, 0.3f);
            begin(Move.SWEEP);
        } else if (far < 17) {
            int spare = broken() == 1 ? 1 : broken() == 2 ? 0 : 1 - side(); // the hand that's still locked
            entityData.set(SIDE, spare);
            begin(Move.SLAM);
        } else if (rainRest < 60) {
            rainRest = 200;
            begin(Move.RAIN);
        }
    }

    private void slam(ServerLevel sl, LivingEntity t) {
        if (ticks < SLAM_HIT - 9 && t != null) {
            face(t.position(), 7);
            entityData.set(TO, Mth.clamp((float) horizontal(t), NEAR, FAR));
        }
        Vec3 at = fist();
        if (ticks == SLAM_HIT - 9) {
            Conjured.make(sl, Conjured.Kind.MARK, at, 0, null, 9, 2.9f, null).painted(EMBER, HOT, 0);
        }
        if (ticks == SLAM_HIT) {
            playSound(Sounds.BLAST.get(), 4, Sounds.near(0.5f));
            playSound(SoundEvents.ANVIL_LAND, 4, 0.4f);
            dust(sl, at, 40, 3);
            sl.sendParticles(Spark.glow(EMBER, 2.4f), at.x, at.y + 0.3, at.z, 40, 1.4, 0.2, 1.4, 0.25);
            near(at, 3).forEach(e -> strike(e, 1.35f, 1, 0.6));
            if (home()) {
                double r = second ? 4.6 : 3.8;
                Plummet.crack(sl, at, r);
                patches.add(new Patch(at, r, tickCount + 520));
            }
            stuckFrom = getHealth();
            lock = Conjured.make(sl, Conjured.Kind.WEAK, at.subtract(forward().scale(0.6)).add(0, 0.05, 0), 0, this, 200, 2.9f, k -> isAlive() && state() == Move.SLAM && ticks < SLAM_FREE);
        }
        if (ticks > SLAM_HIT && ticks < SLAM_FREE && (broken() >> side() & 1) == 0) {
            if (ticks % 5 == 0) {
                sl.sendParticles(Spark.glow(HOT, 1.4f), at.x, at.y + 2.3, at.z, 3, 0.7, 0.3, 0.7, 0.03);
            }
            if (stuckFrom - getHealth() >= getMaxHealth() * LOCK) {
                entityData.set(BROKEN, broken() | 1 << side());
                playSound(SoundEvents.CHAIN_BREAK, 5, 0.5f);
                playSound(SoundEvents.ITEM_BREAK, 4, 0.5f);
                sl.sendParticles(Spark.glow(HOT, 3), at.x, at.y + 1.5, at.z, 40, 0.8, 0.8, 0.8, 0.2);
                if (broken() == 3) {
                    tell("entity.ssbleach.omoshi.falls");
                    begin(Move.DOWN);
                    return;
                }
                tell("entity.ssbleach.omoshi.lock");
                ticks = SLAM_FREE;
            }
        }
        if (ticks >= SLAM) {
            rest = second ? 12 : 26;
            begin(Move.IDLE);
        }
    }

    /** Where the arm has got to: it goes from one side right round to the other. */
    public static float swing(float t) {
        float k = Mth.clamp((t - SWEEP_FROM) / (SWEEP_TO - SWEEP_FROM), 0, 1);
        return 100 - 200 * k * k * (3 - 2 * k);
    }

    private void sweep(ServerLevel sl, LivingEntity t) {
        if (ticks < SWEEP_FROM - 6 && t != null) {
            face(t.position(), 6);
        }
        if (ticks == SWEEP_FROM) {
            playSound(Sounds.SLASH_HEAVY.get(), 5, Sounds.near(0.3f));
        }
        if (ticks > SWEEP_FROM && ticks <= SWEEP_TO) {
            float side = side() == 0 ? 1 : -1, a = swing(ticks) * side, b = swing(ticks - 1) * side;
            for (LivingEntity e : near(position(), 13)) { // low along the ground: you can jump it
                Vec3 to = e.position().subtract(position());
                float at = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot);
                if (to.horizontalDistance() > 4 && at <= Math.max(a, b) + 5 && at >= Math.min(a, b) - 5 && e.getY() < getY() + 0.75 && swept.add(e.getUUID())) {
                    strike(e, 1, 1.8, 0.5);
                }
            }
            for (int i = 0; i < 4; i++) {
                Vec3 p = position().add(Vec3.directionFromRotation(0, yBodyRot + a).scale(6 + 2 * i));
                dust(sl, p, 3, 0.7);
            }
        }
        if (ticks >= SWEEP) {
            rest = 14;
            begin(Move.IDLE);
        }
    }

    /** Weights come down out of the dark above, wherever you are and wherever you're going. */
    private void rain(ServerLevel sl, LivingEntity t) {
        if (ticks < 80 && ticks % (second ? 9 : 12) == 6) {
            List<LivingEntity> all = near(position(), 38);
            for (LivingEntity e : all.isEmpty() && t != null ? List.of(t) : all) {
                Vec3 lead = e.getDeltaMovement().multiply(1, 0, 1).scale(9), at = new Vec3(e.getX() + lead.x + random.nextGaussian() * 1.6, getY(), e.getZ() + lead.z + random.nextGaussian() * 1.6);
                Conjured.make(sl, Conjured.Kind.MARK, at, 0, null, 24, 2.1f, k -> {
                    if (k.tickCount == 10) {
                        Conjured.make(sl, Conjured.Kind.SINKER, at.add(0, 26, 0), 0, null, 60, 1.5f, w -> {
                            double down = Math.min(2.2, 0.25 + w.tickCount * 0.17);
                            if (w.getY() - down <= at.y) {
                                if (w.getDeltaMovement().y != 0) {
                                    w.setDeltaMovement(Vec3.ZERO);
                                    w.setPos(at);
                                    sl.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, getSoundSource(), 2, 0.5f);
                                    dust(sl, at, 14, 1.4);
                                    if (isAlive()) {
                                        near(at, 2.1).forEach(x -> strike(x, 0.8f, 0.5, 0.35));
                                    }
                                }
                                return w.tickCount < 50;
                            }
                            w.setDeltaMovement(0, -down, 0);
                            return true;
                        }).painted(EMBER, 0, 1);
                    }
                    return true;
                }).painted(EMBER, HOT, 0);
            }
        }
        if (ticks >= RAIN) {
            rest = 14;
            begin(Move.IDLE);
        }
    }

    /** Everything leans towards it. Something solid between you and it is the only thing that helps. */
    private void heavy(ServerLevel sl) {
        Vec3 heart = position().add(forward().scale(2)).add(0, 4.5, 0);
        if (ticks < HEAVY_TO) {
            gather(sl, heart, ticks / (float) HEAVY_TO, EMBER, 1.6f);
        }
        if (ticks > HEAVY_FROM && ticks < HEAVY_TO) {
            for (LivingEntity e : near(position(), 40)) {
                if (behind(sl, e)) {
                    continue;
                }
                Vec3 way = position().subtract(e.position()).multiply(1, 0, 1);
                double far = way.length();
                if (far > 5.5) {
                    Vec3 by = way.normalize().scale(0.052 + 0.03 * (ticks - HEAVY_FROM) / (HEAVY_TO - HEAVY_FROM));
                    e.push(by.x, e.onGround() ? 0 : -0.03, by.z);
                    e.hurtMarked = true;
                }
            }
            if (ticks % 10 == 0) {
                playSound(Sounds.HEARTBEAT.get(), 5, Sounds.near(0.4f + ticks * 0.004f));
            }
        }
        if (ticks == HEAVY_TO) {
            playSound(Sounds.CERO.get(), 5, Sounds.near(0.5f));
            Conjured.make(sl, Conjured.Kind.RIPPLE, position().add(0, 0.1, 0), 0, null, 16, 15, null).painted(EMBER, HOT, 1);
            sl.sendParticles(Spark.glow(HOT, 4), heart.x, heart.y, heart.z, 50, 1.5, 1.5, 1.5, 0.5);
            near(position(), 14).stream().filter(e -> !behind(sl, e)).forEach(e -> strike(e, 1.6f, 2.2, 0.6));
        }
        if (ticks >= HEAVY) {
            rest = 20;
            begin(Move.IDLE);
        }
    }

    private boolean behind(ServerLevel sl, LivingEntity e) {
        Vec3 from = position().add(0, 1.2, 0), to = e.position().add(0, 1.0, 0), out = to.subtract(from).multiply(1, 0, 1).normalize();
        return sl.clip(new ClipContext(from.add(out.scale(5)), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    /** Both fists, three times. Each sends a ring out along the floor. */
    private void toll(ServerLevel sl) {
        for (int k : TOLLS) {
            if (ticks == k) {
                playSound(Sounds.GONG.get(), 6, Sounds.near(0.3f));
                playSound(Sounds.BLAST.get(), 4, Sounds.near(0.6f));
                near(position().add(forward().scale(7)), 3.4).forEach(e -> strike(e, 1, 1.2, 0.5));
                Conjured ring = Conjured.make(sl, Conjured.Kind.TREMOR, position().add(0, 0.06, 0), 0, null, 56, 1, null).painted(EMBER, HOT, 4);
                waves.add(new Wave(tickCount, ring, new HashSet<>()));
            }
        }
        if (ticks >= TOLL) {
            rest = 24;
            begin(Move.IDLE);
        }
    }

    private void wave(Wave w) {
        double r = 4 + (tickCount - w.from()) * 0.62;
        if (w.ring().isRemoved() || r > 38) {
            return;
        }
        w.ring().setTall((float) r);
        for (LivingEntity e : near(position(), r + 1)) {
            double far = horizontal(e);
            if (Math.abs(far - r) < 0.75 && e.getY() < getY() + 0.45 && w.hit().add(e.getUUID())) {
                strike(e, 0.75f, 0.7, 0.5);
            }
        }
    }

    private void tell(String key) {
        if (level() instanceof ServerLevel sl) {
            sl.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || s.is(DamageTypes.HOT_FLOOR) || state() == Move.RISE && !s.is(DamageTypes.GENERIC_KILL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        boolean hurt = super.hurt(s, Might.felt(this, s, Might.OMOSHI) * (s.is(DamageTypes.GENERIC_KILL) ? amount : amount * (state() == Move.DOWN ? OPEN : STONE)));
        if (hurt && s.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
        return hurt;
    }

    @Override
    protected void actuallyHurt(DamageSource s, float amount) { // blows to a lock or the keyhole come in this way only
        super.actuallyHurt(s, amount);
        if (s.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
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
        begin(Move.DYING);
        patches.forEach(p -> Plummet.cool(sl, p.at(), p.r() + 1));
        patches.clear();
        Plummet.beaten(sl);
        for (UUID id : fighters) {
            if (sl.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, Plummet.MEMORY, 1);
                Realms.mark(p, "omoshi");
                p.sendSystemMessage(Component.translatable("entity.ssbleach.omoshi.beaten"));
                try {
                    var book = SsBleach.id("omoshi/what_i_said");
                    LoreBooks.Book b = LoreBooks.get(book);
                    if (b != null && !LoreBooks.hasSeen(p, book)) {
                        ItemStack k = LoreBooks.stack(b);
                        if (!p.getInventory().add(k)) {
                            p.drop(k, false);
                        }
                    }
                } catch (LinkageError changed) {
                    SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from Omoshi", changed);
                }
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            if (deathTime % 5 == 0) {
                sl.sendParticles(Spark.glow(EMBER, 3), getX() + random.nextGaussian() * 2.5, getY() + 3 + random.nextGaussian() * 2, getZ() + random.nextGaussian() * 2.5, 8, 0.6, 0.6, 0.6, 0.06);
                playSound(SoundEvents.CHAIN_BREAK, 3, 0.4f + deathTime * 0.005f);
            }
            if (deathTime >= DYING && !isRemoved()) {
                sl.sendParticles(Spark.glow(HOT, 5), getX(), getY() + 3, getZ(), 120, 3, 3, 3, 0.2);
                playSound(SoundEvents.BEACON_DEACTIVATE, 5, 0.5f);
                remove(RemovalReason.KILLED);
            }
        }
    }

    /** What falls from it lands where you can get at it. */
    @Override
    public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(ItemStack s, float up) {
        net.minecraft.world.entity.item.ItemEntity e = super.spawnAtLocation(s, up);
        if (e != null) {
            Vec3 at = position().add(forward().yRot((random.nextFloat() - 0.5f) * 1.2f).scale(10.5)).add(0, 0.6, 0);
            e.setPos(at.x, at.y, at.z);
        }
        return e;
    }

    @Override
    public void remove(RemovalReason why) {
        if (level() instanceof ServerLevel sl) {
            patches.forEach(p -> Plummet.cool(sl, p.at(), p.r() + 1));
        }
        patches.clear();
        waves.forEach(w -> w.ring().discard());
        if (lock != null) {
            lock.discard();
        }
        if (hole != null) {
            hole.discard();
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
        return 3;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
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
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("second", second);
        t.putInt("broken", broken());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        second = t.getBoolean("second");
        entityData.set(BROKEN, t.getInt("broken"));
        setNoGravity(true);
    }
}
