package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Kazoe, who keeps the count. Ten lights burn in the ring behind it, and when the last one goes out, you want something solid between you. */
public final class Kazoe extends Fighter {
    public enum Move { DRIFT, SLASH, NEEDLES, RAIN, STEP, COUNT, ZERO, SPENT, TURN, DYING }

    public static final int SLASH_ONE = 11, SLASH_TWO = 21, SLASH = 34, NEEDLES_FROM = 16, NEEDLES_EVERY = 4, RAIN = 30, STEP = 12, BEAT = 11, COUNT = 10 * BEAT, ZERO = 14, SPENT = 80, TURN = 90, DYING = 60;
    /** Worn out, everything hurts it this much more. */
    static final float SPENT_BONUS = 1.4f, HEALS = 0.25f, BREAKS = 0.033f;
    static final double REACH = 34;
    private static final int GOLD = 0xFFCE70, WHITE = 0xFFF6DC;

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.kazoe"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    private int slashRest = 30, needleRest = 40, rainRest = 110, countRest = 260, stepRest = 60, alone, side = 1;
    private boolean turned, second;
    private float broke;
    private Vec3 aim = new Vec3(0, 0, 1);

    public Kazoe(EntityType<? extends Kazoe> type, Level level) {
        super(type, level);
        xpReward = 420;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 820).add(Attributes.ATTACK_DAMAGE, 30).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 12);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    private boolean fierce() {
        return second;
    }

    /** For tests: starts the count at once. */
    public void countNow() {
        go(Move.COUNT);
    }

    private Vec3 heart() {
        return position().add(0, 2.7, 0);
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(forward().scale(0.3)).add(0, state() == Move.SPENT ? 2.4 : 3.35, 0);
        return new AABB(c, c).inflate(0.55);
    }

    // ---- moving: it never touches the floor until it's worn out

    private double floor() {
        Vec3 from = position().add(0, 0.5, 0);
        return level().clip(new ClipContext(from, from.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().y;
    }

    private void drift(Vec3 to, double most, double height) {
        Vec3 way = to == null ? Vec3.ZERO : to.subtract(position()).multiply(1, 0, 1);
        double far = way.length();
        Vec3 want = far < 0.4 ? Vec3.ZERO : way.scale(Math.min(most, far * 0.2) / far);
        double up = floor() + height - getY();
        Vec3 now = getDeltaMovement();
        setDeltaMovement(now.x + (want.x - now.x) * 0.22, now.y + (Math.max(-0.35, Math.min(0.25, up * 0.18)) - now.y) * 0.3, now.z + (want.z - now.z) * 0.22);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.96));
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float a, float b, DamageSource s) {
        return false;
    }

    // ---- thinking

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity t = getTarget();
        slashRest--;
        needleRest--;
        rainRest--;
        countRest--;
        stepRest--;
        if (!second && getHealth() < getMaxHealth() * 0.55f) {
            second = true;
            countRest = Math.min(countRest, 20);
            tell("entity.ssbleach.kazoe.second");
            playSound(Sounds.GONG.get(), 4, Sounds.near(0.5f));
        }
        alone = t == null || !t.isAlive() || horizontal(t) > 90 ? alone + 1 : 0;
        if (alone > 500) {
            discard(); // it goes back to its counting
            return;
        }
        if (tickCount % 6 == 0) {
            sl.sendParticles(Spark.glow(GOLD, 1), getX(), getY() + 0.4, getZ(), 1, 0.3, 0.2, 0.3, 0.01);
        }
        switch (state()) {
            case DRIFT -> choose(sl, t);
            case SLASH -> {
                if (t != null && ticks < SLASH_TWO) {
                    face(t.position(), 13);
                    drift(horizontal(t) > 2.4 ? t.position() : null, 0.55, 0.35);
                } else {
                    drift(null, 0, 0.5);
                }
                if (ticks == SLASH_ONE || ticks == SLASH_TWO) {
                    playSound(Sounds.SLASH_HEAVY.get(), 2, Sounds.near(0.8f));
                    Vec3 f = forward();
                    near(position().add(f.scale(1.6)), 2.7).stream().filter(e -> Math.abs(e.getY() - getY()) < 3.4).forEach(e -> strike(e, ticks == SLASH_ONE ? 0.8f : 1, 0.5, 0.18));
                    int turn = ticks == SLASH_ONE ? 1 : -1;
                    for (int i = -6; i <= 6; i++) {
                        Vec3 p = position().add(f.yRot(i * 0.2f).scale(3)).add(0, 1.7 + i * 0.12 * turn, 0);
                        sl.sendParticles(Spark.glow(WHITE, 1.5f), p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
                    }
                }
                if (ticks >= SLASH) {
                    slashRest = fierce() ? 26 : 44;
                    go(Move.DRIFT);
                }
            }
            case NEEDLES -> {
                int count = fierce() ? 9 : 6;
                drift(null, 0, 1.4);
                if (t != null) {
                    face(t.position(), 12);
                }
                if (ticks == 1) {
                    for (int i = 0; i < count; i++) {
                        needle(sl, i, count);
                    }
                }
                if (ticks >= NEEDLES_FROM + count * NEEDLES_EVERY + 6) {
                    needleRest = fierce() ? 70 : 110;
                    go(Move.DRIFT);
                }
            }
            case RAIN -> {
                drift(null, 0, 1.8);
                if (ticks == 6) {
                    rain(sl, t, fierce() ? 13 : 8);
                } else if (ticks == 20 && fierce()) {
                    rain(sl, t, 8);
                }
                if (ticks >= RAIN) {
                    rainRest = fierce() ? 150 : 210;
                    go(Move.DRIFT);
                }
            }
            case STEP -> {
                drift(null, 0, 0.6);
                if (ticks == STEP / 2 && t != null) {
                    behind(sl, t);
                }
                if (ticks >= STEP) {
                    stepRest = fierce() ? 110 : 170;
                    slashRest = 0;
                    go(Move.DRIFT);
                }
            }
            case COUNT -> count(sl);
            case ZERO -> {
                drift(null, 0, 1.2);
                if (ticks == 2) {
                    zero(sl);
                }
                if (ticks >= ZERO) {
                    tell("entity.ssbleach.kazoe.spent");
                    go(Move.SPENT);
                }
            }
            case SPENT -> {
                drift(null, 0, 0);
                if (ticks >= SPENT) {
                    countRest = fierce() ? 420 : 560;
                    needleRest = Math.max(needleRest, 20);
                    go(Move.DRIFT);
                }
            }
            case TURN -> {
                drift(null, 0, 1);
                heal(getMaxHealth() * HEALS / TURN);
                gather(sl, position().add(forward().scale(0.65)).add(0, 2.1, 0), 0.4f, GOLD, 0.8f);
                if (ticks % 15 == 1) {
                    playSound(SoundEvents.SAND_BREAK, 2, 0.5f);
                }
                if (broke > getMaxHealth() * BREAKS) {
                    tell("entity.ssbleach.kazoe.broken");
                    playSound(SoundEvents.GLASS_BREAK, 4, 0.6f);
                    Vec3 g = position().add(forward().scale(0.65)).add(0, 2.1, 0);
                    sl.sendParticles(Spark.shard(GOLD, 2), g.x, g.y, g.z, 40, 0.3, 0.3, 0.3, 0.2);
                    go(Move.SPENT);
                } else if (ticks >= TURN) {
                    go(Move.DRIFT);
                }
            }
            default -> { }
        }
    }

    private void choose(ServerLevel sl, LivingEntity t) {
        if (t == null || !t.isAlive()) {
            drift(null, 0, 1);
            return;
        }
        double far = horizontal(t);
        face(t.position(), 9);
        boolean sees = getSensing().hasLineOfSight(t);
        if (!turned && getHealth() < getMaxHealth() * 0.3f) {
            turned = true;
            broke = 0;
            tell("entity.ssbleach.kazoe.turns");
            playSound(Sounds.GONG.get(), 4, Sounds.near(1.4f));
            go(Move.TURN);
        } else if (countRest <= 0) {
            tell("entity.ssbleach.kazoe.counts");
            playSound(Sounds.GONG.get(), 4, Sounds.near(0.7f));
            go(Move.COUNT);
        } else if (far < 4 && slashRest <= 0) {
            go(Move.SLASH);
        } else if (rainRest <= 0 && far < 24) {
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2, 1.3f);
            go(Move.RAIN);
        } else if (needleRest <= 0 && far > 4 && far < 32 && sees) {
            playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 2, 0.8f);
            go(Move.NEEDLES);
        } else if (stepRest <= 0 && (far > 9 || !sees)) {
            sl.sendParticles(Spark.glow(GOLD, 2.4f), getX(), getY() + 2, getZ(), 24, 0.5, 1.2, 0.5, 0.03);
            playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 0.8f);
            go(Move.STEP);
        } else {
            // It circles, and comes in when its blades are ready.
            if (random.nextInt(70) == 0) {
                side = -side;
            }
            Vec3 out = position().subtract(t.position()).multiply(1, 0, 1);
            out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            double keep = slashRest <= 6 ? 2.2 : 6.5;
            drift(t.position().add(out.yRot(side * 0.35f).scale(keep)), slashRest <= 6 ? 0.52 : 0.34, slashRest <= 6 ? 0.4 : 1);
        }
    }

    // ---- what it does

    /** One needle: it hangs in the ring with the others, then flies when its turn comes. */
    private void needle(ServerLevel sl, int i, int count) {
        double a = Math.PI * (i + 0.5) / count;
        int waits = NEEDLES_FROM + i * NEEDLES_EVERY;
        Vec3[] fly = {null};
        Conjured.make(sl, Conjured.Kind.NEEDLE, heart(), 0, this, waits + 50, 1.5f, k -> {
            LivingEntity t = getTarget();
            if (isRemoved() || !isAlive()) {
                return false;
            }
            if (k.tickCount < waits) {
                Vec3 f = forward(), s = new Vec3(-f.z, 0, f.x), at = position().add(s.scale(Math.cos(a) * 2.5)).add(0, 2.9 + Math.sin(a) * 1.9, 0).add(f.scale(-0.2));
                k.setPos(at);
                if (t != null) {
                    k.point(t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(6, 0, 6)).subtract(at).normalize(), 1);
                }
                return true;
            }
            if (fly[0] == null) {
                fly[0] = t == null ? forward() : t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(6, 0, 6)).subtract(k.position()).normalize();
                k.point(fly[0], 1);
                sl.playSound(null, k.blockPosition(), Sounds.WAVE.get(), getSoundSource(), 1.4f, Sounds.near(1.3f));
            }
            Vec3 at = k.position(), to = at.add(fly[0].scale(1.7));
            HitResult wall = sl.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, k));
            for (LivingEntity e : near(to, 2.4)) {
                if (e.getBoundingBox().inflate(0.35).clip(at, to).isPresent()) {
                    e.hurt(sl.damageSources().indirectMagic(this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5f);
                    sl.sendParticles(Spark.glow(GOLD, 2), to.x, to.y, to.z, 10, 0.2, 0.2, 0.2, 0.06);
                    return false;
                }
            }
            if (wall.getType() != HitResult.Type.MISS) {
                Vec3 p = wall.getLocation();
                sl.sendParticles(Spark.glow(GOLD, 1.6f), p.x, p.y, p.z, 8, 0.15, 0.15, 0.15, 0.05);
                sl.playSound(null, k.blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, getSoundSource(), 0.8f, 1.5f);
                return false;
            }
            k.setDeltaMovement(fly[0].scale(1.7));
            return true;
        });
    }

    /** Rings on the floor, and a moment later a needle through the middle of each. */
    private void rain(ServerLevel sl, LivingEntity t, int count) {
        Vec3 mid = t == null ? position() : t.position();
        for (int i = 0; i < count; i++) {
            double a = i * 2.4 + random.nextDouble(), r = i == 0 ? 0 : 1.6 + 1.5 * Math.sqrt(i) + random.nextDouble();
            Vec3 at = ground(sl, mid.x + Math.cos(a) * r, mid.y, mid.z + Math.sin(a) * r);
            if (at == null) {
                continue;
            }
            int falls = 24 + i % 4 * 3;
            Conjured.make(sl, Conjured.Kind.MARK, at, 0, this, falls, 1.35f, k -> !isRemoved()).painted(GOLD, 0, 0);
            Conjured.make(sl, Conjured.Kind.NEEDLE, at.add(0, 11, 0), 0, this, falls + 14, 2.2f, k -> {
                if (k.tickCount == falls - 5) {
                    k.setDeltaMovement(0, -1.7, 0);
                }
                if (k.tickCount == falls + 1) {
                    k.setDeltaMovement(Vec3.ZERO);
                    k.setPos(at.add(0, 1.3, 0));
                    sl.playSound(null, k.blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, getSoundSource(), 1.6f, 0.7f);
                    dust(sl, at, 5, 0.6);
                    near(at, 1.2).stream().filter(e -> Math.abs(e.getY() - at.y) < 2).forEach(e -> strike(e, 0.8f, 0.2, 0.4));
                }
                return !isRemoved();
            }).point(new Vec3(0, -1, 0), 1);
        }
    }

    private static Vec3 ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int h = (int) Math.floor(y) + 3; h >= y - 5; h--) {
            var s = level.getBlockState(p.set(Math.floor(x), h, Math.floor(z))).getCollisionShape(level, p);
            if (!s.isEmpty()) {
                return level.getBlockState(p.set(Math.floor(x), h + 1, Math.floor(z))).getCollisionShape(level, p).isEmpty() ? new Vec3(x, h + s.max(net.minecraft.core.Direction.Axis.Y), z) : null;
            }
        }
        return null;
    }

    /** Gone, and back again behind you. */
    private void behind(ServerLevel sl, LivingEntity t) {
        Vec3 back = Vec3.directionFromRotation(0, t.getYRot()).scale(-3.2);
        for (int i = 0; i < 8; i++) {
            Vec3 to = t.position().add(back.yRot(i * 0.7f)).add(0, 0.6, 0);
            if (sl.noCollision(this, getDimensions(getPose()).makeBoundingBox(to))) {
                teleportTo(to.x, to.y, to.z);
                face(t.position(), 360);
                setDeltaMovement(Vec3.ZERO);
                sl.sendParticles(Spark.glow(GOLD, 2.4f), to.x, to.y + 2, to.z, 24, 0.5, 1.2, 0.5, 0.03);
                playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 1.1f);
                return;
            }
        }
    }

    private void count(ServerLevel sl) {
        drift(null, 0, 2.4);
        int left = 10 - ticks / BEAT;
        if (ticks % BEAT == 0 && left > 0) {
            playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, 0.7f + (10 - left) * 0.07f);
            playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, 0.6f + (10 - left) * 0.06f);
            here(sl).forEach(p -> p.displayClientMessage(Component.translatable("entity.ssbleach.kazoe.number", left), true));
        }
        for (int i = 0; i < 3; i++) { // the sand runs up instead of down
            double a = random.nextDouble() * Math.PI * 2, r = 2 + random.nextDouble() * 5;
            sl.sendParticles(Spark.glow(GOLD, 1.2f), getX() + Math.cos(a) * r, floor() + 0.2, getZ() + Math.sin(a) * r, 0, -Math.cos(a) * 0.4, 1, -Math.sin(a) * 0.4, 0.14);
        }
        if (ticks >= COUNT) {
            go(Move.ZERO);
        }
    }

    /** Everything it can see. A column in the way is enough. */
    private void zero(ServerLevel sl) {
        Vec3 from = heart();
        Vec3 floor = new Vec3(getX(), floor() + 0.1, getZ());
        Conjured.make(sl, Conjured.Kind.RIPPLE, floor, 0, this, 24, (float) REACH, null).painted(GOLD, 0, 0);
        Conjured.make(sl, Conjured.Kind.RIPPLE, floor.add(0, 0.05, 0), 0, this, 14, 16, null).painted(WHITE, 0, 0);
        sl.sendParticles(Spark.glow(GOLD, 6), from.x, from.y, from.z, 60, 0.8, 0.8, 0.8, 0.5);
        sl.sendParticles(Spark.glow(0xFFFFFF, 4), from.x, from.y, from.z, 30, 0.4, 0.4, 0.4, 0.4);
        playSound(Sounds.CERO.get(), 6, Sounds.near(0.6f));
        playSound(Sounds.GONG.get(), 6, Sounds.near(0.5f));
        here(sl).forEach(p -> p.displayClientMessage(Component.translatable("entity.ssbleach.kazoe.zero"), true));
        for (LivingEntity e : near(position(), REACH)) {
            Vec3 mid = e.getBoundingBox().getCenter();
            if (sl.clip(new ClipContext(from, mid, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                e.hurt(cero(), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.9f);
            }
        }
    }

    private java.util.List<ServerPlayer> here(ServerLevel sl) {
        return sl.players().stream().filter(p -> p.distanceToSqr(this) < 64 * 64).toList();
    }

    private void tell(String key) {
        if (level() instanceof ServerLevel sl) {
            here(sl).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }
    }

    // ---- being hit, and ending

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        float was = getHealth();
        boolean hurt = super.hurt(s, Might.felt(this, s, Might.KAZOE) * (state() == Move.SPENT ? amount * SPENT_BONUS : amount));
        if (hurt) {
            broke += Math.max(0, was - getHealth()) / Study.lately(); // whoever hits that hard, has: what it makes of them doesn't come into it
            if (s.getEntity() instanceof ServerPlayer p) {
                fighters.add(p.getUUID());
            }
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
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        go(Move.DYING);
        setDeltaMovement(Vec3.ZERO);
        CourtOfZero.beaten(sl);
        for (UUID id : fighters) {
            // Everyone who fought gets the blade and a grain of the sand.
            if (sl.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, CourtOfZero.BLADE, 1);
                Realms.mark(p, "zero");
                p.sendSystemMessage(Component.translatable("entity.ssbleach.kazoe.beaten"));
                give(p, new ItemStack(ModItems.GRAIN_OF_ZERO.get()));
                try {
                    var id2 = SsBleach.id("kazoe/after_zero");
                    LoreBooks.Book b = LoreBooks.get(id2);
                    if (b != null && !LoreBooks.hasSeen(p, id2)) {
                        give(p, LoreBooks.stack(b));
                    }
                } catch (LinkageError changed) {
                    SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from Kazoe", changed);
                }
            }
        }
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(Spark.glow(GOLD, 2), getX(), getY() + 2, getZ(), 6, 0.6, 1.3, 0.6, 0.04);
            if (deathTime % 6 == 0) {
                playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, 1.6f - deathTime * 0.018f);
            }
            if (deathTime >= DYING && !isRemoved()) {
                sl.sendParticles(Spark.glow(GOLD, 4), getX(), getY() + 2, getZ(), 90, 0.8, 1.4, 0.8, 0.2);
                remove(RemovalReason.KILLED);
            }
        }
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
        return SoundEvents.ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.CALCITE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("turned", turned);
        t.putBoolean("second", second);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        turned = t.getBoolean("turned");
        second = t.getBoolean("second");
    }
}
