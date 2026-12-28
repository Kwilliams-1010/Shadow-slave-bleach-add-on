package com.ssbleach.magic;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.squad.Comrade;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the spells do. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
final class Ways {
    private static final int FLAME = 0, STORM = 2, WIND = 3, SHADOW = 4, MOON = 5, STONE = 7, RING = 8, LANTERN = 9, PAGE = 14;

    private Ways() {
    }

    // ---- small things they all need

    private static void sound(ServerLevel w, Vec3 at, SoundEvent s, float loud, float pitch) {
        w.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    private static Conjured art(ServerPlayer sp, Spell s, int which, int how, Vec3 at, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, sp.getRandom().nextFloat() * 360, null, life, (float) size, null).art(which, how, s.color, 0xFFFFFF);
    }

    private static void ripple(ServerPlayer sp, Spell s, Vec3 at, double r) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 14, (float) r, null).painted(s.color, 0xFFFFFF, 1);
    }

    private static void dust(ServerLevel w, int color, Vec3 at, int n, double wide, float size) {
        w.sendParticles(Spark.glow(color, size), at.x, at.y, at.z, n, wide, wide * 0.6, wide, 0.04);
    }

    private static boolean hit(ServerPlayer sp, LivingEntity e, float damage) {
        e.invulnerableTime = 0;
        return com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.SPELLS, () -> e.hurt(sp.damageSources().indirectMagic(sp, sp), damage));
    }

    private static Vec3 middle(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    static boolean great(LivingEntity e) {
        return e.getMaxHealth() >= 250 || e instanceof Player;
    }

    /** Held where they are. The great ones only slow down. */
    static void root(ServerPlayer sp, LivingEntity e, int ticks) {
        boolean big = great(e);
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, big ? ticks / 2 : ticks, big ? 2 : 9, false, false), sp);
        e.addEffect(new MobEffectInstance(MobEffects.JUMP, big ? 1 : ticks, big ? 0 : 128, false, false), sp);
        if (!big) {
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1, false, false), sp);
            e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            e.hurtMarked = true;
            if (e instanceof Mob m) {
                m.getNavigation().stop();
            }
        }
    }

    static boolean friend(ServerPlayer sp, LivingEntity e) {
        return e == sp || (e instanceof Player || e instanceof Comrade || e instanceof OwnableEntity o && sp.getUUID().equals(o.getOwnerUUID())) && !Foes.is(sp, e);
    }

    /** Anything on its way that wasn't sent by a friend. */
    private static void stopShots(ServerPlayer sp, AABB box, int color) {
        for (Projectile p : sp.serverLevel().getEntitiesOfClass(Projectile.class, box)) {
            if (!(p.getOwner() instanceof LivingEntity o && friend(sp, o)) && p.getDeltaMovement().lengthSqr() > 0.01) {
                dust(sp.serverLevel(), color, p.position(), 8, 0.15, 1);
                p.discard();
            }
        }
    }

    // ---- all of them

    /**
     * @param power how strong the caster is, how well they know it, and how much of it they said
     * @param said  how much of it they said, 0 to 1
     * @return false if there was nobody to do it to
     */
    static boolean cast(ServerPlayer sp, Spell s, float power, float said) {
        ServerLevel w = sp.serverLevel();
        Vec3 hand = Spells.hand(sp);
        String name = "spell " + s.id();
        Ongoing.stop(sp, name);
        switch (s) {
            case NEEDLE -> { // straight through
                Vec3 look = sp.getLookAngle(), eye = sp.getEyePosition(), end = sp.level().clip(new ClipContext(eye, eye.add(look.scale(34)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getLocation();
                LivingEntity aimed = Arts.target(sp, 34);
                if (aimed != null) {
                    end = middle(aimed).add(middle(aimed).subtract(hand).normalize().scale(1.5));
                }
                Conjured.streak(w, hand.add(0, -1, 0), end.add(0, -1, 0), s.color, 0xFFFFFF);
                Vec3 to = end.subtract(hand);
                int n = 0;
                for (LivingEntity e : Foes.around(sp, hand.add(to.scale(0.5)), to.length() / 2 + 2)) {
                    if (n < 4 && (e == aimed || e.getBoundingBox().inflate(0.45).clip(hand, end).isPresent())) {
                        hit(sp, e, 7 * power);
                        dust(w, s.color, middle(e), 12, 0.25, 1.4f);
                        n++;
                    }
                }
                sound(w, hand, Sounds.SPELL_CAST.get(), 0.9f, 1.4f);
            }
            case LANTERN -> { // it flies slowly, and then it doesn't
                Vec3 dir = sp.getLookAngle();
                LivingEntity aimed = Arts.target(sp, 30);
                Vec3[] at = {hand, dir.scale(0.95)};
                Conjured c = Conjured.make(w, Conjured.Kind.ART, hand.add(0, -0.7, 0), 0, null, 70, 0.55f, null).art(LANTERN, Conjured.SPIN, s.color, 0xFFF0C0);
                sound(w, hand, Sounds.FIRE.get(), 0.8f, 1.2f);
                Ongoing.start(sp, name, t -> {
                    if (aimed != null && aimed.isAlive()) {
                        at[1] = at[1].scale(0.75).add(middle(aimed).subtract(at[0]).normalize().scale(0.26)).normalize().scale(1.0);
                    }
                    Vec3 next = at[0].add(at[1]);
                    var wall = w.clip(new ClipContext(at[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
                    boolean stop = wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS || t > 44 || Foes.around(sp, next, 3).stream().anyMatch(e -> e.getBoundingBox().inflate(0.7).contains(next));
                    at[0] = stop ? wall.getLocation() : next;
                    c.setPos(at[0].x, at[0].y - 0.7, at[0].z);
                    dust(w, s.color, at[0], 2, 0.1, 1.3f);
                    if (!stop) {
                        return true;
                    }
                    c.discard();
                    Vec3 g = Arts.floor(w, at[0], 5);
                    art(sp, s, FLAME, Conjured.RISE, g, 22, 1.1);
                    ripple(sp, s, g, 4.5);
                    dust(w, 0xFFE0A0, at[0], 40, 1.6, 2);
                    sound(w, at[0], Sounds.BLAST.get(), 1.2f, 1.2f);
                    for (LivingEntity e : Foes.around(sp, at[0], 4.5)) {
                        hit(sp, e, 9.5f * power);
                        e.setSecondsOnFire(5);
                        Arts.shove(e, Arts.flat(middle(e).subtract(at[0])).scale(0.7).add(0, 0.3, 0));
                    }
                    return false;
                }, c::discard);
            }
            case STRING -> { // from one to the next, and never the same one twice
                LivingEntity first = Arts.target(sp, 24);
                if (first == null) {
                    return false;
                }
                Set<LivingEntity> had = new HashSet<>();
                LivingEntity[] next = {first};
                Vec3[] from = {hand};
                int most = 5 + Math.round(2 * said);
                Ongoing.start(sp, name, t -> {
                    if (t % 4 != 0) {
                        return true;
                    }
                    LivingEntity e = next[0];
                    Vec3 m = middle(e);
                    Conjured.streak(w, from[0].add(0, -1, 0), m.add(0, -1, 0), s.color, 0xFFFFFF);
                    art(sp, s, STORM, Conjured.STRIKE, Arts.floor(w, e.position(), 6), 10, 0.8);
                    sound(w, m, Sounds.STORM.get(), 0.7f, 1.1f + 0.05f * had.size());
                    hit(sp, e, 9 * power * (1 - 0.06f * had.size()));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false), sp);
                    had.add(e);
                    from[0] = m;
                    next[0] = Foes.around(sp, m, 9).stream().filter(x -> x.isAlive() && !had.contains(x)).min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(m))).orElse(null);
                    return next[0] != null && had.size() < most;
                }, () -> { });
            }
            case WIND -> { // three of them, walking away from you
                Vec3 look = Vec3.directionFromRotation(0, sp.getYRot());
                List<Conjured> c = new ArrayList<>();
                for (int k = -1; k <= 1; k++) {
                    c.add(art(sp, s, WIND, Conjured.RISE, sp.position().add(look.yRot((float) Math.toRadians(24 * k)).scale(2)), 34, 1.0));
                }
                sound(w, hand, Sounds.GALE.get(), 1.6f, 0.8f);
                Ongoing.start(sp, name, t -> {
                    for (int k = 0; k < 3; k++) {
                        Conjured x = c.get(k);
                        Vec3 p = Arts.floor(w, x.position().add(look.yRot((float) Math.toRadians(24 * (k - 1))).scale(0.42)), 4);
                        x.setPos(p);
                        if (t % 6 == 2) {
                            for (LivingEntity e : Foes.around(sp, p.add(0, 1, 0), 2.6)) {
                                hit(sp, e, 4.2f * power);
                                Arts.shove(e, look.scale(0.55).add(0, 0.42, 0));
                            }
                        }
                    }
                    return t < 32;
                }, () -> { });
            }
            case MOONS -> { // one, and then the other
                Vec3 p = Arts.aim(sp, 26);
                Conjured.seal(w, p, 6.5, 5, s.color, 0xFFFFFF, 1, 46);
                Ongoing.start(sp, name, t -> {
                    if (t == 1 || t == 15) { // each lands ten ticks before it goes
                        art(sp, s, MOON, Conjured.FALL, p.add(t == 1 ? -1.2 : 1.2, 0, 0), 24, 2.0);
                    }
                    if (t == 14 || t == 28) {
                        ripple(sp, s, p, 7);
                        dust(w, s.color, p.add(0, 1, 0), 60, 3, 2.2f);
                        sound(w, p, Sounds.BLAST.get(), 1.8f, 0.9f);
                        sound(w, p, Sounds.MOONLIGHT.get(), 1.4f, 0.7f);
                        for (LivingEntity e : Foes.around(sp, p, 6.5)) {
                            hit(sp, e, 15 * power);
                            Arts.shove(e, new Vec3(0, t == 14 ? 0.55 : -0.3, 0));
                        }
                    }
                    return t < 30;
                }, () -> { });
            }
            case NIGHT -> { // everything goes in, and then there's no in
                Vec3 p = Arts.aim(sp, 26);
                double r = 9;
                Conjured.seal(w, p, r, 4, 0x2A1650, s.color, 6, 66);
                for (int k = 0; k < 6; k++) {
                    double a = Math.toRadians(60 * k);
                    art(sp, s, SHADOW, Conjured.RISE, Arts.floor(w, p.add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 5), 62, 1.5);
                }
                sound(w, p, Sounds.DUSK.get(), 2, 0.6f);
                Ongoing.start(sp, name, t -> {
                    if (t < 54) {
                        for (LivingEntity e : Foes.around(sp, p, r)) {
                            Vec3 in = p.subtract(e.position());
                            if (in.horizontalDistance() > 1.2) {
                                Arts.shove(e, Arts.flat(in).scale(0.10));
                            }
                            if (t % 10 == 4) {
                                hit(sp, e, 2.6f * power);
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, false), sp);
                                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false), sp);
                            }
                        }
                        double a = t * 0.7, q = r * (1 - t / 60.0);
                        for (int k = 0; k < 4; k++) {
                            dust(w, k % 2 == 0 ? 0x1A0E30 : s.color, p.add(Math.cos(a + k * 1.57) * q, 0.6 + 0.05 * t, Math.sin(a + k * 1.57) * q), 2, 0.2, 2.4f);
                        }
                        if (t % 14 == 0) {
                            sound(w, p, Sounds.HEARTBEAT.get(), 2, 0.7f + 0.01f * t);
                        }
                        return true;
                    }
                    art(sp, s, SHADOW, Conjured.RISE, p, 16, 2.6);
                    ripple(sp, s, p, r + 2);
                    dust(w, 0xFFFFFF, p.add(0, 1.5, 0), 80, 2.5, 2.4f);
                    sound(w, p, Sounds.LAST_BLOW.get(), 1.6f, 0.8f);
                    for (LivingEntity e : Foes.around(sp, p, r)) {
                        hit(sp, e, 34 * power);
                    }
                    return false;
                }, () -> { });
            }
            case STAY -> {
                LivingEntity e = Arts.target(sp, 20);
                if (e == null) {
                    return false;
                }
                int ticks = Math.round(50 + 50 * said);
                root(sp, e, ticks);
                Conjured c = art(sp, s, RING, Conjured.FLAT, e.position().add(0, e.getBbHeight() * 0.45, 0), ticks, Math.max(0.5, e.getBbWidth() * 0.75));
                Ongoing.start(sp, name, t -> {
                    c.setPos(e.position().add(0, e.getBbHeight() * 0.45, 0));
                    return t < ticks && e.isAlive();
                }, c::finish);
                sound(w, middle(e), Sounds.BIND.get(), 1, 1.2f);
            }
            case KNOTS -> { // what's done to one is done to all
                LivingEntity first = Arts.target(sp, 22);
                if (first == null) {
                    return false;
                }
                List<LivingEntity> who = new ArrayList<>(Foes.around(sp, first.position(), 7).stream().sorted(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(first))).limit(6).toList());
                int ticks = Math.round(100 + 100 * said);
                Knot k = new Knot(sp, who);
                KNOTS.add(k);
                who.forEach(e -> {
                    root(sp, e, ticks / 4);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false), sp);
                });
                sound(w, middle(first), Sounds.BIND.get(), 1.2f, 0.9f);
                Ongoing.start(sp, name, t -> {
                    who.removeIf(e -> !e.isAlive() || e.distanceToSqr(first) > 900);
                    if (t % 12 == 0) {
                        for (int i = 1; i < who.size(); i++) {
                            Conjured.streak(w, middle(who.get(i - 1)).add(0, -1, 0), middle(who.get(i)).add(0, -1, 0), s.color, 0xFFE0E8);
                        }
                    }
                    return t < ticks && !who.isEmpty();
                }, () -> KNOTS.remove(k));
            }
            case WALL -> {
                Vec3 look = Vec3.directionFromRotation(0, sp.getYRot()), side = look.yRot((float) Math.PI / 2), o = Arts.floor(w, sp.position().add(look.scale(2.6)), 4);
                int ticks = Math.round(120 + 80 * said);
                for (int k = -1; k <= 1; k++) {
                    art(sp, s, PAGE, Conjured.RISE, o.add(side.scale(2.1 * k)), ticks, 0.95);
                }
                sound(w, o, Sounds.WARD.get(), 1.1f, 1.1f);
                Ongoing.start(sp, name, t -> {
                    AABB box = new AABB(o, o).inflate(4.2, 3.4, 4.2);
                    for (Projectile p : w.getEntitiesOfClass(Projectile.class, box)) {
                        Vec3 d = p.position().subtract(o);
                        if (Math.abs(d.dot(look)) < 1.4 && Math.abs(d.dot(side)) < 3.4) {
                            stopShots(sp, p.getBoundingBox().inflate(0.01), s.color);
                        }
                    }
                    for (LivingEntity e : Foes.around(sp, o, 4.6)) {
                        Vec3 d = e.position().subtract(o);
                        double in = d.dot(look);
                        if (Math.abs(d.dot(side)) < 3.3 && in > -0.9 && in < 1.3) {
                            Arts.shove(e, look.scale(0.38).add(0, 0.05, 0));
                            if (t % 10 == 0) {
                                hit(sp, e, 1.2f * power);
                            }
                        }
                    }
                    return t < ticks;
                }, () -> { });
            }
            case CHAINS -> { // whichever of you is lighter
                LivingEntity e = Arts.target(sp, 28);
                if (e == null) {
                    return false;
                }
                boolean big = e.getMaxHealth() >= 250;
                hit(sp, e, 6 * power);
                sound(w, middle(e), Sounds.BIND.get(), 1.2f, 0.7f);
                Ongoing.start(sp, name, t -> {
                    if (t % 4 == 0) {
                        Conjured.streak(w, Spells.hand(sp).add(0, -1, 0), middle(e).add(0, -1, 0), s.color, 0xFFFFFF);
                    }
                    Vec3 way = sp.position().subtract(e.position());
                    if (!e.isAlive() || way.length() < 3) {
                        return false;
                    }
                    Vec3 pull = way.normalize().scale(big ? -1.15 : 1.15).add(0, 0.12, 0);
                    LivingEntity moved = big ? sp : e;
                    moved.setDeltaMovement(pull);
                    moved.hurtMarked = true;
                    moved.fallDistance = 0;
                    return t < 24;
                }, () -> {
                    if (big) {
                        sp.setDeltaMovement(sp.getDeltaMovement().scale(0.2));
                        sp.hurtMarked = true;
                    } else if (e.isAlive()) {
                        root(sp, e, Math.round(20 + 30 * said));
                    }
                });
            }
            case PILLARS -> {
                Vec3 p = Arts.aim(sp, 24);
                Conjured.seal(w, p, 5.5, 7, s.color, 0xFFFFFF, 0.8f, 90);
                int ticks = Math.round(50 + 50 * said);
                Ongoing.start(sp, name, t -> {
                    if (t % 3 == 0 && t < 15) {
                        double a = Math.toRadians(72 * (t / 3));
                        Vec3 q = Arts.floor(w, p.add(Math.cos(a) * 3.6, 0, Math.sin(a) * 3.6), 5);
                        art(sp, s, STONE, Conjured.RISE, q, 20 + ticks, 1.0);
                        sound(w, q, Sounds.STONE.get(), 1.1f, 0.9f);
                    }
                    if (t == 16) {
                        ripple(sp, s, p, 6);
                        for (LivingEntity e : Foes.around(sp, p, 5.5)) {
                            hit(sp, e, 11 * power);
                            root(sp, e, ticks);
                        }
                        sound(w, p, Sounds.BIND.get(), 1.4f, 0.7f);
                    }
                    return t < 17;
                }, () -> { });
            }
            case GATE -> { // nobody comes in
                Vec3 p = sp.position();
                double r = 6;
                int ticks = Math.round(140 + 100 * said);
                Conjured.seal(w, p, r, 8, s.color, 0xFFFFFF, 3.2f, ticks);
                for (int k = 0; k < 6; k++) {
                    double a = Math.toRadians(60 * k + 30);
                    art(sp, s, PAGE, Conjured.RISE, Arts.floor(w, p.add(Math.cos(a) * r, 0, Math.sin(a) * r), 5), ticks, 0.8);
                }
                Shut g = new Shut(sp, w, p, r);
                GATES.add(g);
                sound(w, p, Sounds.WARD.get(), 1.6f, 0.7f);
                Ongoing.start(sp, name, t -> {
                    stopShots(sp, new AABB(p, p).inflate(r), s.color);
                    for (LivingEntity e : Foes.around(sp, p, r + 0.6)) {
                        if (e.getMaxHealth() < 250) {
                            Arts.shove(e, Arts.flat(e.position().subtract(p)).scale(0.34).add(0, 0.05, 0));
                        }
                        if (t % 10 == 0) {
                            hit(sp, e, 1.5f * power);
                        }
                    }
                    return t < ticks;
                }, () -> GATES.remove(g));
            }
            case HANDS -> {
                Vec3 eye = sp.getEyePosition(), look = sp.getLookAngle();
                LivingEntity who = w.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12), e -> e != sp && e.isAlive() && friend(sp, e) && middle(e).subtract(eye).normalize().dot(look) > 0.95).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).orElse(sp);
                who.heal(4 + who.getMaxHealth() * 0.22f * Math.min(1.4f, power / com.ssbleach.combat.Power.scale(sp)));
                who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.round(60 + 60 * said), 0, false, false));
                if (who != sp) {
                    Conjured.streak(w, hand.add(0, -1, 0), middle(who).add(0, -1, 0), s.color, 0xFFFFFF);
                }
                dust(w, s.color, middle(who), 26, 0.5, 1.4f);
                sound(w, who.position(), Sounds.MEND.get(), 1, 1);
            }
            case MORNING -> {
                Vec3 p = sp.position();
                Conjured.seal(w, p, 9, 8, s.color, 0xFFFFFF, 2.4f, 60);
                float share = 0.18f * Math.min(1.4f, power / com.ssbleach.combat.Power.scale(sp));
                List<LivingEntity> all = new ArrayList<>(w.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(9), e -> e != sp && e.isAlive() && friend(sp, e)));
                all.add(sp);
                for (LivingEntity e : all) {
                    e.heal(4 + e.getMaxHealth() * share);
                    for (MobEffect bad : e.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(x -> x.getCategory() == MobEffectCategory.HARMFUL).toList()) {
                        e.removeEffect(bad);
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.round(100 + 100 * said), 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1, false, false));
                    dust(w, s.color, middle(e), 30, 0.6, 1.6f);
                }
                for (int k = 0; k < 5; k++) {
                    double a = Math.toRadians(72 * k);
                    art(sp, s, LANTERN, Conjured.RISE, Arts.floor(w, p.add(Math.cos(a) * 5, 0, Math.sin(a) * 5), 5), 60, 0.7);
                }
                sound(w, p, Sounds.MEND.get(), 1.6f, 0.8f);
            }
        }
        if (s != Spell.NEEDLE && s != Spell.HANDS && s != Spell.MORNING) {
            sound(w, hand, Sounds.SPELL_CAST.get(), 1, s.way == Spell.Way.BINDING ? 1.1f : 0.9f);
        }
        dust(w, s.color, hand, 14, 0.25, 0.5f);
        return true;
    }

    // ---- what goes on after they've been said

    private record Knot(ServerPlayer by, List<LivingEntity> who) {
    }

    private record Shut(ServerPlayer by, ServerLevel w, Vec3 at, double r) {
    }

    private static final List<Knot> KNOTS = new ArrayList<>();
    private static final List<Shut> GATES = new ArrayList<>();
    private static final float SHARED = 0.35f, KEPT_OUT = 0.55f;
    private static boolean sharing;

    /** Part of what one of them feels, the others feel. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (sharing || KNOTS.isEmpty() || e.isCanceled() || e.getAmount() <= 0) {
            return;
        }
        for (Knot k : List.copyOf(KNOTS)) {
            if (k.who.contains(e.getEntity()) && e.getSource().getEntity() == k.by) {
                sharing = true;
                try {
                    for (LivingEntity o : List.copyOf(k.who)) {
                        if (o != e.getEntity() && o.isAlive()) {
                            hit(k.by, o, e.getAmount() * SHARED);
                        }
                    }
                } finally {
                    sharing = false;
                }
                return;
            }
        }
    }

    /** Inside a shut gate, friends are hurt less. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        for (Shut g : GATES) {
            if (e.getEntity().level() == g.w && e.getEntity().position().distanceToSqr(g.at) < g.r * g.r && friend(g.by, e.getEntity())) {
                e.setAmount(e.getAmount() * KEPT_OUT);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        KNOTS.clear();
        GATES.clear();
    }
}
