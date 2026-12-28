package com.ssbleach.captain;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.ability.AbilityContext;
import com.shadowslavemod.api.ability.AbilityDefinition;
import com.shadowslavemod.api.ability.AbilityHelpers;
import com.shadowslavemod.api.aspect.AspectDefinition;
import com.shadowslavemod.api.aspect.AspectPassive;
import com.shadowslavemod.api.aspect.AspectRegistryApi;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.ModItems;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Byakuya Aspect: a sword that comes apart into petals and goes where he looks. */
public final class Byakuya {
    public static final ResourceLocation ASPECT = SsBleach.id("byakuya"), SCATTER = SsBleach.id("scatter"), PETAL_GUARD = SsBleach.id("petal_guard"), SOKATSUI = SsBleach.id("sokatsui"), SENKEI = SsBleach.id("senkei"),
            BANKAI = SsBleach.id("senbonzakura_kageyoshi"), SENBONZAKURA = SsBleach.id("senbonzakura");

    public static final int SCATTER_TICKS = 100, GUARD_TICKS = 120, SENKEI_TICKS = 160;
    static final double SCATTER_RANGE = 24, TOO_CLOSE = 3, STORM_RADIUS = 6, SENKEI_RADIUS = 5;
    static final float GUARD_HOLDS = 30;
    private static final int PINK = 0xFFB3D1, PALE = 0xFFE3EE, BLUE = 0x58A6FF;

    private record Guard(long until, float left) {
    }

    private static final Map<UUID, Guard> GUARDS = new HashMap<>();
    private static final Map<UUID, Vec3> SWARMS = new HashMap<>();

    private Byakuya() {
    }

    public static void register() {
        Captains.note(AbilityApi.register(AbilityDefinition.channeled(SCATTER, SCATTER_TICKS).cost(15).upkeep(4).cooldown(80).minRank(Rank.SLEEPER)
                .onStart(Byakuya::scatterStart).onTick(Byakuya::scatterTick).onEnd((c, why) -> SWARMS.remove(c.player().getUUID())).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(PETAL_GUARD).cost(30).cooldown(360).minRank(Rank.ASCENDED).onActivate(Byakuya::guard).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.charged(SOKATSUI, 20).cost(45).cooldown(300).minRank(Rank.TRANSCENDENT).onActivate(Byakuya::sokatsui).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(SENKEI).cost(130).cooldown(2400).minRank(Rank.SUPREME).onActivate(Byakuya::senkei).build()));
        Captains.note(TransformationApi.register(TransformationDefinition.builder(BANKAI).minRank(Rank.TRANSCENDENT).cost(45).upkeep(4).duration(1200).cooldown(2400)
                .modifier(Attributes.MOVEMENT_SPEED, 0.15, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION)
                .onStart(Byakuya::bankaiStart).onTick(Byakuya::storm).build()));
        Captains.BANKAIS.add(BANKAI);
        Captains.note(AspectRegistryApi.register(AspectDefinition.builder(ASPECT).rank(Rank.TRANSCENDENT).weight(2).rare(true)
                .ability(0, SCATTER).ability(1, Ichigo.FLASH_STEP).ability(2, PETAL_GUARD).ability(3, SOKATSUI).ability(4, SENKEI).passive(new Passive()).transformation(BANKAI).build()));
        Captains.note(MemoryApi.register(MemoryDefinition.builder(SENBONZAKURA).item(SENBONZAKURA).rarity("epic").color(PINK)
                .attribute(new ResourceLocation("generic.attack_damage"), 2, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .drop(SsBleach.id("winged_hollow"), 0.01f).drop(SsBleach.id("grand_fisher"), 0.15f).build()));
    }

    public static boolean inBankai(ServerPlayer sp) {
        return BANKAI.equals(TransformationApi.current(sp));
    }

    /** Senbonzakura in hand means more petals: a wider swarm that cuts harder. */
    private static float petals(ServerPlayer sp) {
        return (sp.getMainHandItem().is(ModItems.SENBONZAKURA.get()) ? 1.3f : 1) * (inBankai(sp) ? 1.4f : 1);
    }

    // ---- Scatter

    private static boolean scatterStart(AbilityContext c) {
        ServerPlayer sp = c.player();
        SWARMS.put(sp.getUUID(), sp.getEyePosition().add(sp.getLookAngle().scale(1.2)));
        Captains.sound(sp, sp.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.5f);
        return true;
    }

    /** Where the swarm is right now, for the tests. */
    static Vec3 swarm(ServerPlayer sp) {
        return SWARMS.get(sp.getUUID());
    }

    private static boolean scatterTick(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 at = SWARMS.get(sp.getUUID());
        if (at == null || at.distanceTo(sp.position()) > SCATTER_RANGE + 12) {
            return false;
        }
        Vec3 eye = sp.getEyePosition(), far = eye.add(sp.getLookAngle().scale(SCATTER_RANGE));
        LivingEntity seen = AbilityHelpers.lookTarget(sp, SCATTER_RANGE);
        HitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        Vec3 want = seen != null ? seen.getBoundingBox().getCenter() : wall.getType() == HitResult.Type.MISS ? far : wall.getLocation().subtract(sp.getLookAngle().scale(0.6));
        Vec3 way = want.subtract(at);
        Vec3 next = at.add(way.length() <= 1.5 ? way : way.normalize().scale(1.5));
        SWARMS.put(sp.getUUID(), next);
        float more = petals(sp);
        double r = 1.9 * more;
        level.sendParticles(Spark.petal(PINK, 1.6f), next.x, next.y, next.z, (int) (22 * more), r * 0.42, r * 0.34, r * 0.42, 0.09);
        level.sendParticles(Spark.petal(PALE, 1.2f), next.x, next.y, next.z, (int) (10 * more), r * 0.3, r * 0.3, r * 0.3, 0.12);
        level.sendParticles(Spark.glow(PINK, 1.4f), next.x, next.y, next.z, 3, r * 0.3, r * 0.3, r * 0.3, 0);
        Vec3 hand = sp.position().add(0, 1.1, 0), mid = hand.lerp(next, sp.getRandom().nextDouble());
        level.sendParticles(Spark.petal(PINK, 1.3f), mid.x, mid.y, mid.z, 5, 0.3, 0.3, 0.3, 0.03);
        if (c.ticks() % 6 == 0) {
            var inside = Captains.enemies(sp, next, r);
            LivingEntity thick = heart(inside, next);
            for (LivingEntity e : inside) {
                Captains.hit(sp, e, (e == thick ? 3.25f : 1.9f) * Power.scale(sp) * more);
            }
            Captains.sound(sp, next, SoundEvents.CHERRY_LEAVES_PLACE, 0.9f, 1.4f);
        }
        if (c.ticks() % 10 == 5 && !inBankai(sp) && !sp.getAbilities().invulnerable && sp.getHealth() > 2 && !Captains.enemies(sp, sp.position(), TOO_CLOSE).isEmpty()) {
            // The flaw: with someone this close there's no safe place for a thousand blades to be.
            sp.setHealth(Math.max(2, sp.getHealth() - 1));
            sp.hurtMarked = true;
            level.sendParticles(Spark.petal(PINK, 1.6f), sp.getX(), sp.getY() + 1, sp.getZ(), 12, 0.4, 0.5, 0.4, 0.08);
            Captains.say(sp, "aspect.ssbleach.byakuya.cut");
        }
        return true;
    }

    /** Whoever is nearest the middle, where the petals are thickest. */
    private static LivingEntity heart(java.util.List<LivingEntity> all, Vec3 at) {
        return all.stream().min(java.util.Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(at))).orElse(null);
    }

    // ---- Petal Guard

    private static boolean guard(AbilityContext c) {
        ServerPlayer sp = c.player();
        long now = sp.level().getGameTime();
        GUARDS.put(sp.getUUID(), new Guard(now + GUARD_TICKS, GUARD_HOLDS * Power.scale(sp)));
        Ongoing.stop(sp, "petal_guard");
        Ongoing.start(sp, "petal_guard", t -> {
            Guard g = GUARDS.get(sp.getUUID());
            if (g == null || sp.level().getGameTime() >= g.until || g.left <= 0) {
                return false;
            }
            Vec3 f = Vec3.directionFromRotation(0, sp.getYRot()), s = new Vec3(-f.z, 0, f.x), m = sp.position().add(f.scale(1.15)).add(0, 1.1, 0);
            for (int i = 0; i < 9; i++) {
                double a = t * 0.42 + i * Math.PI * 2 / 9, rr = 0.55 + 0.45 * ((i * 7 + t) % 9) / 9.0;
                Vec3 p = m.add(s.scale(Math.cos(a) * rr)).add(0, Math.sin(a) * rr * 1.15, 0);
                sp.serverLevel().sendParticles(Spark.petal(i % 3 == 0 ? PALE : PINK, 1.5f), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
            }
            return true;
        }, () -> GUARDS.remove(sp.getUUID()));
        Captains.sound(sp, sp.position(), SoundEvents.CHERRY_LEAVES_BREAK, 1.4f, 0.8f);
        return true;
    }

    /** @return what gets through */
    private static float guarded(ServerPlayer sp, DamageSource source, float amount) {
        Guard g = GUARDS.get(sp.getUUID());
        Vec3 from = source.getSourcePosition();
        if (g == null || from == null || amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || sp.level().getGameTime() >= g.until) {
            return amount;
        }
        Vec3 to = from.subtract(sp.position()).multiply(1, 0, 1);
        if (to.lengthSqr() > 1e-4 && to.normalize().dot(Vec3.directionFromRotation(0, sp.getYRot())) < 0.2) {
            return amount;
        }
        float stopped = Math.min(amount, g.left);
        GUARDS.put(sp.getUUID(), new Guard(g.until, g.left - stopped));
        Vec3 p = sp.position().add(Vec3.directionFromRotation(0, sp.getYRot())).add(0, 1.1, 0);
        sp.serverLevel().sendParticles(Spark.petal(PALE, 1.7f), p.x, p.y, p.z, 26, 0.4, 0.5, 0.4, 0.14);
        Captains.sound(sp, p, SoundEvents.AMETHYST_BLOCK_HIT, 1.2f, 1.2f);
        return amount - stopped;
    }

    // ---- Sokatsui

    private static boolean sokatsui(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 dir = sp.getLookAngle().normalize();
        Vec3[] at = {sp.getEyePosition().add(dir.scale(1)).add(0, -0.2, 0)};
        float power = (6 + 9 * c.charge()) * Power.scale(sp);
        double wide = 0.5 + 0.35 * c.charge();
        Set<UUID> struck = new HashSet<>();
        Ongoing.start(sp, "sokatsui", t -> {
            Vec3 from = at[0], to = from.add(dir.scale(1.7));
            HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
            boolean stop = wall.getType() != HitResult.Type.MISS || t > 16;
            to = wall.getType() != HitResult.Type.MISS ? wall.getLocation() : to;
            for (int i = 0; i < 5; i++) {
                Vec3 p = from.lerp(to, i / 5.0);
                Captains.burst(level, Spark.glow(BLUE, 3.4f), p, 4, wide * 0.4, 0.02);
                Captains.burst(level, Spark.glow(0xE6F6FF, 2f), p, 3, wide * 0.2, 0);
                stop |= Captains.enemies(sp, p, wide + 0.7).stream().anyMatch(e -> !struck.contains(e.getUUID()));
            }
            at[0] = to;
            if (stop) {
                for (LivingEntity e : Captains.enemies(sp, to, 3.4)) {
                    if (struck.add(e.getUUID()) && Captains.hit(sp, e, power)) {
                        e.setSecondsOnFire(4);
                    }
                }
                Captains.burst(level, Spark.glow(BLUE, 5), to, 70, 1.2, 0.12);
                Captains.burst(level, Spark.glow(0xF2FBFF, 3), to, 34, 0.7, 0.16);
                Captains.sound(sp, to, Sounds.BLAST.get(), 1.2f, Sounds.near(1.3f));
            }
            return !stop;
        }, () -> { });
        Captains.sound(sp, sp.position(), Sounds.FIRE.get(), 1.2f, Sounds.near(0.8f));
        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return true;
    }

    // ---- Senkei

    private static boolean senkei(AbilityContext c) {
        ServerPlayer sp = c.player();
        LivingEntity foe = AbilityHelpers.lookTarget(sp, 20);
        if (foe == null) {
            Captains.say(sp, "ability.ssbleach.senkei.nobody");
            return false;
        }
        ServerLevel level = sp.serverLevel();
        Vec3 g = Captains.ground(level, foe.getX(), foe.getY(), foe.getZ()), mid = g != null ? g : foe.position();
        Conjured ring = Conjured.make(level, Conjured.Kind.SWORD_RING, mid, 0, foe, SENKEI_TICKS, (float) SENKEI_RADIUS, null);
        Ongoing.start(sp, "senkei", t -> {
            if (t >= SENKEI_TICKS || !foe.isAlive() || foe.level() != level) {
                return false;
            }
            Vec3 out = foe.position().subtract(mid).multiply(1, 0, 1);
            if (out.length() > SENKEI_RADIUS - 0.7) { // it can't cross the blades
                Vec3 in = mid.add(out.normalize().scale(SENKEI_RADIUS - 1));
                foe.teleportTo(in.x, foe.getY(), in.z);
                foe.setDeltaMovement(0, Math.min(0, foe.getDeltaMovement().y), 0);
                foe.hurtMarked = true;
            }
            if (t % 10 == 9) {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), sp);
                Captains.hit(sp, foe, 5 * Power.scale(sp));
                Vec3 p = foe.getBoundingBox().getCenter();
                double a = sp.getRandom().nextDouble() * Math.PI * 2;
                for (int i = 0; i <= 12; i++) { // one sword leaves the ring and goes through
                    double k = -1 + i / 6.0;
                    level.sendParticles(Spark.glow(i % 2 == 0 ? PALE : PINK, 1.8f), p.x + Math.cos(a) * k * SENKEI_RADIUS, p.y + k * 0.4, p.z + Math.sin(a) * k * SENKEI_RADIUS, 1, 0.02, 0.02, 0.02, 0);
                }
                level.sendParticles(Spark.petal(PINK, 1.6f), p.x, p.y, p.z, 14, 0.3, 0.4, 0.3, 0.1);
                Captains.sound(sp, p, Sounds.SLASH.get(), 1, Sounds.near(1.4f));
            }
            return true;
        }, ring::finish);
        Captains.sound(sp, mid, SoundEvents.TRIDENT_RETURN, 1.5f, 0.6f);
        return true;
    }

    // ---- Bankai

    private static void bankaiStart(ServerPlayer sp) {
        com.ssbleach.zanpakuto.Scenes.aspect(sp, "byakuya");
        ServerLevel level = sp.serverLevel();
        Vec3 f = Vec3.directionFromRotation(0, sp.getYRot()), s = new Vec3(-f.z, 0, f.x);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) { // two rows of great swords rise, then fall apart
                Vec3 p = sp.position().add(s.scale(side * 4)).add(f.scale(i * 3 - 4)), g = Captains.ground(level, p.x, p.y, p.z);
                if (g != null) {
                    Conjured.make(level, Conjured.Kind.GREAT_SWORD, g, sp.getYRot() + 90, sp, 50 + i * 3, 7, k -> {
                        if (k.tickCount > k.life() - 8) {
                            level.sendParticles(Spark.petal(PINK, 1.8f), k.getX(), k.getY() + 3.5, k.getZ(), 20, 0.5, 2.4, 0.5, 0.1);
                        }
                        return true;
                    });
                }
            }
        }
        level.sendParticles(Spark.petal(PINK, 1.8f), sp.getX(), sp.getY() + 1.2, sp.getZ(), 120, 2.4, 1.2, 2.4, 0.16);
        Captains.sound(sp, sp.position(), Sounds.BANKAI.get(), 1.2f, 1.2f);
        Captains.title(sp, "senbonzakura_kageyoshi");
    }

    private static void storm(ServerPlayer sp, int ticks) {
        ServerLevel level = sp.serverLevel();
        for (int i = 0; i < 6; i++) {
            double a = ticks * 0.16 + i * Math.PI / 3, r = STORM_RADIUS * (0.55 + 0.45 * Math.sin(ticks * 0.05 + i));
            level.sendParticles(Spark.petal(i % 3 == 0 ? PALE : PINK, 1.5f), sp.getX() + Math.cos(a) * r, sp.getY() + 0.6 + 1.5 * Math.abs(Math.sin(ticks * 0.03 + i * 1.3)), sp.getZ() + Math.sin(a) * r, 3, 0.4, 0.3, 0.4, 0.05);
        }
        if (ticks % 10 == 0) {
            var round = Captains.enemies(sp, sp.position(), STORM_RADIUS);
            LivingEntity thick = heart(round, sp.position());
            for (LivingEntity e : round) {
                Captains.hit(sp, e, (e == thick ? 2.5f : 1.2f) * Power.scale(sp));
            }
        }
    }

    private static final class Passive implements AspectPassive {
        @Override
        public float onTakeDamage(ServerPlayer sp, DamageSource source, float amount) {
            return guarded(sp, source, amount);
        }

        @Override
        public void onRemoved(ServerPlayer sp) {
            GUARDS.remove(sp.getUUID());
            SWARMS.remove(sp.getUUID());
            Ongoing.stop(sp, null);
        }
    }
}
