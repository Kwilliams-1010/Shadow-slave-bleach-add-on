package com.ssbleach.captain;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.ability.AbilityContext;
import com.shadowslavemod.api.ability.AbilityDefinition;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Hitsugaya Aspect: ice that flies, stands, spreads and falls. */
public final class Hitsugaya {
    public static final ResourceLocation ASPECT = SsBleach.id("hitsugaya"), ICE_DRAGON = SsBleach.id("ice_dragon"), ICE_WALL = SsBleach.id("ice_wall"), FROZEN_GROUND = SsBleach.id("frozen_ground"), HYOTEN = SsBleach.id("hyoten_hyakkaso"),
            BANKAI = SsBleach.id("daiguren_hyorinmaru"), HYORINMARU = SsBleach.id("hyorinmaru");

    public static final int WALL_TICKS = 200, GROUND_TICKS = 200, SNOW_TICKS = 160, BANKAI_TICKS = 900, TOUCHES = 3;
    static final double GROUND_RADIUS = 7, SNOW_RADIUS = 10, DRAGON_SPEED = 1.05, DRAGON_RANGE = 34;
    static final float HOT = 0.6f;
    private static final int ICE = 0xBFE8FF, WHITE = 0xF4FCFF;

    private Hitsugaya() {
    }

    public static void register() {
        Captains.note(AbilityApi.register(AbilityDefinition.charged(ICE_DRAGON, 25).cost(25).cooldown(120).minRank(Rank.SLEEPER).onActivate(Hitsugaya::dragon).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(ICE_WALL).cost(30).cooldown(280).minRank(Rank.ASCENDED).onActivate(Hitsugaya::wall).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(FROZEN_GROUND).cost(45).cooldown(500).minRank(Rank.TRANSCENDENT).onActivate(Hitsugaya::ground).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.charged(HYOTEN, 30).minCharge(1).cost(140).cooldown(2800).minRank(Rank.SUPREME).onActivate(Hitsugaya::snow).build()));
        Captains.note(TransformationApi.register(TransformationDefinition.builder(BANKAI).minRank(Rank.TRANSCENDENT).cost(45).upkeep(3.5f).duration(BANKAI_TICKS).cooldown(2400)
                .modifier(Attributes.MOVEMENT_SPEED, 0.2, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 5, Operation.ADDITION).modifier(Attributes.ARMOR, 4, Operation.ADDITION)
                .onStart(Hitsugaya::bankaiStart).onTick(Hitsugaya::bankaiTick).onEnd((sp, why) -> Ongoing.stop(sp, "wings")).build()));
        Captains.BANKAIS.add(BANKAI);
        Captains.note(AspectRegistryApi.register(AspectDefinition.builder(ASPECT).rank(Rank.TRANSCENDENT).weight(2).rare(true)
                .ability(0, ICE_DRAGON).ability(1, Ichigo.FLASH_STEP).ability(2, ICE_WALL).ability(3, FROZEN_GROUND).ability(4, HYOTEN).passive(new Passive()).transformation(BANKAI).build()));
        Captains.note(MemoryApi.register(MemoryDefinition.builder(HYORINMARU).item(HYORINMARU).rarity("epic").color(ICE)
                .attribute(new ResourceLocation("generic.attack_damage"), 2, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .drop(SsBleach.id("winged_hollow"), 0.01f).drop(SsBleach.id("grand_fisher"), 0.15f).build()));
    }

    public static boolean inBankai(ServerPlayer sp) {
        return BANKAI.equals(TransformationApi.current(sp));
    }

    /** The flaw: somewhere hot, the ice is weaker and melts sooner. */
    public static boolean tooHot(ServerPlayer sp) {
        return sp.level().dimensionType().ultraWarm() || sp.level().getBiome(sp.blockPosition()).value().getBaseTemperature() >= 1.5f;
    }

    private static float power(ServerPlayer sp) {
        return Power.scale(sp) * (inBankai(sp) ? 1.35f : 1) * (tooHot(sp) ? HOT : 1);
    }

    private static int lasts(ServerPlayer sp, int ticks) {
        return tooHot(sp) ? ticks / 2 : ticks;
    }

    private static int cold(ServerPlayer sp, int ticks) {
        return lasts(sp, sp.getMainHandItem().is(ModItems.HYORINMARU.get()) ? ticks * 3 / 2 : ticks);
    }

    // ---- Ice Dragon

    private static boolean dragon(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        float charge = c.charge(), damage = (7 + 9 * charge) * power(sp), size = (0.85f + 0.55f * charge) * (inBankai(sp) ? 1.35f : 1);
        int freeze = cold(sp, 30 + Math.round(20 * charge));
        Set<UUID> struck = new HashSet<>();
        Vec3 look = sp.getLookAngle().normalize(), from = sp.getEyePosition().add(look.scale(2.5)).add(0, 0.2, 0);
        double[] gone = {0};
        Vec3[] dir = {look};
        Conjured d = Conjured.make(level, Conjured.Kind.DRAGON, from, sp.getYRot(), sp, 80, size, k -> {
            // It bends towards where you're looking, so a miss can still turn into a hit.
            Vec3 want = sp.getEyePosition().add(sp.getLookAngle().scale(gone[0] + 6)).subtract(k.position());
            dir[0] = dir[0].lerp(want.lengthSqr() < 1e-4 ? dir[0] : want.normalize(), 0.16).normalize();
            Vec3 at = k.position(), to = at.add(dir[0].scale(DRAGON_SPEED));
            HitResult wall = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
            k.aim(dir[0]);
            for (LivingEntity e : Captains.enemies(sp, to, 0.8 + size)) {
                if (struck.add(e.getUUID()) && Captains.hit(sp, e, damage)) {
                    Captains.freeze(sp, e, freeze, false);
                }
            }
            level.sendParticles(Spark.flake(WHITE, 1.5f), at.x, at.y, at.z, 5, 0.5, 0.5, 0.5, 0.03);
            level.sendParticles(Spark.glow(ICE, 2.2f), at.x, at.y, at.z, 3, 0.35, 0.35, 0.35, 0);
            gone[0] += DRAGON_SPEED;
            if (wall.getType() != HitResult.Type.MISS || gone[0] > DRAGON_RANGE || sp.isRemoved() || sp.level() != level) {
                Vec3 end = wall.getType() != HitResult.Type.MISS ? wall.getLocation() : to;
                for (LivingEntity e : Captains.enemies(sp, end, 3.2)) {
                    if (struck.add(e.getUUID()) && Captains.hit(sp, e, damage * 0.6f)) {
                        Captains.freeze(sp, e, freeze, false);
                    }
                }
                Captains.burst(level, Spark.flake(WHITE, 1.8f), end, 70, 0.9, 0.16);
                Captains.burst(level, Spark.glow(ICE, 3.4f), end, 34, 0.9, 0.08);
                Captains.sound(sp, end, Sounds.ICE.get(), 1.6f, Sounds.near(0.7f));
                return false;
            }
            k.setDeltaMovement(dir[0].scale(DRAGON_SPEED));
            return true;
        });
        d.aim(look);
        Captains.sound(sp, sp.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.5f, 1.7f);
        Captains.sound(sp, sp.position(), Sounds.ICE.get(), 1.2f, Sounds.near(0.7f));
        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return true;
    }

    // ---- Ice Wall

    private static boolean wall(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 f = Vec3.directionFromRotation(0, sp.getYRot()), s = new Vec3(-f.z, 0, f.x), mid = sp.position().add(f.scale(3));
        int made = 0, half = inBankai(sp) ? 4 : 3;
        for (int i = -half; i <= half; i++) {
            Vec3 p = mid.add(s.scale(i * 1.02)).subtract(f.scale(i * i * 0.07)), g = Captains.ground(level, p.x, p.y, p.z);
            if (g == null) {
                continue;
            }
            for (LivingEntity e : Captains.enemies(sp, g.add(0, 1, 0), 1)) {
                Captains.hit(sp, e, 4 * power(sp));
                e.push(f.x * 0.5, 0.45, f.z * 0.5);
                e.hurtMarked = true;
            }
            Conjured.make(level, Conjured.Kind.PILLAR, g, sp.getYRot(), sp, lasts(sp, WALL_TICKS), 1, null);
            level.sendParticles(Spark.flake(WHITE, 1.5f), g.x, g.y + 0.5, g.z, 10, 0.4, 0.8, 0.4, 0.05);
            made++;
        }
        if (made == 0) {
            Captains.say(sp, "ability.ssbleach.ice_wall.no_ground");
            return false;
        }
        Captains.sound(sp, mid, SoundEvents.GLASS_PLACE, 1.6f, 0.5f);
        return true;
    }

    // ---- Frozen Ground

    private static boolean ground(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 g = Captains.ground(level, sp.getX(), sp.getY(), sp.getZ());
        if (g == null) {
            Captains.say(sp, "ability.ssbleach.ice_wall.no_ground");
            return false;
        }
        int life = lasts(sp, GROUND_TICKS);
        double r = GROUND_RADIUS * (inBankai(sp) ? 1.3 : 1);
        Conjured frost = Conjured.make(level, Conjured.Kind.FROST, g, 0, sp, life, (float) r, null);
        Ongoing.start(sp, "frozen_ground", t -> {
            if (t % 10 == 0) {
                for (LivingEntity e : Captains.enemies(sp, g, r)) {
                    if (Math.abs(e.getY() - g.y) < 3) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false), sp);
                        e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze()));
                        if (t % 20 == 0) {
                            Captains.hit(sp, e, 2.2f * power(sp));
                        }
                    }
                }
            }
            double a = sp.getRandom().nextDouble() * Math.PI * 2, q = Math.sqrt(sp.getRandom().nextDouble()) * r;
            level.sendParticles(Spark.flake(WHITE, 1.2f), g.x + Math.cos(a) * q, g.y + 0.2, g.z + Math.sin(a) * q, 2, 0.4, 0.1, 0.4, 0.03);
            return t < life;
        }, frost::finish);
        Captains.sound(sp, g, Sounds.ICE.get(), 1.6f, Sounds.near(0.5f));
        return true;
    }

    // ---- Hyoten Hyakkaso

    private static boolean snow(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 at = sp.position();
        int life = lasts(sp, SNOW_TICKS);
        Map<UUID, Integer> touched = new HashMap<>();
        Ongoing.start(sp, "snow", t -> {
            for (int i = 0; i < 16; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, q = Math.sqrt(level.random.nextDouble()) * SNOW_RADIUS;
                level.sendParticles(Spark.flake(i % 4 == 0 ? ICE : WHITE, 1.5f), at.x + Math.cos(a) * q, at.y + 4 + level.random.nextDouble() * 3, at.z + Math.sin(a) * q, 0, 0, -0.16, 0, 1);
            }
            if (t % 12 == 11) {
                for (LivingEntity e : Captains.enemies(sp, at, SNOW_RADIUS)) {
                    int n = touched.merge(e.getUUID(), 1, Integer::sum);
                    if (n == TOUCHES) { // the third flake opens as a flower
                        Captains.freeze(sp, e, cold(sp, 80), true);
                        Captains.hit(sp, e, 26 * power(sp));
                        Vec3 p = e.getBoundingBox().getCenter();
                        Captains.burst(level, Spark.flake(WHITE, 1.8f), p, 30, 0.5, 0.12);
                        Captains.sound(sp, p, Sounds.ICE.get(), 1.2f, Sounds.near(1.5f));
                    } else {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, Math.min(3, n), false, false), sp);
                        if (n > TOUCHES) {
                            Captains.hit(sp, e, 3 * power(sp));
                        }
                    }
                }
            }
            return t < life;
        }, () -> { });
        Captains.sound(sp, at, Sounds.BANKAI.get(), 1.2f, 1.6f);
        Captains.say(sp, "ability.ssbleach.hyoten_hyakkaso.on");
        return true;
    }

    // ---- Bankai

    private static void bankaiStart(ServerPlayer sp) {
        com.ssbleach.zanpakuto.Scenes.aspect(sp, "hitsugaya");
        ServerLevel level = sp.serverLevel();
        Conjured wings = Conjured.make(level, Conjured.Kind.WINGS, sp.position(), 0, sp, BANKAI_TICKS + 10, 1, null);
        Ongoing.stop(sp, "wings");
        Ongoing.start(sp, "wings", t -> t < 40 || inBankai(sp), wings::finish);
        Captains.burst(level, Spark.flake(WHITE, 1.8f), sp.position().add(0, 1.2, 0), 110, 1.3, 0.16);
        Captains.burst(level, Spark.glow(ICE, 3), sp.position().add(0, 1.2, 0), 40, 0.8, 0.06);
        Captains.sound(sp, sp.position(), Sounds.ICE.get(), 1.6f, Sounds.near(0.5f));
        Captains.title(sp, "daiguren_hyorinmaru");
    }

    private static void bankaiTick(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 0) {
            sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 2, false, false));
        }
        if (!sp.onGround() && sp.getDeltaMovement().y < -0.1 && !sp.isCrouching() && !sp.isFallFlying()) {
            sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 6, 0, false, false)); // the wings catch the air; sneak to drop
        }
        if (ticks % 3 == 0) {
            sp.serverLevel().sendParticles(Spark.flake(WHITE, 1.1f), sp.getX(), sp.getY() + 1.3, sp.getZ(), 2, 0.9, 0.5, 0.9, 0.01);
        }
    }

    private static final class Passive implements AspectPassive {
        @Override
        public float onDealDamage(ServerPlayer sp, LivingEntity target, DamageSource source, float amount) {
            // In Bankai a blow with the sword itself freezes too. The powers above freeze by their own rules.
            if (inBankai(sp) && source.is(DamageTypes.PLAYER_ATTACK) && sp.getAttackStrengthScale(0) > 0.8f && target.distanceToSqr(sp) < 25 && AbilityApi.running(sp) == null) {
                Captains.freeze(sp, target, cold(sp, 16), false);
            }
            return tooHot(sp) ? amount * 0.9f : amount;
        }

        @Override
        public void tickSecond(ServerPlayer sp) {
            if (sp.tickCount % 200 < 20 && tooHot(sp) && AbilityApi.running(sp) != null) {
                Captains.say(sp, "aspect.ssbleach.hitsugaya.hot");
            }
        }

        @Override
        public void onRemoved(ServerPlayer sp) {
            Ongoing.stop(sp, null);
        }
    }
}
