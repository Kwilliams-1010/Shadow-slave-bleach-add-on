package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.ability.AbilityDefinition;
import com.shadowslavemod.api.aspect.AspectDefinition;
import com.shadowslavemod.api.aspect.AspectPassive;
import com.shadowslavemod.api.aspect.AspectRegistryApi;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.zanpakuto.Arts;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * An Aspect of the add-on's own: somebody's job in the town between worlds, and what it turns into when they're strong enough.
 * Its weapon is the player's own zanpakutō.
 */
public abstract class Calling implements AspectPassive {
    /** What each of the five slots asks of a soul. */
    private static final Rank[] SLOTS = {Rank.SLEEPER, Rank.AWAKENED, Rank.ASCENDED, Rank.TRANSCENDENT, Rank.SUPREME};
    static final int STAR = 15, BLADE = 16, BOIL = 17, WAIL = 18, HOLE = 19, MAW = 20, LEGS = 21, WEB = 22, SPIKES = 23, SWORD = 24, SERPENTS = 25, PUPPET = 26, RIBS = 27, BONEHAND = 28, CLAW = 29, EYE = 30, CHAINS = 31, SCYTHE = 33, TOMB = 34, TENTACLES = 35, FAULT = 36, MASK = 37, STORM = 2, WIND = 3, MOON = 5, BLOOD = 6;
    /** Your own blade in your hand makes everything here hit harder, and so does a Bankai. */
    public static final float OWN_BLADE = 1.15f, IN_BANKAI = 1.15f;

    public final ResourceLocation id, bankai;
    public final Rank rank;
    public final int color;
    final ResourceLocation[] abilities = new ResourceLocation[5];
    private final int weight;
    private final int[] cost, rest;
    /** The rarer the Aspect, the heavier its hand. */
    private final float grade;

    Calling(String name, Rank rank, int weight, int color, String bankai, String[] abilities, int[] cost, int[] rest) {
        id = SsBleach.id(name);
        this.bankai = SsBleach.id(bankai);
        this.rank = rank;
        this.weight = weight;
        this.color = color;
        this.cost = cost;
        this.rest = rest;
        for (int i = 0; i < 5; i++) {
            this.abilities[i] = SsBleach.id(abilities[i]);
        }
        grade = gradeOf(rank);
    }

    static float gradeOf(Rank r) {
        return 0.72f + 0.05f * Math.max(0, r.ordinal() - Rank.SLEEPER.ordinal());
    }

    void register() {
        for (int i = 0; i < 5; i++) {
            int slot = i;
            Captains.note(AbilityApi.register(AbilityDefinition.instant(abilities[i]).cost(cost[i]).cooldown(rest[i]).minRank(SLOTS[i]).onActivate(c -> use(c.player(), slot)).build()));
        }
        Captains.note(TransformationApi.register(shape(TransformationDefinition.builder(bankai).minRank(Rank.TRANSCENDENT).cost(45).upkeep(4).duration(1200).cooldown(2400))
                .onStart(sp -> {
                    com.ssbleach.zanpakuto.Scenes.aspect(sp, id.getPath());
                    begins(sp);
                    sound(sp, sp.position(), Sounds.SHIKAI.get(), 1.4f, 0.9f);
                    dust(sp, sp.position().add(0, 1, 0), 90, 1.4, 2.4f);
                    ripple(sp, sp.position(), 7);
                    Captains.title(sp, bankai.getPath());
                }).onTick((sp, t) -> {
                    if (!com.ssbleach.zanpakuto.Clash.in(sp)) { // it has its hands full
                        bankai(sp, t);
                    }
                }).build()));
        Captains.BANKAIS.add(bankai);
        AspectDefinition.Builder b = AspectDefinition.builder(id).rank(rank).weight(weight).rare(rank.atLeast(Rank.TRANSCENDENT)).passive(this).transformation(bankai);
        for (int i = 0; i < 5; i++) {
            b.ability(i, abilities[i]);
        }
        Captains.note(AspectRegistryApi.register(b.build()));
    }

    /** @return false if it couldn't be done; it has already said why */
    abstract boolean use(ServerPlayer sp, int slot);

    /** What the body gains in Bankai. */
    abstract TransformationDefinition.Builder shape(TransformationDefinition.Builder b);

    void begins(ServerPlayer sp) {
    }

    abstract void bankai(ServerPlayer sp, int ticks);

    @Override
    public void onRemoved(ServerPlayer sp) {
        Ongoing.stop(sp, null);
    }

    /** The world's been closed. Times from it mean nothing in the next one. */
    void forget() {
    }

    boolean released(ServerPlayer sp) {
        return bankai.equals(TransformationApi.current(sp));
    }

    // ---- hands and eyes

    /** Damage before armour, for someone of this rank. */
    float power(ServerPlayer sp) {
        return Power.scale(sp) * grade * (ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) ? OWN_BLADE : 1) * (released(sp) ? IN_BANKAI : 1);
    }

    /** Hits everyone given. @return how much it took off them altogether */
    float strike(ServerPlayer sp, List<LivingEntity> who, float damage) {
        float took = 0, hit = damage * power(sp);
        for (LivingEntity e : who) {
            if (e.isAlive()) {
                float had = e.getHealth();
                e.invulnerableTime = 0;
                e.hurt(sp.damageSources().playerAttack(sp), hit);
                took += Math.max(0, had - Math.max(0, e.getHealth()));
            }
        }
        return took;
    }

    static List<LivingEntity> foes(ServerPlayer sp, Vec3 at, double r) {
        return Foes.around(sp, at, r);
    }

    static Vec3 floor(ServerPlayer sp, Vec3 at) {
        return Arts.floor(sp.serverLevel(), at, 7);
    }

    static Vec3 round(Vec3 mid, double angle, double r) {
        return mid.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
    }

    static void give(LivingEntity e, MobEffect what, int ticks, int level) {
        boolean self = e instanceof ServerPlayer; // swirls belong round somebody else: round you, they're all you can see
        e.addEffect(new MobEffectInstance(what, ticks, level, false, !self, true));
    }

    static void say(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
    }

    static void nobody(ServerPlayer sp) {
        say(sp, "art.ssbleach.nobody");
    }

    /** Never the last of it. */
    static void pay(ServerPlayer sp, float health) {
        if (!sp.getAbilities().invulnerable && sp.getHealth() > 1) {
            sp.setHealth(Math.max(1, sp.getHealth() - health));
            sp.hurtMarked = true;
        }
    }

    /** One thing at a time under this name: a second use begins it again. */
    void lasting(ServerPlayer sp, String name, IntPredicate tick, Runnable end) {
        String full = id.getPath() + "/" + name;
        Ongoing.stop(sp, full);
        Ongoing.start(sp, full, tick, end);
    }

    /** Several of these can run together. */
    void also(ServerPlayer sp, IntPredicate tick) {
        Ongoing.start(sp, id.getPath(), tick, () -> { });
    }

    // ---- what it looks like

    Conjured show(ServerPlayer sp, int which, int how, Vec3 at, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, sp.getRandom().nextFloat() * 360, null, life, (float) size, null).art(which, how, color, 0xFFFFFF);
    }

    /** Out of the ground, with its face to whoever is looking that way. */
    Conjured facing(ServerPlayer sp, int which, Vec3 at, float looking, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, floor(sp, at), looking, null, life, (float) size, null).art(which, Conjured.RISE, color, 0xFFFFFF);
    }

    Conjured rise(ServerPlayer sp, int which, Vec3 at, int life, double size) {
        return show(sp, which, Conjured.RISE, at, life, size);
    }

    void mark(ServerPlayer sp, Vec3 at, int life, double r) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.MARK, at.add(0, 0.05, 0), 0, null, life, (float) r, null).painted(color, 0xFFFFFF, 0);
    }

    void ripple(ServerPlayer sp, Vec3 at, double r) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 14, (float) r, null).painted(color, 0xFFFFFF, 1);
    }

    void line(ServerPlayer sp, Vec3 from, Vec3 to, int life, float wide) {
        Vec3 way = to.subtract(from);
        if (way.length() > 0.1) {
            Conjured.make(sp.serverLevel(), Conjured.Kind.BEAM, from, 0, null, life, wide, null).painted(color, 0xFFFFFF, 1).point(way.normalize(), (float) way.length());
        }
    }

    void dust(ServerPlayer sp, Vec3 at, int n, double wide, float size) {
        sp.serverLevel().sendParticles(Spark.glow(color, size), at.x, at.y, at.z, n, wide, wide * 0.6, wide, 0.05);
    }

    static void sound(ServerPlayer sp, Vec3 at, SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    static Vec3 middle(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    static boolean direct(ServerPlayer sp, DamageSource s) {
        return s.getDirectEntity() == sp;
    }

    /** Everyone's Aspect is checked by Shadow Slave; this is for the few things that listen for themselves. */
    boolean has(ServerPlayer sp) {
        return id.equals(PlayerSoulApi.aspect(sp));
    }
}
