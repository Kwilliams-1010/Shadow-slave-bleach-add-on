package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.realm.Realms;
import com.ssbleach.watch.LongWatch;
import com.ssbleach.watch.Shaft;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Meridian, captain of the Long Watch, who hasn't slept since the voice came. Her mirror gives back what you give it, and her own light is the one thing she can't look at. */
public final class Meridian extends Fighter {
    public enum Move { STALK, VOLLEY, DRAW, LOOSE, MIRROR, SWEEP, BASH, DAZZLED, CLOSED, DYING }

    public static final int VOLLEY_FROM = 14, VOLLEY = 40, DRAW = 34, LOCKED = 7, LOOSE = 16, MIRROR = 80, SWEEP_FROM = 20, SWEEP = 120, BASH_HIT = 9, BASH = 24, DAZZLED = 90, CLOSED = 110, DYING = 60;
    /** While she's dazzled everything hurts her this much more. The mirror lets this share through, and gives this share back, up to a limit. */
    static final float DAZZLED_BONUS = 1.4f, THROUGH = 0.2f, BACK = 0.5f, BACK_MOST = 18;
    private static final int ROSE = 0xFFB0C4, WHITE = 0xFFF4F6;

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.meridian"), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Set<UUID> fighters = new HashSet<>();
    private int volleyRest = 30, drawRest = 60, mirrorRest = 130, sweepRest = 260, bashRest = 20, dashRest = 40, closedRest = 0, alone, side = 1;
    private float turned;
    private boolean second;
    private Vec3 aim = new Vec3(0, 0, 1);
    private Conjured line;

    public Meridian(EntityType<? extends Meridian> type, Level level) {
        super(type, level);
        xpReward = 480;
        setMaxUpStep(1.1f);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 980).add(Attributes.ATTACK_DAMAGE, 34).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 13);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** Her light's all the way open, and she isn't hiding from it: a Bankai has something to meet. */
    public boolean shows() {
        return second && !isInvisible() && !isDeadOrDying() && switch (state()) {
            case STALK, VOLLEY, DRAW, LOOSE, BASH -> true;
            default -> false;
        };
    }

    /** Somebody's sky went over hers. */
    public void shut() {
        if (!isDeadOrDying()) {
            tell("entity.ssbleach.meridian.dazzled");
            begin(Move.DAZZLED);
        }
    }

    /** For tests: makes her do one thing now. */
    public void now(Move m) {
        begin(m);
    }

    private void begin(Move m) {
        if (line != null) {
            line.finish();
            line = null;
        }
        if (m != Move.CLOSED) {
            setInvisible(false);
        }
        go(m);
    }

    private float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private Vec3 string() {
        return position().add(forward().scale(1)).add(0, 2.2, 0);
    }

    private void still() {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
    }

    private void dash(Vec3 way, double speed) {
        getNavigation().stop();
        setDeltaMovement(way.x * speed, 0.12, way.z * speed);
        hasImpulse = true;
        playSound(Sounds.GALE.get(), 1.6f, Sounds.near(1.2f));
        ((ServerLevel) level()).sendParticles(Spark.glow(ROSE, 1.8f), getX(), getY() + 1.4, getZ(), 12, 0.3, 0.8, 0.3, 0.02);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity t = getTarget();
        volleyRest--;
        drawRest--;
        mirrorRest--;
        sweepRest--;
        bashRest--;
        dashRest--;
        closedRest--;
        if (!second && getHealth() < getMaxHealth() * 0.55f && state() != Move.DAZZLED) {
            second = true;
            closedRest = 0;
        }
        if (com.ssbleach.zanpakuto.Clash.in(this)) { // she has something else to push against
            still();
            return;
        }
        if (LongWatch.strayed(sl, position())) {
            Vec3 l = LongWatch.lens(sl);
            teleportTo(l.x + 4, l.y - 2.9, l.z + 4);
        }
        alone = t == null || !t.isAlive() || horizontal(t) > 90 ? alone + 1 : 0;
        if (alone > 500) {
            discard();
            return;
        }
        switch (state()) {
            case STALK -> stalk(sl, t);
            case VOLLEY -> {
                still();
                if (t != null) {
                    face(t.position(), 14);
                }
                int times = second ? 4 : 3;
                if (t != null && ticks >= VOLLEY_FROM && ticks < VOLLEY_FROM + times * 6 && (ticks - VOLLEY_FROM) % 6 == 0) { // fans, each a little out of step with the last
                    int n = (ticks - VOLLEY_FROM) / 6;
                    Vec3 from = string(), to = t.getBoundingBox().getCenter().subtract(from).normalize();
                    for (int i = -2; i <= 2; i++) {
                        Shaft.loose(sl, this, from, to.yRot((i + (n & 1) * 0.5f) * 0.17f), 1.5, power() * 0.45f, ROSE, false, this::fair);
                    }
                    playSound(SoundEvents.ARROW_SHOOT, 2, 0.9f + n * 0.1f);
                }
                if (ticks >= VOLLEY) {
                    volleyRest = second ? 60 : 95;
                    begin(Move.STALK);
                }
            }
            case DRAW -> {
                still();
                Vec3 from = string();
                if (t != null && ticks < DRAW - LOCKED) { // her aim follows you, and then it's fixed
                    face(t.position(), 14);
                    aim = t.getBoundingBox().getCenter().subtract(string()).normalize();
                }
                Vec3 end = sl.clip(new ClipContext(from, from.add(aim.scale(48)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
                if (line == null || line.isRemoved()) {
                    line = Conjured.make(sl, Conjured.Kind.BEAM, from, 0, this, 200, 0.035f, null).painted(ROSE, WHITE, 4);
                }
                line.setPos(from);
                line.point(aim, (float) from.distanceTo(end));
                gather(sl, from, ticks / (float) DRAW, ROSE, 0.45f);
                if (ticks == DRAW - LOCKED) {
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 1.9f);
                }
                if (ticks >= DRAW) {
                    begin(Move.LOOSE);
                    shot(sl, from);
                }
            }
            case LOOSE -> {
                still();
                if (ticks < 5) {
                    beam(sl, string(), aim, 48, 0.3f, ROSE, power() * 1.35f);
                }
                if (ticks >= LOOSE) {
                    drawRest = second ? 110 : 160;
                    begin(Move.STALK);
                }
            }
            case MIRROR -> {
                if (t != null) {
                    face(t.position(), 4.5f); // slowly: you can get round it
                    if (ticks % 10 == 0 && horizontal(t) > 4) {
                        getNavigation().moveTo(t, 0.6);
                    }
                }
                if (ticks % 5 == 0) {
                    Vec3 m = position().add(forward().scale(0.9)).add(0, 1.9, 0);
                    sl.sendParticles(Spark.glow(WHITE, 1.4f), m.x, m.y, m.z, 2, 0.35, 0.4, 0.35, 0.01);
                }
                if (ticks >= MIRROR) {
                    mirrorRest = second ? 170 : 230;
                    begin(t != null && horizontal(t) < 4 ? Move.BASH : Move.STALK);
                }
            }
            case SWEEP -> {
                still();
                if (ticks == 1 && t != null) {
                    face(t.position(), 360);
                    turned = getYRot() + 50 * side; // it starts to one side of you and goes the long way round
                    tell("entity.ssbleach.meridian.sweeps");
                }
                Vec3 from = position().add(0, 2.9, 0);
                if (ticks < SWEEP_FROM) {
                    gather(sl, from, ticks / (float) SWEEP_FROM, ROSE, 0.9f);
                } else {
                    turned += side * 3.7f;
                    Vec3 d = new Vec3(0, -0.055, 0).add(Vec3.directionFromRotation(0, turned)).normalize();
                    setYRot(turned);
                    yBodyRot = yHeadRot = turned;
                    beam(sl, from, d, 30, 0.42f, ROSE, power() * 0.7f);
                }
                if (ticks >= SWEEP) {
                    side = -side;
                    sweepRest = second ? 330 : 420;
                    begin(Move.STALK);
                }
            }
            case BASH -> {
                if (t != null && ticks < BASH_HIT - 2) {
                    face(t.position(), 18);
                }
                if (ticks == BASH_HIT - 3) {
                    Vec3 f = forward().scale(0.6);
                    setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                }
                if (ticks == BASH_HIT) {
                    playSound(Sounds.CLASH.get(), 2, Sounds.near(0.6f));
                    near(position().add(forward().scale(1.6)), 2.1).forEach(e -> strike(e, 0.95f, 1.5, 0.35));
                }
                if (ticks >= BASH) {
                    bashRest = 45;
                    begin(Move.STALK);
                }
            }
            case DAZZLED -> {
                still();
                if (ticks % 5 == 0) {
                    sl.sendParticles(Spark.glow(WHITE, 1.6f), getX(), getY() + 3.1, getZ(), 4, 0.4, 0.3, 0.4, 0.05);
                }
                if (ticks >= DAZZLED) {
                    drawRest = Math.max(drawRest, 60);
                    begin(Move.STALK);
                }
            }
            case CLOSED -> closed(sl, t);
            default -> { }
        }
    }

    private void stalk(ServerLevel sl, LivingEntity t) {
        if (t == null || !t.isAlive()) {
            getNavigation().stop();
            return;
        }
        double far = horizontal(t);
        face(t.position(), 11);
        getLookControl().setLookAt(t, 30, 30);
        boolean sees = getSensing().hasLineOfSight(t);
        if (second && closedRest <= 0) {
            tell("entity.ssbleach.meridian.closes");
            playSound(SoundEvents.CANDLE_EXTINGUISH, 3, 0.5f);
            begin(Move.CLOSED);
        } else if (sweepRest <= 0 && far < 28) {
            playSound(SoundEvents.BEACON_POWER_SELECT, 3, 0.7f);
            begin(Move.SWEEP);
        } else if (far < 3.4 && bashRest <= 0) {
            begin(Move.BASH);
        } else if (mirrorRest <= 0 && far < 11) {
            playSound(SoundEvents.ARMOR_EQUIP_CHAIN, 2, 0.6f);
            begin(Move.MIRROR);
        } else if (sees && drawRest <= 0 && far > 4) {
            playSound(SoundEvents.CROSSBOW_LOADING_START, 2, 0.6f);
            begin(Move.DRAW);
        } else if (sees && volleyRest <= 0 && far > 3) {
            begin(Move.VOLLEY);
        } else if (dashRest <= 0 && far < 5.5 && onGround()) {
            dashRest = 55;
            Vec3 away = position().subtract(t.position()).multiply(1, 0, 1).normalize().yRot(side * 0.6f);
            dash(away, 1.25);
        } else if (tickCount % 7 == 0) {
            if (random.nextInt(9) == 0) {
                side = -side;
            }
            Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize(), to = sees ? t.position().add(out.yRot(side * 0.5f).scale(9)) : t.position();
            getNavigation().moveTo(to.x, getY(), to.z, sees ? 0.95 : 1.25);
        }
    }

    /** The long shot. If the great lens is where it lands, it comes straight back into her eye. */
    private void shot(ServerLevel sl, Vec3 from) {
        playSound(Sounds.CERO.get(), 3, Sounds.near(1.5f));
        Vec3 lens = LongWatch.lens(sl), end = sl.clip(new ClipContext(from, from.add(aim.scale(48)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        if (lens != null && end.multiply(1, 0, 1).distanceTo(lens.multiply(1, 0, 1)) < 1.5 && Math.abs(end.y - lens.y) < 3) {
            dazzle(sl, end);
        }
    }

    private void dazzle(ServerLevel sl, Vec3 end) {
        Conjured.make(sl, Conjured.Kind.BEAM, end, 0, null, 12, 0.7f, null).painted(WHITE, 0xFFFFFF, 1).point(position().add(0, 3, 0).subtract(end).normalize(), (float) end.distanceTo(position().add(0, 3, 0)));
        sl.sendParticles(Spark.glow(0xFFFFFF, 5), end.x, end.y, end.z, 24, 0.4, 0.4, 0.4, 0.3);
        sl.sendParticles(Spark.glow(ROSE, 4), getX(), getY() + 3, getZ(), 24, 0.4, 0.4, 0.4, 0.2);
        playSound(SoundEvents.GLASS_BREAK, 4, 0.7f);
        tell("entity.ssbleach.meridian.dazzled");
        begin(Move.DAZZLED);
    }

    /** She shuts her eye, and there's no light left. The arrows still come: each gives itself away with a glint first. */
    private void closed(ServerLevel sl, LivingEntity t) {
        if (ticks == 1) {
            setInvisible(true);
            sl.players().stream().filter(p -> p.distanceToSqr(this) < 48 * 48).forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, CLOSED - 10, 0, false, false)));
            sl.sendParticles(Spark.glow(0x2A2440, 4), getX(), getY() + 1.8, getZ(), 40, 0.6, 1.2, 0.6, 0.05);
        }
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (t != null && ticks >= 20 && ticks < CLOSED - 20 && ticks % 14 == 6) {
            double a = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 2; i++) {
                Vec3 at = t.position().add(Math.cos(a + i * 2.2) * 9, 2 + random.nextDouble() * 2, Math.sin(a + i * 2.2) * 9);
                sl.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 2, 1.6f);
                Conjured.make(sl, Conjured.Kind.ORB, at, 0, null, 15, 0.16f, k -> {
                    if (k.tickCount == 14 && isAlive() && t.isAlive()) {
                        Shaft.loose(sl, this, k.position(), t.getBoundingBox().getCenter().subtract(k.position()).normalize(), 2.2, power() * 0.55f, ROSE, false, this::fair);
                    }
                    return true;
                }).painted(ROSE, WHITE, 0);
            }
        }
        if (ticks >= CLOSED) {
            closedRest = 620;
            setInvisible(false);
            if (t != null) { // and there she is, behind you
                Vec3 back = Vec3.directionFromRotation(0, t.getYRot()).scale(-5);
                for (int i = 0; i < 8; i++) {
                    Vec3 to = t.position().add(back.yRot(i * 0.8f));
                    if (sl.noCollision(this, getDimensions(getPose()).makeBoundingBox(to.add(0, 0.1, 0))) && !LongWatch.strayed(sl, to)) {
                        teleportTo(to.x, to.y, to.z);
                        break;
                    }
                }
                face(t.position(), 360);
            }
            sl.sendParticles(Spark.glow(ROSE, 3), getX(), getY() + 2, getZ(), 40, 0.5, 1.2, 0.5, 0.08);
            playSound(Sounds.FIRE.get(), 2, Sounds.near(0.6f));
            begin(Move.STALK);
        }
    }

    private void tell(String key) {
        if (level() instanceof ServerLevel sl) {
            sl.players().stream().filter(p -> p.distanceToSqr(this) < 64 * 64).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || state() == Move.CLOSED && !s.is(DamageTypes.GENERIC_KILL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (level() instanceof ServerLevel sl && state() == Move.MIRROR && s.getEntity() instanceof LivingEntity by && by != this) {
            Vec3 at = s.getSourcePosition() != null ? s.getSourcePosition() : by.position();
            if (at.subtract(position()).multiply(1, 0, 1).normalize().dot(forward()) > 0.25) {
                Vec3 m = position().add(forward().scale(0.9)).add(0, 1.9, 0);
                sl.sendParticles(Spark.shard(WHITE, 1.6f), m.x, m.y, m.z, 10, 0.3, 0.4, 0.3, 0.1);
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 2, 0.6f);
                if (!s.is(DamageTypes.THORNS)) {
                    by.hurt(damageSources().thorns(this), Math.min(BACK_MOST, amount * BACK));
                }
                amount *= THROUGH;
            }
        }
        boolean hurt = super.hurt(s, Might.felt(this, s, Might.MERIDIAN) * (state() == Move.DAZZLED ? amount * DAZZLED_BONUS : amount));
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
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        begin(Move.DYING);
        LongWatch.beaten(sl);
        for (UUID id : fighters) {
            if (sl.getPlayerByUUID(id) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                ShadowSlaveApi.grantMemory(p, LongWatch.BOW, 1);
                Realms.mark(p, "meridian");
                p.sendSystemMessage(Component.translatable("entity.ssbleach.meridian.beaten"));
                try {
                    var id2 = SsBleach.id("meridian/the_last_entry");
                    LoreBooks.Book b = LoreBooks.get(id2);
                    if (b != null && !LoreBooks.hasSeen(p, id2)) {
                        ItemStack k = LoreBooks.stack(b);
                        if (!p.getInventory().add(k)) {
                            p.drop(k, false);
                        }
                    }
                } catch (LinkageError changed) {
                    SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from Meridian", changed);
                }
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            if (deathTime % 4 == 0) {
                sl.sendParticles(Spark.glow(ROSE, 1.8f), getX(), getY() + 2.6, getZ(), 4, 0.3, 0.4, 0.3, 0.02);
            }
            if (deathTime >= DYING && !isRemoved()) {
                sl.sendParticles(Spark.glow(ROSE, 3), getX(), getY() + 1.4, getZ(), 60, 0.6, 1, 0.6, 0.08);
                playSound(SoundEvents.CANDLE_EXTINGUISH, 3, 0.6f);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(RemovalReason why) {
        if (line != null) {
            line.discard();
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
        return 1.6f;
    }

    @Override
    public float getVoicePitch() {
        return 0.9f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState s) {
        playSound(SoundEvents.ARMOR_EQUIP_CHAIN, 0.3f, 0.8f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("second", second);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        second = t.getBoolean("second");
        setInvisible(false);
    }
}
