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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The Aizen Aspect: nothing he does is where it seems to be. */
public final class Aizen {
    public static final ResourceLocation ASPECT = SsBleach.id("aizen"), DECOY = SsBleach.id("decoy"), KYOKA = SsBleach.id("kyoka_suigetsu"), BAKUDO = SsBleach.id("bakudo"), KUROHITSUGI = SsBleach.id("kurohitsugi"),
            BANKAI = SsBleach.id("hogyoku_form");

    public static final int DECOY_TICKS = 160, KYOKA_TICKS = 200, BOSS_KYOKA = 60, BAKUDO_TICKS = 100, OPENING = 240, BANKAI_TICKS = 1200, STAGE = 240;
    static final double KYOKA_RADIUS = 12, BOX = 2.7;
    /** What he does before anyone has been fooled, and after. */
    static final float PLAIN = 0.6f, OPEN = 1.25f, BOUND_BONUS = 1.25f, PER_STAGE = 0.1f;
    /** When the black box is shut, and when it folds in. */
    public static final int BOX_SHUT = 14, BOX_CRUSH = 34, BOX_TICKS = 46;
    private static final int LILAC = 0xC9A6FF, VIOLET = 0x8A4DFF, GOLD = 0xFFE08A;

    private record Lie(UUID by, long until) {
    }

    private static final Map<UUID, Long> OPENED = new HashMap<>();
    private static final Map<UUID, Lie> DECEIVED = new HashMap<>();

    private Aizen() {
    }

    public static void register() {
        Captains.note(AbilityApi.register(AbilityDefinition.instant(DECOY).cost(18).cooldown(240).minRank(Rank.SLEEPER).onActivate(Aizen::decoy).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(KYOKA).cost(40).cooldown(560).minRank(Rank.ASCENDED).onActivate(Aizen::kyoka).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.instant(BAKUDO).cost(40).cooldown(360).minRank(Rank.TRANSCENDENT).onActivate(Aizen::bakudo).build()));
        Captains.note(AbilityApi.register(AbilityDefinition.charged(KUROHITSUGI, 30).minCharge(1).cost(150).cooldown(2800).minRank(Rank.SUPREME).onActivate(Aizen::box).build()));
        Captains.note(TransformationApi.register(TransformationDefinition.builder(BANKAI).minRank(Rank.TRANSCENDENT).cost(50).upkeep(4).duration(BANKAI_TICKS).cooldown(2400)
                .modifier(Attributes.MOVEMENT_SPEED, 0.1, Operation.MULTIPLY_TOTAL).modifier(Attributes.ARMOR, 4, Operation.ADDITION)
                .onStart(Aizen::bankaiStart).onTick(Aizen::bankaiTick).build()));
        Captains.BANKAIS.add(BANKAI);
        Captains.note(AspectRegistryApi.register(AspectDefinition.builder(ASPECT).rank(Rank.DIVINE).weight(2).rare(true)
                .ability(0, DECOY).ability(1, Ichigo.FLASH_STEP).ability(2, KYOKA).ability(3, BAKUDO).ability(4, KUROHITSUGI).passive(new Passive()).transformation(BANKAI).build()));
        Captains.note(MemoryApi.register(MemoryDefinition.builder(KYOKA).item(KYOKA).rarity("epic").color(LILAC)
                .attribute(new ResourceLocation("generic.attack_damage"), 2, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .drop(SsBleach.id("adjuchas"), 0.02f).drop(SsBleach.id("shirotsuno"), 0.15f).build()));
    }

    public static boolean inBankai(ServerPlayer sp) {
        return BANKAI.equals(TransformationApi.current(sp));
    }

    private static int lasts(ServerPlayer sp, int ticks) {
        return sp.getMainHandItem().is(ModItems.KYOKA_SUIGETSU.get()) ? ticks * 7 / 5 : ticks;
    }

    /** Someone fell for it: from now on, and for a while, he hits as hard as he can. */
    static void landed(ServerPlayer sp) {
        if (!Aizen.ASPECT.equals(com.shadowslavemod.api.soul.PlayerSoulApi.aspect(sp))) {
            return;
        }
        if (!open(sp)) {
            Captains.say(sp, "aspect.ssbleach.aizen.landed");
            sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1, 0.6f);
        }
        OPENED.put(sp.getUUID(), sp.level().getGameTime() + OPENING);
    }

    public static boolean open(ServerPlayer sp) {
        return OPENED.getOrDefault(sp.getUUID(), 0L) > sp.level().getGameTime();
    }

    static void forget(ServerPlayer sp) {
        OPENED.remove(sp.getUUID());
    }

    /** Whether this one can't tell friend from enemy right now. */
    public static boolean deceived(Entity e) {
        Lie lie = DECEIVED.get(e.getUUID());
        if (lie == null) {
            return false;
        }
        if (e.level().getGameTime() > lie.until) {
            DECEIVED.remove(e.getUUID());
            return false;
        }
        return true;
    }

    // ---- Decoy

    private static boolean decoy(AbilityContext c) {
        ServerPlayer sp = c.player();
        for (Decoy old : sp.serverLevel().getEntitiesOfClass(Decoy.class, sp.getBoundingBox().inflate(64), d -> sp.getUUID().equals(d.getOwnerUUID()))) {
            old.shatter();
        }
        Decoy.of(sp, 16 * Power.scale(sp), lasts(sp, DECOY_TICKS));
        sp.serverLevel().sendParticles(Spark.shard(0xE4D8FF, 1.4f), sp.getX(), sp.getY() + 1, sp.getZ(), 16, 0.3, 0.6, 0.3, 0.08);
        Captains.sound(sp, sp.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4f, 1);
        return true;
    }

    // ---- Kyoka Suigetsu

    private static boolean kyoka(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        List<LivingEntity> all = Captains.enemies(sp, sp.position(), KYOKA_RADIUS);
        if (all.isEmpty()) {
            Captains.say(sp, "ability.ssbleach.kyoka_suigetsu.nobody");
            return false;
        }
        long now = level.getGameTime();
        for (LivingEntity e : all) {
            if (e instanceof Player p) {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false), sp);
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false), sp);
            } else {
                DECEIVED.put(e.getUUID(), new Lie(sp.getUUID(), now + lasts(sp, Captains.strong(e) ? BOSS_KYOKA : KYOKA_TICKS)));
            }
        }
        landed(sp);
        Vec3 g = Captains.ground(level, sp.getX(), sp.getY(), sp.getZ());
        Conjured.make(level, Conjured.Kind.RIPPLE, g != null ? g : sp.position(), 0, sp, 26, (float) KYOKA_RADIUS, null).painted(LILAC, 0, 0);
        List<LivingEntity> fooled = all.stream().filter(e -> e instanceof Mob).toList();
        Ongoing.stop(sp, "kyoka");
        Ongoing.start(sp, "kyoka", t -> {
            boolean any = false;
            for (LivingEntity e : fooled) {
                if (!e.isAlive() || e.level() != level || !deceived(e)) {
                    continue;
                }
                any = true;
                Mob m = (Mob) e;
                if (t % 8 == 0 || m.getTarget() == sp) {
                    // Whoever else is near looks just like him. Failing that, there's nobody there at all.
                    LivingEntity other = level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(16), o -> o != e && o.isAlive() && !(o instanceof Player) && o instanceof Mob && com.ssbleach.combat.Foes.is(sp, o)).stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(e))).orElse(null);
                    if (other == null) {
                        m.getNavigation().stop();
                    }
                    m.setLastHurtByMob(null);
                    m.setTarget(other);
                }
                if (t % 5 == 0) {
                    level.sendParticles(Spark.shard(0xE4D8FF, 0.9f), e.getX(), e.getY() + e.getBbHeight() + 0.25, e.getZ(), 1, 0.25, 0.05, 0.25, 0.01);
                }
            }
            return any;
        }, () -> fooled.forEach(e -> DECEIVED.remove(e.getUUID())));
        Captains.sound(sp, sp.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1.6f, 0.7f);
        Captains.sound(sp, sp.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.8f, 0.6f);
        return true;
    }

    // ---- Bakudo

    private static boolean bakudo(AbilityContext c) {
        ServerPlayer sp = c.player();
        LivingEntity foe = AbilityHelpers.lookTarget(sp, 22);
        if (foe == null || !com.ssbleach.combat.Foes.is(sp, foe)) {
            Captains.say(sp, "ability.ssbleach.bakudo.nobody");
            return false;
        }
        boolean held = Captains.bind(sp, foe, BAKUDO_TICKS);
        Conjured.make(sp.serverLevel(), Conjured.Kind.RODS, foe.position(), sp.getYRot(), foe, BAKUDO_TICKS + 4, 1, k -> k.tickCount < 3 || foe.hasEffect(held ? Captains.BOUND.get() : MobEffects.MOVEMENT_SLOWDOWN)).painted(GOLD, 0xFFFBE8, 0);
        Captains.sound(sp, foe.position(), Sounds.CUT.get(), 1.6f, Sounds.near(1.4f));
        Captains.sound(sp, foe.position(), SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.7f);
        return true;
    }

    // ---- Kurohitsugi

    private static boolean box(AbilityContext c) {
        ServerPlayer sp = c.player();
        ServerLevel level = sp.serverLevel();
        LivingEntity seen = AbilityHelpers.lookTarget(sp, 26);
        Vec3 look = seen != null ? seen.position() : AbilityHelpers.lookPoint(sp, 26), g = Captains.ground(level, look.x, look.y, look.z), mid = g != null ? g : look;
        float tall = Math.max(5.4f, seen != null ? Math.min(12.5f, seen.getBbHeight() + 1.2f) : 0);
        Conjured.make(level, Conjured.Kind.COFFIN, mid, sp.getYRot(), sp, BOX_TICKS, (float) BOX, null).painted(VIOLET, 0, tall);
        Ongoing.start(sp, "kurohitsugi", t -> {
            List<LivingEntity> in = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(mid, mid).inflate(BOX, 0, BOX).expandTowards(0, tall, 0), e -> com.ssbleach.combat.Foes.is(sp, e));
            if (t < BOX_CRUSH) {
                for (LivingEntity e : in) {
                    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                    if (t == BOX_SHUT) {
                        Captains.bind(sp, e, BOX_CRUSH - BOX_SHUT + 4);
                    }
                }
            }
            if (t == BOX_SHUT) {
                Captains.sound(sp, mid, SoundEvents.IRON_DOOR_CLOSE, 2.4f, 0.4f);
            }
            if (t == BOX_CRUSH) {
                in.forEach(e -> Captains.hit(sp, e, 34 * Power.scale(sp)));
                level.sendParticles(Spark.shard(0x3A2A55, 3), mid.x, mid.y + tall * 0.45, mid.z, 90, 1.2, tall * 0.25, 1.2, 0.3);
                level.sendParticles(Spark.glow(VIOLET, 5), mid.x, mid.y + tall * 0.4, mid.z, 34, 0.9, tall * 0.22, 0.9, 0.1);
                Captains.sound(sp, mid, Sounds.BLAST.get(), 2.2f, Sounds.near(0.5f));
                Captains.sound(sp, mid, SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
            }
            return t < BOX_CRUSH + 1;
        }, () -> { });
        Captains.sound(sp, mid, Sounds.CERO_CHARGE.get(), 2, Sounds.near(0.6f));
        return true;
    }

    // ---- The Hogyoku

    static int stage(int ticks) {
        return Math.min(4, ticks / STAGE);
    }

    private static final Map<UUID, Integer> GROWN = new HashMap<>();

    private static void bankaiStart(ServerPlayer sp) {
        com.ssbleach.zanpakuto.Scenes.aspect(sp, "aizen");
        ServerLevel level = sp.serverLevel();
        GROWN.put(sp.getUUID(), 0);
        Conjured halo = Conjured.make(level, Conjured.Kind.HALO, sp.position(), 0, sp, BANKAI_TICKS + 10, 1, k -> {
            k.setTall(GROWN.getOrDefault(sp.getUUID(), 0));
            return true;
        }).painted(LILAC, 0xFFFFFF, 0);
        Ongoing.stop(sp, "hogyoku");
        Ongoing.start(sp, "hogyoku", t -> t < 40 || inBankai(sp), () -> {
            halo.finish();
            GROWN.remove(sp.getUUID());
        });
        level.sendParticles(Spark.glow(LILAC, 4), sp.getX(), sp.getY() + 1.2, sp.getZ(), 40, 0.8, 0.9, 0.8, 0.08);
        level.sendParticles(Spark.shard(0xF2ECFF, 1.8f), sp.getX(), sp.getY() + 1.2, sp.getZ(), 40, 0.6, 0.8, 0.6, 0.12);
        Captains.sound(sp, sp.position(), Sounds.BANKAI.get(), 1.4f, 1.3f);
        Captains.title(sp, "hogyoku_form");
    }

    private static void bankaiTick(ServerPlayer sp, int ticks) {
        int s = stage(ticks);
        if (s > GROWN.getOrDefault(sp.getUUID(), 0)) {
            GROWN.put(sp.getUUID(), s);
            Captains.say(sp, "transformation.ssbleach.hogyoku_form.grows", s);
            sp.serverLevel().sendParticles(Spark.glow(LILAC, 3.4f), sp.getX(), sp.getY() + 1.2, sp.getZ(), 26, 0.7, 0.8, 0.7, 0.07);
            Captains.sound(sp, sp.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.8f, 0.7f + 0.15f * s);
        }
        if (ticks % 20 == 10) {
            sp.heal(1 + 0.5f * s);
        }
        if (ticks % 6 == 0) {
            sp.serverLevel().sendParticles(Spark.glow(LILAC, 0.9f), sp.getX(), sp.getY() + 1.1, sp.getZ(), 1, 0.5, 0.6, 0.5, 0.01);
        }
    }

    private static final class Passive implements AspectPassive {
        @Override
        public float onDealDamage(ServerPlayer sp, LivingEntity target, DamageSource source, float amount) {
            return amount * (open(sp) ? OPEN : PLAIN) * (target.hasEffect(Captains.BOUND.get()) ? BOUND_BONUS : 1) * (1 + PER_STAGE * (inBankai(sp) ? GROWN.getOrDefault(sp.getUUID(), 0) : 0));
        }

        @Override
        public void onRemoved(ServerPlayer sp) {
            OPENED.remove(sp.getUUID());
            GROWN.remove(sp.getUUID());
            Ongoing.stop(sp, null);
        }
    }
}
