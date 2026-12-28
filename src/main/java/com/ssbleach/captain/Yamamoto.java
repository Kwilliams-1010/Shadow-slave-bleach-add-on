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
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Yamamoto Aspect: fire in front of him, around him, and in the end inside the sword itself. */
public final class Yamamoto {
    public static final ResourceLocation ASPECT = SsBleach.id("yamamoto"), FLAME_SLASH = SsBleach.id("flame_slash"), FIRE_WALL = SsBleach.id("fire_wall"), BURNING_AURA = SsBleach.id("burning_aura"), JOKAKU_ENJO = SsBleach.id("jokaku_enjo"),
            BANKAI = SsBleach.id("zanka_no_tachi"), RYUJIN_JAKKA = SsBleach.id("ryujin_jakka");

    public static final int WALL_TICKS = 180, AURA_TICKS = 200, CAGE_TICKS = 160, BANKAI_TICKS = 1000;
    static final double WALL_HALF = 5, AURA_RADIUS = 5, CAGE_RADIUS = 5;
    /** Essence each fire takes a second, and how much is left of his fire in water. */
    /** The share of his whole essence each fire takes a second. It comes back at a sixtieth, so one fire just outpaces that. */
    static final float DRAIN = 0.02f, WET = 0.5f;
    /** The names of everything he can keep burning. The flaw counts these. */
    private static final List<String> FIRES = List.of("fire_wall", "burning_aura", "jokaku_enjo");
    private static final int ORANGE = 0xFF7A1E, GOLD = 0xFFE08A;

    private Yamamoto() {
    }

    public static void register() {
        Captains.note(AbilityApi.register(AbilityDefinition.charged(FLAME_SLASH, 20).cost(20).cooldown(110).minRank(Rank.SLEEPER).onActivate(Yamamoto::slash).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(FIRE_WALL).cost(30).cooldown(320).minRank(Rank.ASCENDED).onActivate(Yamamoto::wall).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(BURNING_AURA).cost(40).cooldown(500).minRank(Rank.TRANSCENDENT).onActivate(Yamamoto::aura).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.charged(JOKAKU_ENJO, 25).minCharge(1).cost(130).cooldown(2800).minRank(Rank.SUPREME).onActivate(Yamamoto::cage).build()));
        Captains.note(TransformationApi.register(TransformationDefinition.builder(BANKAI).minRank(Rank.TRANSCENDENT).cost(50).upkeep(4.5f).duration(BANKAI_TICKS).cooldown(2400)
                .modifier(Attributes.ATTACK_DAMAGE, 9, Operation.ADDITION).modifier(Attributes.ARMOR, 4, Operation.ADDITION)
                .onStart(Yamamoto::bankaiStart).onTick(Yamamoto::bankaiTick).build()));
        Captains.BANKAIS.add(BANKAI);
        Captains.note(AspectRegistryApi.register(AspectDefinition.builder(ASPECT).rank(Rank.SACRED).weight(1).rare(true)
                .ability(0, FLAME_SLASH).ability(1, Ichigo.FLASH_STEP).ability(2, FIRE_WALL).ability(3, BURNING_AURA).ability(4, JOKAKU_ENJO).passive(new Passive()).transformation(BANKAI).build()));
        Captains.note(MemoryApi.register(MemoryDefinition.builder(RYUJIN_JAKKA).item(RYUJIN_JAKKA).rarity("epic").color(ORANGE)
                .attribute(new ResourceLocation("generic.attack_damage"), 2, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .drop(SsBleach.id("adjuchas"), 0.02f).drop(SsBleach.id("shirotsuno"), 0.15f).build()));
    }

    public static boolean inBankai(ServerPlayer sp) {
        return BANKAI.equals(TransformationApi.current(sp));
    }

    /** The flaw: water puts half of it out. */
    public static boolean wet(ServerPlayer sp) {
        return sp.isInWaterRainOrBubble();
    }

    private static float power(ServerPlayer sp) {
        return Power.scale(sp) * (inBankai(sp) ? 1.3f : 1) * (wet(sp) ? WET : 1);
    }

    private static void ignite(ServerPlayer sp, LivingEntity e, int seconds) {
        if (!wet(sp)) {
            e.setSecondsOnFire(sp.getMainHandItem().is(ModItems.RYUJIN_JAKKA.get()) ? seconds * 2 : seconds);
        }
    }

    private static void warn(ServerPlayer sp) {
        if (wet(sp)) {
            Captains.say(sp, "aspect.ssbleach.yamamoto.wet");
        }
    }

    // ---- Flame Slash

    private static boolean slash(AbilityContext c) {
        ServerPlayer sp = c.player();
        float charge = c.charge();
        warn(sp);
        SlashWaves.launch(new SlashWave(sp, new SlashWave.Shape(1.25, 11 + 7 * charge, 2.4 + 2 * charge, 1.3), (5.5f + 8 * charge) * power(sp), ORANGE, GOLD, e -> ignite(sp, e, 5)).burning());
        Captains.sound(sp, sp.position(), Sounds.FIRE.get(), 1.4f, Sounds.near(0.6f));
        Captains.sound(sp, sp.position(), Sounds.FIRE.get(), 1.2f, Sounds.near(0.7f));
        sp.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    // ---- Fire Wall

    private record Stretch(Vec3 at, float yaw) {
    }

    private static boolean dry(ServerLevel level, Vec3 at) {
        return level.getFluidState(BlockPos.containing(at)).isEmpty();
    }

    private static boolean wall(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        Vec3 f = Vec3.directionFromRotation(0, sp.getYRot()), s = new Vec3(-f.z, 0, f.x), mid = sp.position().add(f.scale(4));
        List<Stretch> parts = new ArrayList<>();
        List<Conjured> flames = new ArrayList<>();
        for (int i = -2; i <= 2; i++) {
            double bend = i * i * 0.18;
            Vec3 p = mid.add(s.scale(i * 2)).subtract(f.scale(bend)), g = Captains.ground(level, p.x, p.y, p.z);
            if (g != null && dry(level, g)) {
                float yaw = sp.getYRot() + i * 10;
                parts.add(new Stretch(g, yaw));
                flames.add(Conjured.make(level, Conjured.Kind.FLAMES, g, yaw, sp, WALL_TICKS, 1.06f, null).painted(0, 0, 3.6f));
            }
        }
        if (parts.isEmpty()) {
            Captains.say(sp, "ability.ssbleach.fire_wall.no_ground");
            return false;
        }
        warn(sp);
        Ongoing.stop(sp, "fire_wall");
        AABB around = new AABB(mid, mid).inflate(WALL_HALF + 2, 5, WALL_HALF + 2);
        Ongoing.start(sp, "fire_wall", t -> {
            for (Projectile p : level.getEntitiesOfClass(Projectile.class, around, p -> p.getOwner() != sp)) {
                if (parts.stream().anyMatch(k -> inside(k, p.position(), 1.3) || inside(k, p.position().add(p.getDeltaMovement().scale(0.5)), 1.1))) {
                    ash(level, p);
                }
            }
            if (t % 5 == 0) {
                for (LivingEntity e : Captains.enemies(sp, mid, WALL_HALF + 2)) {
                    if (parts.stream().anyMatch(k -> inside(k, e.position(), 0.75 + e.getBbWidth() / 2)) && e.invulnerableTime <= 10) {
                        Captains.hit(sp, e, 4 * power(sp));
                        e.invulnerableTime = 20;
                        ignite(sp, e, 4);
                    }
                }
            }
            if (t % 3 == 0) {
                Stretch k = parts.get(level.random.nextInt(parts.size()));
                level.sendParticles(Spark.flame(1.3f), k.at.x, k.at.y + 1.6, k.at.z, 2, 0.7, 0.9, 0.7, 0.02);
            }
            if (t % 30 == 0) {
                Captains.sound(sp, mid, SoundEvents.FIRE_AMBIENT, 2.2f, 0.8f);
            }
            return t < WALL_TICKS;
        }, () -> flames.forEach(Conjured::finish));
        Captains.sound(sp, mid, Sounds.FIRE.get(), 1.6f, Sounds.near(0.5f));
        return true;
    }

    /** Whether a point stands in one stretch of the wall. */
    private static boolean inside(Stretch k, Vec3 p, double thick) {
        Vec3 f = Vec3.directionFromRotation(0, k.yaw), d = p.subtract(k.at);
        return d.y > -1 && d.y < 3.6 && Math.abs(d.x * f.x + d.z * f.z) < thick && Math.abs(-d.x * f.z + d.z * f.x) < 1.1;
    }

    private static void ash(ServerLevel level, Projectile p) {
        level.sendParticles(Spark.flame(1), p.getX(), p.getY(), p.getZ(), 5, 0.1, 0.1, 0.1, 0.03);
        level.sendParticles(Spark.glow(0x2A2624, 1.4f), p.getX(), p.getY(), p.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
        p.discard();
    }

    // ---- Burning Aura

    private static boolean aura(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        warn(sp);
        Ongoing.stop(sp, "burning_aura");
        Conjured ground = Conjured.make(level, Conjured.Kind.EMBERS, sp.position(), 0, sp, AURA_TICKS, (float) AURA_RADIUS, null), ring = Conjured.make(level, Conjured.Kind.FLAME_RING, sp.position(), 0, sp, AURA_TICKS, 2.4f, null).painted(0, 0, 1.5f);
        Ongoing.start(sp, "burning_aura", t -> {
            if (t % 10 == 5) {
                for (LivingEntity e : Captains.enemies(sp, sp.position(), AURA_RADIUS)) {
                    if (Math.abs(e.getY() - sp.getY()) < 4) {
                        Captains.hit(sp, e, 2.6f * power(sp));
                        ignite(sp, e, 3);
                    }
                }
            }
            if (t % 2 == 0) {
                double a = level.random.nextDouble() * Math.PI * 2, q = Math.sqrt(level.random.nextDouble()) * AURA_RADIUS;
                level.sendParticles(Spark.flame(1.1f), sp.getX() + Math.cos(a) * q, sp.getY() + 0.2, sp.getZ() + Math.sin(a) * q, 1, 0.1, 0.1, 0.1, 0.03);
            }
            if (t % 30 == 0) {
                Captains.sound(sp, sp.position(), SoundEvents.FIRE_AMBIENT, 2, 0.9f);
            }
            return t < AURA_TICKS;
        }, () -> {
            ground.finish();
            ring.finish();
        });
        level.sendParticles(Spark.flame(2), sp.getX(), sp.getY() + 0.6, sp.getZ(), 40, 1.2, 0.5, 1.2, 0.12);
        Captains.sound(sp, sp.position(), Sounds.FIRE.get(), 1.6f, Sounds.near(0.4f));
        return true;
    }

    // ---- Jokaku Enjo

    private static boolean cage(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        LivingEntity seen = AbilityHelpers.lookTarget(sp, 26);
        Vec3 look = seen != null ? seen.position() : AbilityHelpers.lookPoint(sp, 26), g = Captains.ground(level, look.x, look.y, look.z), mid = g != null ? g : look;
        warn(sp);
        List<Conjured> parts = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            Vec3 p = mid.add(Math.cos(a) * CAGE_RADIUS, 0, Math.sin(a) * CAGE_RADIUS), at = Captains.ground(level, p.x, p.y, p.z);
            parts.add(Conjured.make(level, Conjured.Kind.FLAMES, at != null ? at : p, (float) Math.toDegrees(a) - 90, sp, CAGE_TICKS, 1.02f, null).painted(0, 0, 5.4f));
        }
        parts.add(Conjured.make(level, Conjured.Kind.EMBERS_STILL, mid, 0, sp, CAGE_TICKS, (float) CAGE_RADIUS, null));
        Ongoing.stop(sp, "jokaku_enjo");
        Ongoing.start(sp, "jokaku_enjo", t -> {
            for (LivingEntity e : Captains.enemies(sp, mid, CAGE_RADIUS + 0.8)) {
                Vec3 out = e.position().subtract(mid).multiply(1, 0, 1);
                double most = CAGE_RADIUS - 0.5 - e.getBbWidth() / 2;
                if (Math.abs(e.getY() - mid.y) < 7 && out.length() > most) { // nobody walks out
                    Vec3 in = mid.add(out.normalize().scale(Math.max(0, most - 0.4)));
                    e.teleportTo(in.x, e.getY(), in.z);
                    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                    e.hurtMarked = true;
                }
                if (t % 10 == 9) {
                    Captains.hit(sp, e, 4.2f * power(sp));
                    ignite(sp, e, 4);
                }
            }
            if (t % 2 == 0) {
                level.sendParticles(Spark.flame(1.5f), mid.x, mid.y + 0.3, mid.z, 3, 2.4, 0.2, 2.4, 0.05);
            }
            if (t % 25 == 0) {
                Captains.sound(sp, mid, SoundEvents.FIRE_AMBIENT, 3, 0.6f);
            }
            if (t == CAGE_TICKS - 1) { // and it falls in
                for (LivingEntity e : Captains.enemies(sp, mid, CAGE_RADIUS + 0.5)) {
                    Captains.hit(sp, e, 16 * power(sp));
                }
                level.sendParticles(Spark.flame(3), mid.x, mid.y + 1.4, mid.z, 110, 2, 1.4, 2, 0.14);
                level.sendParticles(Spark.glow(GOLD, 5), mid.x, mid.y + 1.4, mid.z, 30, 1.4, 1, 1.4, 0.1);
                Captains.sound(sp, mid, Sounds.BLAST.get(), 2.4f, Sounds.near(0.6f));
            }
            return t < CAGE_TICKS;
        }, () -> parts.forEach(Conjured::finish));
        Captains.sound(sp, mid, Sounds.FIRE.get(), 2.4f, Sounds.near(0.4f));
        return true;
    }

    // ---- Bankai

    private static void bankaiStart(ServerPlayer sp) {
        com.ssbleach.zanpakuto.Scenes.aspect(sp, "yamamoto");
        ServerLevel level = sp.serverLevel();
        Conjured ground = Conjured.make(level, Conjured.Kind.EMBERS, sp.position(), 0, sp, BANKAI_TICKS + 10, 3, null), sword = Conjured.make(level, Conjured.Kind.BLADE_FIRE, sp.position(), 0, sp, BANKAI_TICKS + 10, 1, null);
        Ongoing.stop(sp, "zanka");
        Ongoing.start(sp, "zanka", t -> t < 40 || inBankai(sp), () -> {
            ground.finish();
            sword.finish();
        });
        // All of it rushes in at once.
        for (int i = 0; i < 80; i++) {
            Vec3 out = new Vec3(level.random.nextGaussian(), level.random.nextDouble() * 1.3, level.random.nextGaussian()).normalize().scale(3.4);
            level.sendParticles(i % 3 == 0 ? Spark.flame(1.6f) : Spark.glow(i % 2 == 0 ? ORANGE : GOLD, 1.2f), sp.getX() + out.x, sp.getY() + 0.8 + out.y, sp.getZ() + out.z, 0, -out.x, -out.y, -out.z, 0.12);
        }
        Captains.sound(sp, sp.position(), SoundEvents.FIRE_EXTINGUISH, 1.6f, 0.4f);
        Captains.sound(sp, sp.position(), Sounds.BANKAI.get(), 1.2f, 0.5f);
        Captains.title(sp, "zanka_no_tachi");
    }

    private static void bankaiTick(ServerPlayer sp, int ticks) {
        ServerLevel level = sp.serverLevel();
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(2.6), p -> p.getOwner() != sp && p.getDeltaMovement().lengthSqr() > 0.01)) {
            ash(level, p);
        }
        if (ticks % 4 == 0) {
            level.sendParticles(Spark.glow(ORANGE, 0.7f), sp.getX(), sp.getY() + 1, sp.getZ(), 2, 0.6, 0.7, 0.6, 0.03);
        }
    }

    /** What a blow has to be before armor for all of it to land. */
    static float through(LivingEntity e, float amount) {
        float left = CombatRules.getDamageAfterAbsorb(amount, e.getArmorValue(), (float) e.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        return left <= 0 ? amount : amount * Math.min(4, amount / left);
    }

    private static final class Passive implements AspectPassive {
        @Override
        public float onTakeDamage(ServerPlayer sp, DamageSource source, float amount) {
            if (source.is(DamageTypeTags.IS_FIRE)) {
                sp.clearFire();
                return 0;
            }
            return amount;
        }

        @Override
        public float onDealDamage(ServerPlayer sp, LivingEntity target, DamageSource source, float amount) {
            if (inBankai(sp) && source.is(DamageTypes.PLAYER_ATTACK) && target.distanceToSqr(sp) < 36 && AbilityApi.running(sp) == null) {
                ignite(sp, target, 5);
                Vec3 p = target.getBoundingBox().getCenter();
                sp.serverLevel().sendParticles(Spark.flame(1.8f), p.x, p.y, p.z, 10, 0.3, 0.4, 0.3, 0.06);
                return through(target, amount);
            }
            return amount;
        }

        @Override
        public void tickSecond(ServerPlayer sp) {
            float drain = DRAIN * PlayerSoulApi.maxEssence(sp) * (FIRES.stream().filter(f -> Ongoing.running(sp, f)).count() + (inBankai(sp) ? 0.5f : 0));
            if (drain <= 0 || sp.getAbilities().instabuild) {
                return;
            }
            float has = PlayerSoulApi.essence(sp);
            PlayerSoulApi.setEssence(sp, Math.max(0, has - drain));
            if (has < drain && sp.getHealth() > 2) {
                sp.setHealth(Math.max(2, sp.getHealth() - 1));
                sp.hurtMarked = true;
                Captains.say(sp, "aspect.ssbleach.yamamoto.drained");
            }
        }

        @Override
        public void onRemoved(ServerPlayer sp) {
            Ongoing.stop(sp, null);
        }
    }
}
