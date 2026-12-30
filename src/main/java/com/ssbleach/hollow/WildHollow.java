package com.ssbleach.hollow;

import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The four that only live out in the wide desert. Each bites like any other Hollow, and has one thing of its own that it gets ready for first. */
public final class WildHollow extends Fighter {
    public enum Move { HUNT, READY, DO, REST }

    /** How long it gets ready, how long it does it, how long it rests on the spot, and how long until the next. */
    public enum Kind {
        PROWLER(9, 13, 6, 70, 2, 1), CRUSHER(20, 4, 24, 110, 2, 2), COILER(12, 28, 16, 120, 2, 3), SKITTER(14, 2, 8, 80, 1, 2);

        public final int ready, does, rest, every;
        final int wildness, lineage;

        Kind(int ready, int does, int rest, int every, int wildness, int lineage) {
            this.ready = ready;
            this.does = does;
            this.rest = rest;
            this.every = every;
            this.wildness = wildness;
            this.lineage = lineage;
        }

        AttributeSupplier.Builder attributes() {
            AttributeSupplier.Builder b = Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 32);
            return switch (this) {
                case PROWLER -> b.add(Attributes.MAX_HEALTH, 46).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.MOVEMENT_SPEED, 0.37).add(Attributes.ARMOR, 3);
                case CRUSHER -> b.add(Attributes.MAX_HEALTH, 130).add(Attributes.ATTACK_DAMAGE, 13).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
                case COILER -> b.add(Attributes.MAX_HEALTH, 80).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ARMOR, 5).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
                case SKITTER -> b.add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ARMOR, 4);
            };
        }
    }

    private static final int SPIT = 0xC46BFF;
    private int next = 12;
    private Vec3 where;
    private final java.util.Set<Integer> hit = new java.util.HashSet<>();

    public WildHollow(EntityType<? extends WildHollow> type, Level level) {
        super(type, level);
        xpReward = kind() == Kind.CRUSHER ? 20 : 11;
    }

    public Kind kind() {
        EntityType<?> t = getType();
        return t == ModEntities.PROWLER.get() ? Kind.PROWLER : t == ModEntities.CRUSHER.get() ? Kind.CRUSHER : t == ModEntities.COILER.get() ? Kind.COILER : Kind.SKITTER;
    }

    @Override
    public int wildness() {
        return kind().wildness;
    }

    @Override
    protected int lineage() {
        return kind().lineage;
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, kind() == Kind.PROWLER ? 1.2 : 1.1, true) {
            @Override
            public boolean canUse() {
                return state() == Move.HUNT && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return state() == Move.HUNT && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targets();
    }

    /** Under the sand, where nothing reaches it. */
    public boolean under() {
        return kind() == Kind.COILER && state() == Move.DO;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return under() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        return state() == Move.HUNT && super.doHurtTarget(e);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel w = (ServerLevel) level();
        LivingEntity t = getTarget();
        Kind k = kind();
        next--;
        if (isInvisible() != under()) {
            setInvisible(under());
        }
        if (state() != Move.HUNT) {
            getNavigation().stop();
        }
        switch (state()) {
            case HUNT -> {
                if (t == null || !t.isAlive() || next > 0 || !getSensing().hasLineOfSight(t)) {
                    return;
                }
                double far = horizontal(t);
                if ((k == Kind.PROWLER || k == Kind.SKITTER) && far <= 4 && onGround()) { // too close for it: back off, and then
                    springBack(t, 0.85);
                    next = 14;
                    return;
                }
                boolean now = switch (k) {
                    case PROWLER -> far > 4 && far < 11 && onGround();
                    case CRUSHER -> far < 5 && onGround();
                    case COILER -> far > 3 && far < 20 && onGround() && soft();
                    case SKITTER -> far > 4 && far < 18;
                };
                if (now) {
                    hit.clear();
                    where = t.position();
                    playSound(k == Kind.CRUSHER ? SoundEvents.RAVAGER_ROAR : Sounds.HOLLOW_VOICE.get(), 1.4f, k == Kind.CRUSHER ? 0.8f : k == Kind.SKITTER ? 1.9f : 1.3f);
                    go(Move.READY);
                }
            }
            case READY -> {
                if (t != null) {
                    face(t.position(), 14);
                }
                if (k == Kind.SKITTER) {
                    gather(w, mouth(), ticks / (float) k.ready, SPIT, 0.35f);
                } else if (k == Kind.COILER) {
                    sand(w, position(), 10, 1);
                }
                if (ticks >= k.ready) {
                    begin(w, t);
                    go(Move.DO);
                }
            }
            case DO -> {
                carryOn(w, t);
                if (ticks >= k.does || k == Kind.PROWLER && ticks > 4 && onGround()) {
                    end(w);
                    go(Move.REST);
                }
            }
            case REST -> {
                if (ticks >= k.rest) {
                    next = k.every + random.nextInt(k.every / 2);
                    go(Move.HUNT);
                }
            }
        }
    }

    private Vec3 mouth() {
        return position().add(forward().scale(getBbWidth() * 0.6)).add(0, getBbHeight() * 0.62, 0);
    }

    private boolean soft() {
        return level().getBlockState(blockPosition().below()).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL);
    }

    private void sand(ServerLevel w, Vec3 at, int n, double wide) {
        BlockState s = w.getBlockState(BlockPos.containing(at.x, at.y - 0.4, at.z));
        if (!s.isAir()) {
            w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y + 0.15, at.z, n, wide * 0.5, 0.1, wide * 0.5, 0.12);
        }
    }

    private void begin(ServerLevel w, LivingEntity t) {
        switch (kind()) {
            case PROWLER -> {
                Vec3 to = t == null ? forward().scale(6) : t.position().add(t.getDeltaMovement().multiply(6, 0, 6)).subtract(position());
                double far = Math.min(11, to.horizontalDistance());
                Vec3 way = to.multiply(1, 0, 1).normalize().scale(0.36 + far * 0.095);
                setDeltaMovement(way.x, 0.42, way.z);
                hasImpulse = true;
                playSound(Sounds.GALE.get(), 1, Sounds.near(1.5f));
            }
            case CRUSHER -> {
                Vec3 at = position().add(forward().scale(1.8));
                dust(w, at, 60, 4);
                sand(w, at, 50, 4);
                playSound(Sounds.BLAST.get(), 1.8f, Sounds.near(0.7f));
                near(at, 4.2).stream().filter(e -> e.getY() - getY() < 1.4).forEach(e -> strike(e, 1.15f, 0.7, 0.55));
            }
            case COILER -> playSound(SoundEvents.SAND_BREAK, 2, 0.5f);
            case SKITTER -> spit(w, t);
        }
    }

    private void carryOn(ServerLevel w, LivingEntity t) {
        switch (kind()) {
            case PROWLER -> near(position().add(forward()), 1.5).forEach(e -> {
                if (hit.add(e.getId())) {
                    strike(e, 1.4f, 0.4, 0.2);
                }
            });
            case COILER -> { // the sand shows where it's going, and stops moving a moment before it comes up
                if (t != null && t.isAlive() && ticks < kind().does - 11) {
                    where = where == null ? t.position() : where.lerp(t.position(), 0.4);
                }
                if (where != null) {
                    sand(w, where, ticks < kind().does - 11 ? 6 : 16, ticks < kind().does - 11 ? 0.8 : 2.2);
                    if (ticks % 5 == 0) {
                        w.playSound(null, where.x, where.y, where.z, SoundEvents.SAND_HIT, getSoundSource(), 1.6f, 0.6f);
                    }
                }
            }
            default -> {
            }
        }
    }

    private void end(ServerLevel w) {
        if (kind() == Kind.COILER) {
            setInvisible(false);
            if (where != null) {
                BlockPos p = BlockPos.containing(where);
                for (int i = 0; i < 6 && !w.getBlockState(p.below()).blocksMotion(); i++) {
                    p = p.below();
                }
                Vec3 at = new Vec3(where.x, p.getY(), where.z);
                if (w.noCollision(this, getBoundingBox().move(at.subtract(position())))) {
                    teleportTo(at.x, at.y, at.z);
                }
            }
            sand(w, position(), 70, 2.4);
            dust(w, position(), 24, 2);
            playSound(Sounds.BLAST.get(), 1.4f, Sounds.near(1.2f));
            near(position(), 2.4).forEach(e -> strike(e, 1.5f, 0.35, 0.85));
        }
    }

    private void spit(ServerLevel w, LivingEntity t) {
        if (t == null) {
            return;
        }
        Vec3 from = mouth(), dir = t.getBoundingBox().getCenter().add(t.getDeltaMovement().multiply(6, 0, 6)).subtract(from).normalize();
        playSound(SoundEvents.LLAMA_SPIT, 1.6f, 0.7f);
        Conjured.make(w, Conjured.Kind.ORB, from, 0, this, 50, 0.32f, k -> {
            Vec3 at = k.position(), to = at.add(dir.scale(1.0));
            HitResult wall = w.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, k));
            boolean met = wall.getType() != HitResult.Type.MISS || near(to, 0.7).stream().anyMatch(e -> e.getBoundingBox().inflate(0.5).contains(to));
            w.sendParticles(Spark.glow(SPIT, 1.1f), at.x, at.y, at.z, 2, 0.08, 0.08, 0.08, 0.01);
            if (met || isRemoved()) {
                Vec3 end = wall.getLocation();
                near(end, 1.8).forEach(e -> {
                    if (Math.abs(e.getBoundingBox().getCenter().y - end.y) < 2 && strike(e, 0.8f, 0, 0)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                    }
                });
                w.sendParticles(Spark.glow(SPIT, 2.4f), end.x, end.y, end.z, 18, 0.5, 0.4, 0.5, 0.06);
                w.playSound(null, end.x, end.y, end.z, SoundEvents.SLIME_BLOCK_BREAK, getSoundSource(), 1, 0.7f);
                return false;
            }
            k.setDeltaMovement(dir);
            return true;
        }).painted(SPIT, 0xFFFFFF, 0);
    }

    @Override
    public boolean causeFallDamage(float far, float much, DamageSource s) {
        return kind() == Kind.CRUSHER && super.causeFallDamage(far, much, s); // the others land on their feet, or haven't any
    }

    @Override
    public float getVoicePitch() {
        return switch (kind()) {
            case PROWLER -> 1.15f;
            case CRUSHER -> 0.6f;
            case COILER -> 0.85f;
            case SKITTER -> 1.7f;
        };
    }
}
