package com.ssbleach.hollow;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** The last thing a Hollow can turn into. There are very few. It has no pack, it isn't hungry, and it doesn't look twice at anybody who's beneath it. */
public final class VastoLorde extends Fighter {
    public enum Move { WALK, CUT, STEP, GATHER, CERO, RAIN }

    public static final int CUT_ONE = 7, CUT_TWO = 14, CUT_THREE = 24, CUT = 36, STEP = 7, GATHER = 22, CERO = 16, RAIN = 50;
    private static final int VIOLET = 0x9C7BFF;
    /** Only one in this many blocks. */
    private static final double ALONE = 220;

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.vasto_lorde"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private int cutRest = 10, ceroRest = 60, stepRest = 30, rainRest = 200;
    private Vec3 aim = new Vec3(0, 0, 1);
    private Move after = Move.WALK;

    public VastoLorde(EntityType<? extends VastoLorde> type, Level level) {
        super(type, level);
        xpReward = 220;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 950).add(Attributes.ATTACK_DAMAGE, 24).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 16).add(Attributes.ARMOR_TOUGHNESS, 6);
    }

    /** Where Hollows turn up anyway, but hardly ever, and never two of them. */
    public static boolean maySpawn(EntityType<? extends Monster> type, ServerLevelAccessor w, MobSpawnType why, BlockPos at, RandomSource r) {
        return checkMonsterSpawnRules(type, w, why, at, r) && (why != MobSpawnType.NATURAL || r.nextInt(3) == 0 && w.getEntitiesOfClass(VastoLorde.class, new net.minecraft.world.phys.AABB(at).inflate(ALONE), LivingEntity::isAlive).isEmpty());
    }

    @Override
    public int wildness() {
        return 5;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }
        });
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targets();
    }

    /** Anybody under Ascended is let go by, unless they start it. */
    private boolean worthIt(LivingEntity e) {
        return !(e instanceof ServerPlayer p) || PlayerSoulApi.rank(p).ordinal() >= Rank.ASCENDED.ordinal() || getLastHurtByMob() == p;
    }

    @Override
    public boolean canAttack(LivingEntity e) {
        return super.canAttack(e) && worthIt(e);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel w = (ServerLevel) level();
        LivingEntity t = getTarget();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setVisible(t instanceof Player);
        cutRest--;
        ceroRest--;
        stepRest--;
        rainRest--;
        float hits = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        switch (state()) {
            case WALK -> {
                if (t == null || !t.isAlive()) {
                    return;
                }
                double far = horizontal(t);
                boolean sees = getSensing().hasLineOfSight(t);
                getLookControl().setLookAt(t, 40, 40);
                if (getHealth() < getMaxHealth() * 0.5f && rainRest <= 0 && far < 24) {
                    getNavigation().stop();
                    rainRest = 420;
                    playSound(Sounds.HOLLOW_VOICE.get(), 4, 0.5f);
                    go(Move.RAIN);
                } else if (far < 3.6 && cutRest <= 0) {
                    getNavigation().stop();
                    go(Move.CUT);
                } else if (sees && ceroRest <= 0 && far > 7 && far < 34) {
                    getNavigation().stop();
                    aim = t.getBoundingBox().getCenter().subtract(hand()).normalize();
                    playSound(Sounds.CERO_CHARGE.get(), 2, Sounds.near(1.2f));
                    go(Move.GATHER);
                } else if (stepRest <= 0 && far > 5 && far < 30) {
                    vanish(w, t, Move.CUT);
                } else if (tickCount % 5 == 0) {
                    getNavigation().moveTo(t, 1.1); // it never runs
                }
            }
            case CUT -> {
                if (t != null && ticks < CUT_THREE - 3) {
                    face(t.position(), 18);
                }
                if (ticks == CUT_ONE - 3 || ticks == CUT_TWO - 3 || ticks == CUT_THREE - 4) {
                    Vec3 f = forward().scale(ticks > CUT_TWO ? 0.7 : 0.4);
                    setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                }
                if (ticks == CUT_ONE || ticks == CUT_TWO || ticks == CUT_THREE) {
                    boolean last = ticks == CUT_THREE;
                    playSound(last ? Sounds.SLASH_HEAVY.get() : Sounds.SLASH.get(), 1.4f, Sounds.near(last ? 0.7f : 1.1f));
                    Vec3 at = position().add(forward().scale(1.7));
                    w.sendParticles(Spark.glow(VIOLET, 2), at.x, at.y + 1.3, at.z, last ? 26 : 10, 0.7, 0.5, 0.7, 0.05);
                    near(at, last ? 2.6 : 2).forEach(e -> {
                        e.invulnerableTime = 0;
                        strike(e, last ? 1.2f : 0.6f, last ? 0.9 : 0.1, last ? 0.4 : 0.05);
                    });
                }
                if (ticks >= CUT) {
                    cutRest = 24 + random.nextInt(14);
                    go(Move.WALK);
                }
            }
            case STEP -> {
                if (ticks >= STEP) {
                    go(after);
                }
            }
            case GATHER -> {
                if (t != null && t.isAlive() && ticks < GATHER - 4) {
                    aim = turn(aim, t.getBoundingBox().getCenter().subtract(hand()).normalize(), 12);
                    face(t.position(), 14);
                }
                gather(w, hand(), ticks / (float) GATHER, VIOLET, 0.7f);
                if (ticks >= GATHER) {
                    playSound(Sounds.CERO.get(), 3, Sounds.near(1.1f));
                    go(Move.CERO);
                }
            }
            case CERO -> {
                beam(w, hand(), aim, 40, 0.8f, VIOLET, hits * 0.7f);
                if (ticks >= CERO) {
                    ceroRest = 110 + random.nextInt(60);
                    if (t != null && t.isAlive()) {
                        vanish(w, t, Move.WALK);
                    } else {
                        go(Move.WALK);
                    }
                }
            }
            case RAIN -> { // it lifts its hand, and the light it let go of comes down again wherever people stand
                if (ticks % 7 == 3 && ticks < RAIN - 8) {
                    w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24, 12, 24), this::fair).stream().limit(5).forEach(e -> drop(w, e.position().add(random.nextGaussian() * 0.8, 0, random.nextGaussian() * 0.8), hits));
                }
                gather(w, position().add(0, 3.6, 0), ticks / (float) RAIN, VIOLET, 0.9f);
                if (ticks >= RAIN) {
                    go(Move.WALK);
                }
            }
        }
    }

    private Vec3 hand() {
        return position().add(forward().scale(0.9)).add(0, 1.6, 0);
    }

    /** A pillar of light, half a second after its shadow. */
    private void drop(ServerLevel w, Vec3 at, float hits) {
        com.ssbleach.fx.Conjured.make(w, com.ssbleach.fx.Conjured.Kind.ORB, at.add(0, 9, 0), 0, this, 14, 0.4f, k -> {
            w.sendParticles(Spark.glow(VIOLET, 1.2f), at.x, at.y + 0.1, at.z, 6, 0.8, 0.02, 0.8, 0);
            if (k.tickCount < 11) {
                k.setDeltaMovement(0, -0.8, 0);
                return true;
            }
            near(at, 1.7).forEach(e -> {
                e.invulnerableTime = 0;
                e.hurt(cero(), hits * 0.6f);
            });
            for (int i = 0; i < 8; i++) {
                w.sendParticles(Spark.glow(i % 3 == 0 ? 0xFFFFFF : VIOLET, 2.6f), at.x, at.y + i * 0.8, at.z, 3, 0.3, 0.3, 0.3, 0.03);
            }
            w.playSound(null, at.x, at.y, at.z, Sounds.BLAST.get(), getSoundSource(), 0.9f, Sounds.near(1.5f));
            return false;
        }).painted(VIOLET, 0xFFFFFF, 0);
    }

    /** Gone, and there: behind whoever it wants, if there's room. */
    private void vanish(ServerLevel w, LivingEntity t, Move then) {
        stepRest = 70 + random.nextInt(50);
        after = then;
        Vec3 behind = t.position().subtract(Vec3.directionFromRotation(0, t.getYHeadRot()).scale(2.4));
        for (Vec3 to : new Vec3[] {behind, t.position().add(position().subtract(t.position()).normalize().scale(2.6))}) {
            BlockPos p = BlockPos.containing(to);
            for (int i = 0; i < 4 && !w.getBlockState(p.below()).blocksMotion(); i++) {
                p = p.below();
            }
            for (int i = 0; i < 3 && w.getBlockState(p).blocksMotion(); i++) {
                p = p.above();
            }
            Vec3 at = new Vec3(to.x, p.getY(), to.z);
            if (w.getBlockState(p.below()).blocksMotion() && w.noCollision(this, getBoundingBox().move(at.subtract(position())))) {
                w.sendParticles(Spark.glow(0x241C3C, 2.6f), getX(), getY() + 1.1, getZ(), 22, 0.3, 0.8, 0.3, 0.02);
                getNavigation().stop();
                teleportTo(at.x, at.y, at.z);
                face(t.position(), 360);
                playSound(Sounds.GALE.get(), 1.3f, Sounds.near(1.9f));
                w.sendParticles(Spark.glow(VIOLET, 1.6f), at.x, at.y + 1.1, at.z, 12, 0.3, 0.8, 0.3, 0.02);
                go(Move.STEP);
                return;
            }
        }
        if (then == Move.WALK) {
            go(Move.WALK);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean removeWhenFarAway(double far) {
        return far > 160 * 160;
    }

    @Override
    public ServerBossEvent bossBar() {
        return bar;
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
    public float getVoicePitch() {
        return 0.7f;
    }
}
