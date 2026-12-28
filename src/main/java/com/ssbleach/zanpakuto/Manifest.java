package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What a blade's Bankai brings with it, on top of the strength every Bankai gives. Like a blade's looks it follows from the name, so older blades have one too.
 * With eight elements that makes thirty-two; their names are in the language file, bankai.ssbleach.ground_flame and so on.
 */
public enum Manifest {
    /** The land around them belongs to the blade. */
    GROUND,
    /** Copies of the blade, that fly at whoever is near. */
    HOST,
    /** One blade, as tall as a house. */
    GIANT,
    /** All of it goes into the wielder. */
    CROWN;

    /** What each of them has out at the moment, for when they give it an order. */
    private static final class Out {
        Vec3 mid, go;
        int have, held;
    }

    private static final java.util.Map<java.util.UUID, Out> OUT = new java.util.HashMap<>();
    static final String WORK = "manifest";
    static final int COPIES = 7;
    private static final double REACH = 10, HOST_SEES = 16, GIANT_SEES = 14, GIANT_HITS = 3.6;
    /** Damage before power: a second on the ground, for each copy, each fall of the giant, each cut that flies off. */
    static final float GROUND_HIT = 1.6f, COPY_HIT = 3.4f, GIANT_HIT = 17, CUT_HIT = 5;

    public static Manifest of(Zanpakuto z) {
        long h = (z.name().hashCode() ^ 0x5bd1e995L) * 0xD6E8FEB86659FD93L;
        return values()[(int) Math.floorMod(h ^ h >>> 32, 4L)];
    }

    public static String key(Zanpakuto z) {
        return "bankai.ssbleach." + of(z).name().toLowerCase(Locale.ROOT) + "_" + z.element().name().toLowerCase(Locale.ROOT);
    }

    /** From the moment the blade opens until its Bankai is over. */
    static void open(ServerPlayer sp, Zanpakuto z) {
        Ongoing.stop(sp, WORK);
        switch (of(z)) {
            case GROUND -> ground(sp, z);
            case HOST -> host(sp, z);
            case GIANT -> giant(sp, z);
            default -> crown(sp, z);
        }
    }

    private static boolean lasts(ServerPlayer sp, int t) {
        return t < 3 || Release.inBankai(sp);
    }

    /** They stand back while their owner is being filmed. */
    private static boolean busy(ServerPlayer sp) {
        return Scenes.in(sp);
    }

    private static int life(ServerPlayer sp) {
        return (int) Math.min(1200, Release.left(sp) + 10);
    }

    private static void sound(ServerPlayer sp, Vec3 at, net.minecraft.sounds.SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    private static void boon(LivingEntity e, MobEffect what, int level) {
        e.addEffect(new MobEffectInstance(what, 45, level, false, false));
    }

    /** A true Bankai has more of everything. */
    private static double reach(ServerPlayer sp) {
        return Ace.real(sp) ? REACH * 1.6 : REACH;
    }

    // ---- what it can be told to do

    /** @param which the first or the second order this kind of Bankai takes */
    static boolean order(ServerPlayer sp, Zanpakuto z, int which, double size, float power) {
        ServerLevel w = sp.serverLevel();
        Out o = OUT.get(sp.getUUID());
        if (o == null || !Ongoing.running(sp, WORK)) { // it was lost on the way through a door
            open(sp, z);
            o = OUT.get(sp.getUUID());
        }
        Out out = o;
        String name = "order " + which;
        int how = z.element() == Element.STORM ? Conjured.STRIKE : z.element() == Element.WIND ? Conjured.SPIN : Conjured.RISE;
        switch (of(z).name() + "_" + which) {
            case "GROUND_0" -> { // all of it, from the middle outwards
                Vec3 mid = out.mid;
                double r = reach(sp);
                java.util.Set<java.util.UUID> met = new java.util.HashSet<>();
                Ongoing.start(sp, name, t -> {
                    if (t % 5 == 0) {
                        double far = r * (t / 5 + 1) / 4;
                        int n = 4 + t / 5 * 3;
                        for (int i = 0; i < n; i++) {
                            double a = i * Math.PI * 2 / n + t;
                            Arts.show(sp, z, z.element().ordinal(), how, Arts.floor(w, mid.add(Math.cos(a) * far * 0.85, 0, Math.sin(a) * far * 0.85), 6), how == Conjured.STRIKE ? 11 : 22, 0.9 + 0.12 * t / 5);
                        }
                        List<LivingEntity> who = Foes.around(sp, mid, far + 0.8).stream().filter(e -> met.add(e.getUUID())).toList();
                        Release.hit(sp, z, who, 15 * power);
                        who.forEach(e -> Arts.shove(e, new Vec3(0, 0.6, 0)));
                        sound(sp, mid, Sounds.BLAST.get(), 1, Sounds.near(0.6f + 0.01f * t));
                    }
                    return t < 15;
                }, () -> { });
            }
            case "GROUND_1" -> { // somewhere else is yours now
                Vec3 p = Arts.aim(sp, 26);
                out.go = p;
                sound(sp, p, Sounds.WARD.get(), 1.2f, Sounds.near(0.7f));
                Ongoing.start(sp, name, t -> {
                    List<LivingEntity> who = Foes.around(sp, p, reach(sp));
                    who.forEach(e -> Arts.shove(e, p.subtract(e.position()).multiply(1, 0, 1).scale(0.075).add(0, 0.03, 0)));
                    if (t == 16) {
                        Release.hit(sp, z, who, 11 * power);
                        Arts.ripple(sp, z, p, 6);
                    }
                    return t < 16;
                }, () -> { });
            }
            case "HOST_0" -> { // all of you: that one
                LivingEntity at = Arts.target(sp, 28);
                if (at == null) {
                    at = Arts.nearest(sp, HOST_SEES, 1).stream().findFirst().orElse(null);
                }
                if (at == null || out.have < 1) {
                    Arts.say(sp, at == null ? "art.ssbleach.nobody" : "move.ssbleach.host.away");
                    return false;
                }
                LivingEntity to = at;
                int n = out.have;
                out.have = 0;
                Ongoing.start(sp, name, t -> {
                    double a = Math.toRadians(sp.getYRot() + 90 + 180.0 * t / Math.max(1, n - 1));
                    fly(sp, z, sp.position().add(-Math.sin(a) * 1.9, 1.7 + Math.sin(Math.PI * t / Math.max(1, n - 1)), Math.cos(a) * 1.9), to, COPY_HIT * 1.15f * power, 1.1f);
                    return t < n - 1;
                }, () -> { });
            }
            case "HOST_1" -> { // round me, and fast
                out.held = 70;
                double r = 4.6 * size;
                int n = Ace.real(sp) ? COPIES * 2 : COPIES;
                Conjured[] all = new Conjured[n];
                for (int i = 0; i < n; i++) {
                    all[i] = Conjured.make(w, Conjured.Kind.THROWN, sp.position().add(0, 1, 0), 0, sp, 70, 1.15f, null).painted(z.color(), 0xFFFFFF, 1);
                }
                Ongoing.start(sp, name, t -> {
                    double far = r * 0.8 * Math.min(1, 0.3 + t / 10.0);
                    for (int i = 0; i < n; i++) {
                        double a = t * 0.42 + i * Math.PI * 2 / n;
                        all[i].setPos(sp.getX() + Math.cos(a) * far, sp.getY() + 1 + 0.25 * Math.sin(t * 0.2 + i), sp.getZ() + Math.sin(a) * far);
                        all[i].point(new Vec3(-Math.sin(a) + 0.45 * Math.cos(a), 0, Math.cos(a) + 0.45 * Math.sin(a)).normalize(), 1);
                    }
                    if (t % 8 == 4) {
                        List<LivingEntity> who = Foes.around(sp, sp.position(), r);
                        Release.hit(sp, z, who, 4.2f * power);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(sp.position())).scale(0.35)));
                        sound(sp, sp.position(), Sounds.SLASH.get(), 0.8f, Sounds.near(1.5f));
                    }
                    for (var p : w.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, sp.getBoundingBox().inflate(r), p -> p.getOwner() != sp)) {
                        p.setDeltaMovement(Arts.flat(p.position().subtract(sp.position())).scale(0.8)); // nothing gets through
                        p.hurtMarked = true;
                    }
                    return t < 66;
                }, () -> {
                    for (Conjured c : all) {
                        c.discard();
                    }
                });
            }
            case "GIANT_0" -> { // there
                out.held = 24;
                fall(sp, z, Arts.aim(sp, 28));
            }
            case "GIANT_1" -> { // and everything in front of me
                out.held = 24;
                for (int m = -1; m <= 1; m++) {
                    SlashWaves.launch(new SlashWave(sp, level(sp).yRot((float) Math.toRadians(20 * m)), new SlashWave.Shape(1.3, 19 * size, 4 * size, 1.7), 13 * power, z.color(), 0xFFFFFF, e -> Release.touch(sp, e, z)));
                }
                List<LivingEntity> who = Arts.front(sp, 9 * size, 80);
                Release.hit(sp, z, who, 9 * power);
                who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(sp.position())).scale(1.1).add(0, 0.35, 0)));
                sound(sp, sp.position(), Sounds.SLASH_HEAVY.get(), 1.5f, Sounds.near(0.5f));
            }
            case "CROWN_0" -> { // one cut, and the rest of the world in the way of it
                SlashWaves.launch(new SlashWave(sp, level(sp), new SlashWave.Shape(1.9, 30 * size, 4.4 * size, 2.4), 21 * power, z.color(), 0xFFFFFF, e -> Release.touch(sp, e, z)));
                sound(sp, sp.position(), Sounds.SLASH_HEAVY.get(), 1.5f, Sounds.near(0.6f));
                sound(sp, sp.position(), Sounds.WAVE.get(), 1.2f, Sounds.near(0.6f));
            }
            default -> { // through them
                Vec3 from = sp.position();
                if (!com.ssbleach.combat.FlashStep.dash(sp, 16)) {
                    Arts.say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 to = sp.position();
                Release.hit(sp, z, Moves.crossed(sp, from, to, 2.4), 15 * power);
                for (double k = 0; k <= from.distanceTo(to); k += 2.6) {
                    Arts.show(sp, z, z.element().ordinal(), how, Arts.floor(w, from.lerp(to, k / Math.max(1, from.distanceTo(to))), 4), how == Conjured.STRIKE ? 11 : 18, 0.6);
                }
                double r = 5 * size;
                Arts.ripple(sp, z, to, r);
                List<LivingEntity> near = Foes.around(sp, to, r);
                Release.hit(sp, z, near, 9 * power);
                near.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(to)).scale(0.9).add(0, 0.35, 0)));
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 2, false, false));
                sound(sp, to, Sounds.BLAST.get(), 1.1f, Sounds.near(0.8f));
            }
        }
        return true;
    }

    // ---- the ground

    private static void ground(ServerPlayer sp, Zanpakuto z) {
        ServerLevel w = sp.serverLevel();
        Vec3[] mid = {Arts.floor(w, sp.position(), 6)};
        Out o = new Out();
        o.mid = mid[0];
        OUT.put(sp.getUUID(), o);
        List<Conjured>[] laid = new List[] {lay(sp, z, mid[0])};
        Ongoing.start(sp, WORK, t -> {
            if (o.go != null || o.held < t && (sp.position().multiply(1, 0, 1).distanceTo(mid[0].multiply(1, 0, 1)) > reach(sp) + 4 || Math.abs(sp.getY() - mid[0].y) > 9)) { // it goes where they go, but not at once
                laid[0].forEach(Conjured::finish);
                mid[0] = o.go != null ? o.go : Arts.floor(w, sp.position(), 6);
                o.held = o.go != null ? t + 160 : 0; // sent somewhere, it stays there a while
                o.go = null;
                o.mid = mid[0];
                laid[0] = lay(sp, z, mid[0]);
            }
            if (t % 20 == 10 && !busy(sp)) {
                List<LivingEntity> on = Foes.around(sp, mid[0], reach(sp));
                float had = 0, has = 0;
                for (LivingEntity e : on) {
                    had += e.getHealth();
                }
                Release.hit(sp, z, on, GROUND_HIT * Release.power(sp));
                for (LivingEntity e : on) {
                    has += Math.max(0, e.getHealth());
                }
                soil(sp, z, mid[0], on, had - has);
            }
            return lasts(sp, t);
        }, () -> laid[0].forEach(Conjured::finish));
    }

    private static List<Conjured> lay(ServerPlayer sp, Zanpakuto z, Vec3 mid) {
        ServerLevel w = sp.serverLevel();
        int life = life(sp);
        double r = reach(sp);
        List<Conjured> all = new java.util.ArrayList<>();
        all.add(Conjured.seal(w, mid, r, z.element().ordinal(), z.color(), 0xFFFFFF, 3, life));
        int n = z.element() == Element.STORM ? 0 : Ace.real(sp) ? 14 : 9; // lightning doesn't stay
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.35;
            Vec3 p = Arts.floor(w, mid.add(Math.cos(a) * r * 0.92, 0, Math.sin(a) * r * 0.92), 6);
            all.add(Conjured.make(w, Conjured.Kind.ART, p, i * 40, null, life, 1.15f + 0.2f * (i % 3), null).art(z.element().ordinal(), z.element() == Element.WIND ? Conjured.SPIN : Conjured.RISE, Arts.pale(z), 0xFFFFFF));
        }
        sound(sp, mid, SoundEvents.BEACON_POWER_SELECT, 1.4f, 0.6f);
        return all;
    }

    /** What each kind of ground does besides hurting. */
    private static void soil(ServerPlayer sp, Zanpakuto z, Vec3 mid, List<LivingEntity> on, float took) {
        boolean home = sp.position().distanceTo(mid) < reach(sp) + 1;
        switch (z.element()) {
            case FLAME -> on.forEach(e -> e.setSecondsOnFire(6));
            case ICE -> on.forEach(e -> Captains.freeze(sp, e, 16, false));
            case STORM -> on.stream().skip(on.isEmpty() ? 0 : sp.getRandom().nextInt(on.size())).limit(2).forEach(e -> {
                Conjured.make(sp.serverLevel(), Conjured.Kind.ART, Arts.floor(sp.serverLevel(), e.position(), 6), 0, null, 11, 1.2f, null).art(Element.STORM.ordinal(), Conjured.STRIKE, Arts.pale(z), 0xFFFFFF);
                Release.hit(sp, z, List.of(e), 3 * Release.power(sp));
                sound(sp, e.position(), Sounds.STORM.get(), 0.7f, Sounds.near(1.3f));
            });
            case WIND -> on.forEach(e -> Arts.shove(e, Arts.flat(mid.subtract(e.position())).scale(0.8).add(0, 0.2, 0)));
            case SHADOW -> {
                if (home) {
                    boon(sp, MobEffects.MOVEMENT_SPEED, 1);
                    boon(sp, MobEffects.NIGHT_VISION, 0);
                }
            }
            case MOON -> sp.serverLevel().getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(reach(sp) * 2), p -> p.position().distanceTo(mid) < reach(sp) + 1 && !Foes.is(sp, p)).forEach(p -> p.heal(1.5f));
            case BLOOD -> sp.heal(Math.min(4, took * 0.15f));
            case STONE -> {
                on.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2), sp));
                if (home) {
                    boon(sp, MobEffects.DAMAGE_RESISTANCE, 1);
                }
            }
        }
    }

    // ---- the host

    private static void host(ServerPlayer sp, Zanpakuto z) {
        boolean real = Ace.real(sp);
        int copies = real ? COPIES * 2 : COPIES;
        Conjured ring = Conjured.make(sp.serverLevel(), Conjured.Kind.HOST, sp.position(), 0, sp, life(sp), 1, null).painted(z.color(), 0xFFFFFF, copies);
        Out o = new Out();
        o.have = copies;
        OUT.put(sp.getUUID(), o);
        Ongoing.start(sp, WORK, t -> {
            o.held = Math.max(0, o.held - 1);
            if (!busy(sp) && o.held == 0 && t % (real ? 5 : 20) == 0 && o.have > 0) { // left alone, they only see to whoever comes close
                LivingEntity at = real ? Arts.target(sp, HOST_SEES) : null;
                if (at == null) {
                    at = Arts.nearest(sp, real ? HOST_SEES : 6, 1).stream().findFirst().orElse(null);
                }
                if (at != null) {
                    double a = (sp.tickCount * 4 + o.have * 51) * Math.PI / 180;
                    fly(sp, z, sp.position().add(Math.cos(a) * 1.7, 1.9, Math.sin(a) * 1.7), at, COPY_HIT * Release.power(sp), 1);
                    o.have--;
                }
            }
            if (o.held == 0 && t % (real ? 5 : 10) == 3) { // and they come back
                o.have = Math.min(copies, o.have + 1);
            }
            ring.setTall(o.held > 0 ? 0 : o.have);
            return lasts(sp, t);
        }, ring::finish);
    }

    /** A copy of the blade goes after somebody, and turns with them. */
    static void fly(ServerPlayer sp, Zanpakuto z, Vec3 from, LivingEntity to, float damage, float size) {
        Vec3[] way = {to.getBoundingBox().getCenter().subtract(from).normalize().add(0, 0.35, 0).normalize()};
        Vec3[] at = {from};
        Conjured c = Conjured.make(sp.serverLevel(), Conjured.Kind.THROWN, from, 0, sp, 46, size, null).painted(z.color(), 0xFFFFFF, 1);
        c.point(way[0], 1);
        sound(sp, from, Sounds.WAVE.get(), 0.6f, Sounds.near(1.6f));
        Ongoing.start(sp, "copy", t -> {
            if (!to.isAlive() || to.level() != sp.level()) {
                return false;
            }
            Vec3 d = to.getBoundingBox().getCenter().subtract(at[0]);
            double step = 0.7 + 0.06 * t;
            if (d.length() <= step + to.getBbWidth() * 0.4) {
                Release.hit(sp, z, List.of(to), damage);
                Vec3 p = to.getBoundingBox().getCenter();
                sp.serverLevel().sendParticles(Spark.glow(z.color(), 1.8f), p.x, p.y, p.z, 8, 0.25, 0.3, 0.25, 0.08);
                sound(sp, p, Sounds.CUT.get(), 0.6f, Sounds.near(1.5f));
                return false;
            }
            way[0] = way[0].lerp(d.normalize(), Math.min(1, 0.16 + 0.03 * t)).normalize();
            at[0] = at[0].add(way[0].scale(step));
            c.setPos(at[0]);
            c.point(way[0], 1);
            return t < 44;
        }, c::discard);
    }

    // ---- the giant

    private static void giant(ServerPlayer sp, Zanpakuto z) {
        ServerLevel w = sp.serverLevel();
        Conjured idle = Conjured.make(w, Conjured.Kind.GIANT, sp.position(), 0, sp, life(sp), Ace.real(sp) ? 7.4f : 5.2f, null).painted(z.color(), 0xFFFFFF, 1);
        int[] next = {10};
        Out o = new Out();
        OUT.put(sp.getUUID(), o);
        Ongoing.start(sp, WORK, t -> {
            if (o.held > 0) {
                o.held--;
                idle.setTall(0);
                next[0] = Math.max(next[0], t + 14);
            } else if (t >= next[0] - 10) {
                idle.setTall(1); // back over their shoulder
            }
            if (Ace.real(sp) && t >= next[0] && !busy(sp)) { // only a true one does anything without being told
                LivingEntity at = Arts.target(sp, GIANT_SEES);
                if (at == null) {
                    at = Arts.nearest(sp, GIANT_SEES, 1).stream().findFirst().orElse(null);
                }
                if (at == null) {
                    next[0] = t + 5;
                } else {
                    next[0] = t + 34;
                    idle.setTall(0);
                    fall(sp, z, Arts.floor(w, at.position(), 8));
                }
            }
            return lasts(sp, t);
        }, idle::finish);
    }

    private static void fall(ServerPlayer sp, Zanpakuto z, Vec3 p) {
        ServerLevel w = sp.serverLevel();
        boolean real = Ace.real(sp);
        double r = real ? GIANT_HITS * 1.5 : GIANT_HITS;
        Vec3 from = Arts.flat(p.subtract(sp.position()));
        Conjured.make(w, Conjured.Kind.CLEAVE, p, (float) Math.toDegrees(Math.atan2(-from.x, from.z)), sp, 24, real ? 9 : 6.4f, null).painted(z.color(), 0xFFFFFF, 1);
        Conjured.make(w, Conjured.Kind.MARK, p.add(0, 0.05, 0), 0, null, 9, (float) r, null).painted(z.color(), 0xFFFFFF, 0);
        Ongoing.start(sp, "giant falls", t -> {
            if (t == 9) {
                List<LivingEntity> under = Foes.around(sp, p, r);
                Release.hit(sp, z, under, GIANT_HIT * Release.power(sp));
                under.forEach(e -> Arts.shove(e, new Vec3(0, z.element() == Element.WIND ? 0.9 : 0.35, 0)));
                int how = z.element() == Element.STORM ? Conjured.STRIKE : z.element() == Element.WIND ? Conjured.SPIN : Conjured.RISE;
                Conjured.make(w, Conjured.Kind.ART, p, w.random.nextFloat() * 360, null, how == Conjured.STRIKE ? 11 : 26, real ? 2 : 1.35f, null).art(z.element().ordinal(), how, Arts.pale(z), 0xFFFFFF);
                sound(sp, p, Sounds.BLAST.get(), 0.9f, Sounds.near(0.7f));
            }
            return t < 9;
        }, () -> { });
    }

    // ---- the crown

    private static void crown(ServerPlayer sp, Zanpakuto z) {
        Conjured crest = Conjured.make(sp.serverLevel(), Conjured.Kind.CREST, sp.position(), 0, sp, life(sp), 1.05f, null).painted(z.color(), 0xFFFFFF, z.element().ordinal());
        int[] cut = {-20};
        boolean[] was = {false};
        Ongoing.start(sp, WORK, t -> {
            if (t % 20 == 0) {
                worn(sp, z);
            }
            boolean now = sp.swinging && sp.swingingArm == net.minecraft.world.InteractionHand.MAIN_HAND && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp);
            if (now && (!was[0] || sp.swingTime <= 0) && t - cut[0] >= (Ace.real(sp) ? 6 : 9) && !busy(sp)) { // every swing goes further than the arm does
                cut[0] = t;
                for (int m = Ace.real(sp) ? -1 : 0; m <= (Ace.real(sp) ? 1 : 0); m++) {
                    SlashWaves.launch(new SlashWave(sp, level(sp).yRot((float) Math.toRadians(16 * m)), new SlashWave.Shape(1.7, 14, 1.9, 0.9), CUT_HIT * Release.power(sp), z.color(), 0xFFFFFF, e -> Release.touch(sp, e, z)));
                }
            }
            was[0] = now;
            return lasts(sp, t);
        }, crest::finish);
    }

    /** Looking at someone's feet shouldn't bury the cut in the ground. */
    static Vec3 level(ServerPlayer sp) {
        Vec3 look = sp.getLookAngle();
        return sp.onGround() && look.y < 0 && look.y > -0.6 ? new Vec3(look.x, Math.max(look.y, -0.06), look.z) : look;
    }

    private static void worn(ServerPlayer sp, Zanpakuto z) {
        switch (z.element()) {
            case FLAME -> {
                boon(sp, MobEffects.DAMAGE_BOOST, 1);
                boon(sp, MobEffects.FIRE_RESISTANCE, 0);
            }
            case ICE -> {
                boon(sp, MobEffects.DAMAGE_RESISTANCE, 0);
                Foes.around(sp, sp.position(), 3).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 3), sp));
            }
            case STORM -> {
                boon(sp, MobEffects.DIG_SPEED, 2);
                boon(sp, MobEffects.MOVEMENT_SPEED, 1);
            }
            case WIND -> {
                boon(sp, MobEffects.MOVEMENT_SPEED, 2);
                boon(sp, MobEffects.JUMP, 2);
                sp.resetFallDistance();
            }
            case SHADOW -> {
                boon(sp, MobEffects.MOVEMENT_SPEED, 1);
                boon(sp, MobEffects.NIGHT_VISION, 0);
                Foes.around(sp, sp.position(), 6).stream().sorted(Comparator.comparingDouble(sp::distanceToSqr)).limit(4).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 1), sp));
            }
            case MOON -> sp.heal(1.5f);
            case BLOOD -> {
                boon(sp, MobEffects.DAMAGE_BOOST, 0);
                if (sp.getHealth() < sp.getMaxHealth() * 0.5f) {
                    sp.heal(2);
                }
            }
            case STONE -> {
                boon(sp, MobEffects.DAMAGE_RESISTANCE, 1);
            }
        }
    }
}
