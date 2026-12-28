package com.ssbleach.zanpakuto;

import static com.ssbleach.zanpakuto.Arts.aim;
import static com.ssbleach.zanpakuto.Arts.dust;
import static com.ssbleach.zanpakuto.Arts.flat;
import static com.ssbleach.zanpakuto.Arts.floor;
import static com.ssbleach.zanpakuto.Arts.give;
import static com.ssbleach.zanpakuto.Arts.mark;
import static com.ssbleach.zanpakuto.Arts.nearest;
import static com.ssbleach.zanpakuto.Arts.ripple;
import static com.ssbleach.zanpakuto.Arts.say;
import static com.ssbleach.zanpakuto.Arts.show;
import static com.ssbleach.zanpakuto.Arts.shove;
import static com.ssbleach.zanpakuto.Arts.sound;
import static com.ssbleach.zanpakuto.Arts.strike;

import com.ssbleach.captain.Captains;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What an element only does in Bankai: two things each. */
final class Deep {
    private Deep() {
    }

    static boolean go(ServerPlayer sp, Zanpakuto z, int which, double size, float power) {
        ServerLevel w = sp.serverLevel();
        RandomSource rnd = sp.getRandom();
        String name = "deep " + which;
        Vec3 way = flat(sp.getLookAngle()), mid = sp.position();
        switch (z.element().name() + "_" + which) {
            case "FLAME_0" -> { // Walking Fire: a wall of it, going away from you
                Set<UUID> met = new HashSet<>();
                Vec3 side = way.yRot(Mth.HALF_PI);
                Vec3[] last = {mid};
                Ongoing.start(sp, name, t -> {
                    if (t % 2 == 0) {
                        Vec3 p = floor(w, mid.add(way.scale(2 + 0.85 * t)).with(Direction.Axis.Y, last[0].y), 3);
                        if (Math.abs(p.y - last[0].y) > 2.6) {
                            return false;
                        }
                        last[0] = p;
                        for (int i = -1; i <= 1; i++) {
                            Vec3 q = floor(w, p.add(side.scale(i * 2.5 * size)), 3);
                            show(sp, z, q, 20, (i == 0 ? 0.95 : 0.75) * size);
                        }
                        List<LivingEntity> hit = Foes.around(sp, p, 4.2 * size).stream().filter(e -> Math.abs(e.position().subtract(p).dot(way)) < 1.8 + e.getBbWidth() / 2 && met.add(e.getUUID())).toList();
                        strike(sp, z, hit, 15 * power);
                        hit.forEach(e -> shove(e, way.scale(0.8).add(0, 0.25, 0)));
                        sound(w, p, Sounds.FIRE.get(), 1, Sounds.near(0.7f + t * 0.02f));
                    }
                    return t < 18;
                }, () -> { });
            }
            case "FLAME_1" -> { // Small Sun
                Vec3 p = aim(sp, 24), from = sp.getEyePosition().add(0, 2.4, 0);
                double r = 5 * size;
                mark(sp, z, p, 22, r);
                Conjured sun = Conjured.make(w, Conjured.Kind.ORB, from, 0, null, 30, 0.2f, null).painted(z.color(), 0xFFF3C8, 1);
                sound(w, from, Sounds.FIRE.get(), 1.4f, Sounds.near(0.5f));
                Ongoing.start(sp, name, t -> {
                    if (t <= 10) {
                        sun.setSize(0.2f + 0.08f * t);
                    } else {
                        double k = (t - 10) / 12.0;
                        sun.setPos(from.lerp(p.add(0, 0.6, 0), k * k));
                    }
                    if (t == 22) {
                        sun.discard();
                        for (int i = 0; i < 7; i++) {
                            double a = i * Math.PI / 3, d = i == 6 ? 0 : r * 0.6;
                            show(sp, z, floor(w, p.add(Math.cos(a) * d, 0, Math.sin(a) * d), 4), 34, (i == 6 ? 1.7 : 0.9) * size);
                        }
                        ripple(sp, z, p, r + 1);
                        sound(w, p, Sounds.BLAST.get(), 1.4f, Sounds.near(0.6f));
                        List<LivingEntity> who = Foes.around(sp, p, r);
                        strike(sp, z, who, 20 * power);
                        who.forEach(e -> shove(e, flat(e.position().subtract(p)).scale(0.6).add(0, 0.5, 0)));
                    }
                    return t < 22;
                }, sun::discard);
            }
            case "ICE_0" -> { // Hard Rain
                Vec3 p = aim(sp, 24);
                double r = 4.6 * size;
                mark(sp, z, p, 40, r);
                List<Vec3> down = new ArrayList<>();
                Ongoing.start(sp, name, t -> {
                    if (t % 3 == 0 && t < 30) {
                        LivingEntity on = Foes.around(sp, p, r).stream().skip(t % 2).findFirst().orElse(null); // every other one knows where it's going
                        double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
                        Vec3 q = floor(w, on != null && t % 6 == 0 ? on.position() : p.add(Math.cos(a) * d, 0, Math.sin(a) * d), 6);
                        show(sp, z, z.element().ordinal(), Conjured.FALL, q, 20, 0.95 * size);
                        down.add(q);
                    }
                    if (t >= 10 && (t - 10) % 3 == 0 && (t - 10) / 3 < down.size()) {
                        Vec3 q = down.get((t - 10) / 3);
                        strike(sp, z, Foes.around(sp, q, 2.2 * size), 6 * power);
                        w.sendParticles(Spark.flake(0xEAF8FF, 1.8f), q.x, q.y + 0.5, q.z, 14, 0.5, 0.4, 0.5, 0.12);
                        sound(w, q, Sounds.ICE.get(), 0.8f, Sounds.near(1.1f));
                    }
                    return t < 40;
                }, () -> { });
            }
            case "ICE_1" -> { // Nobody Moves
                double r = 9 * size;
                Conjured.make(w, Conjured.Kind.FROST, mid, 0, null, 44, (float) r, null);
                List<LivingEntity> held = new ArrayList<>(Foes.around(sp, mid, r));
                sound(w, mid, Sounds.ICE.get(), 1.8f, Sounds.near(0.5f));
                strike(sp, z, held, 5 * power);
                held.forEach(e -> Captains.freeze(sp, e, 40, false));
                Ongoing.start(sp, name, t -> {
                    if (t == 36) {
                        held.removeIf(e -> !e.isAlive() || e.level() != w);
                        held.forEach(e -> w.sendParticles(Spark.flake(0xEAF8FF, 2), e.getX(), e.getY(0.5), e.getZ(), 26, 0.5, 0.8, 0.5, 0.15));
                        strike(sp, z, held, 15 * power);
                        sound(w, mid, Sounds.ICE.get(), 1.8f, Sounds.near(0.8f));
                    }
                    return t < 36;
                }, () -> { });
            }
            case "STORM_0" -> { // Down the Line: it only needs one of them
                LivingEntity first = Arts.target(sp, 20);
                if (first == null) {
                    first = nearest(sp, 14, 1).stream().findFirst().orElse(null);
                }
                if (first == null) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                LivingEntity[] to = {first};
                Vec3[] from = {sp.position()};
                Set<UUID> met = new HashSet<>();
                Ongoing.start(sp, name, t -> {
                    if (t % 2 == 0) {
                        LivingEntity e = to[0];
                        met.add(e.getUUID());
                        Vec3 c = e.position().add(0, e.getBbHeight() * 0.5 - 1, 0);
                        Conjured.streak(w, from[0], c, z.color(), 0xFFFFFF);
                        from[0] = c;
                        dust(sp, z, c.add(0, 1, 0), 14, 0.4, 2);
                        sound(w, c, Sounds.STORM.get(), 0.7f, Sounds.near(1.4f + 0.04f * t));
                        strike(sp, z, List.of(e), 13 * power);
                        to[0] = Foes.around(sp, c, 8 * size).stream().filter(o -> o.isAlive() && !met.contains(o.getUUID())).min(Comparator.comparingDouble(o -> o.distanceToSqr(c))).orElse(null);
                    }
                    return to[0] != null && met.size() < 10;
                }, () -> { });
            }
            case "STORM_1" -> { // Be the Bolt
                Vec3 p = aim(sp, 24);
                if (p.distanceTo(mid) < 2 || !sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(mid)))) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                sp.stopRiding();
                sp.connection.teleport(p.x, p.y, p.z, sp.getYRot(), sp.getXRot());
                sp.resetFallDistance();
                Conjured.streak(w, mid, p, z.color(), 0xFFFFFF);
                for (Vec3 q : new Vec3[] {mid, p}) {
                    double r = (q == p ? 4.5 : 3.5) * size;
                    show(sp, z, Element.STORM.ordinal(), Conjured.STRIKE, q, 12, 1.9 * size);
                    ripple(sp, z, q, r);
                    sound(w, q, Sounds.STORM.get(), 1.3f, Sounds.near(0.9f));
                    strike(sp, z, Foes.around(sp, q, r), 16 * power);
                }
            }
            case "WIND_0" -> { // Five Ways at Once
                for (int m = -2; m <= 2; m++) {
                    SlashWaves.launch(new SlashWave(sp, Manifest.level(sp).yRot((float) Math.toRadians(13 * m)), new SlashWave.Shape(1.6, 20 * size, 1.7 * size, 1), 9 * power, z.color(), 0xFFFFFF, e -> Release.touch(sp, e, z)));
                }
                sound(w, mid, Sounds.GALE.get(), 1.2f, Sounds.near(1.2f));
                sound(w, mid, Sounds.SLASH_HEAVY.get(), 1.1f, Sounds.near(0.9f));
            }
            case "WIND_1" -> { // Nothing Under You
                List<LivingEntity> up = new ArrayList<>(Foes.around(sp, mid, 8 * size));
                if (up.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, mid, 30, 2.6 * size);
                sound(w, mid, Sounds.GALE.get(), 1.5f, Sounds.near(0.8f));
                Ongoing.start(sp, name, t -> {
                    up.removeIf(e -> !e.isAlive() || e.level() != w);
                    if (t < 20) {
                        for (LivingEntity e : up) {
                            double k = give(e);
                            if (k > 0) {
                                e.setDeltaMovement(e.getDeltaMovement().x * 0.7, e.getY() < mid.y + 7 ? 0.46 * k : 0.03, e.getDeltaMovement().z * 0.7);
                                e.hurtMarked = true;
                                e.resetFallDistance();
                            }
                        }
                    }
                    if (t == 20) {
                        up.forEach(e -> {
                            e.setDeltaMovement(0, -2.2 * give(e), 0);
                            e.hurtMarked = true;
                        });
                    }
                    if (t == 25) {
                        up.forEach(e -> ripple(sp, z, floor(w, e.position(), 10), 2.4));
                        strike(sp, z, up, 18 * power);
                        sound(w, mid, Sounds.BLAST.get(), 1.2f, Sounds.near(0.9f));
                    }
                    return t < 25;
                }, () -> { });
            }
            case "SHADOW_0" -> { // Many Hands
                List<LivingEntity> who = new ArrayList<>(nearest(sp, 13 * size, 7));
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                who.forEach(e -> {
                    Captains.bind(sp, e, 45);
                    show(sp, z, floor(w, e.position(), 6), 46, Mth.clamp(e.getBbWidth() * 0.85, 0.65, 2.2));
                });
                sound(w, mid, Sounds.HEARTBEAT.get(), 1.6f, Sounds.near(0.7f));
                Ongoing.start(sp, name, t -> {
                    if (t % 10 == 5) {
                        who.removeIf(e -> !e.isAlive() || e.level() != w);
                        strike(sp, z, who, 5 * power);
                        who.forEach(e -> dust(sp, z, e.getBoundingBox().getCenter(), 10, 0.4, 2));
                        sound(w, mid, Sounds.CUT.get(), 0.8f, Sounds.near(0.6f));
                    }
                    return t < 40;
                }, () -> { });
            }
            case "SHADOW_1" -> { // The Floor Gives Way
                Vec3 p = aim(sp, 20);
                double r = 6 * size;
                Conjured pit = Conjured.seal(w, p, r * 0.8, z.element().ordinal(), z.color(), 0xFFFFFF, 0.6f, 62);
                sound(w, p, Sounds.DUSK.get(), 1.4f, Sounds.near(0.5f));
                Ongoing.start(sp, name, t -> {
                    List<LivingEntity> in = Foes.around(sp, p, r);
                    for (LivingEntity e : in) {
                        shove(e, p.subtract(e.position()).multiply(1, 0, 1).scale(0.055));
                    }
                    w.sendParticles(Spark.glow(0x0A0812, 3), p.x, p.y + 0.3, p.z, 6, r * 0.35, 0.15, r * 0.35, 0.01);
                    if (t % 10 == 5) {
                        strike(sp, z, in, 3 * power);
                    }
                    if (t == 52) {
                        for (int i = 0; i < 5; i++) {
                            double a = i * Math.PI * 2 / 5;
                            show(sp, z, floor(w, p.add(Math.cos(a) * 1.8, 0, Math.sin(a) * 1.8), 4), 22, 1.2 * size);
                        }
                        sound(w, p, Sounds.BLAST.get(), 1.1f, Sounds.near(0.5f));
                        strike(sp, z, in, 12 * power);
                    }
                    return t < 52;
                }, pit::finish);
            }
            case "MOON_0" -> { // Three Crescents: out together, home together
                sound(w, mid, Sounds.MOONLIGHT.get(), 1.3f, Sounds.near(1.3f));
                for (int m = -1; m <= 1; m++) {
                    Vec3 d = Manifest.level(sp).yRot((float) Math.toRadians(24 * m)), from = sp.getEyePosition().add(0, -0.4, 0);
                    Conjured c = show(sp, z, Element.MOON.ordinal(), Conjured.FLAT, from, 46, 1.05 * size);
                    Set<UUID> out = new HashSet<>(), back = new HashSet<>();
                    Vec3[] at = {from};
                    boolean[] turned = {false};
                    Ongoing.start(sp, name, t -> {
                        if (!turned[0]) {
                            Vec3 to = at[0].add(d.scale(1.2));
                            turned[0] = t >= 14 || !Seconds.open(sp, at[0], to);
                            at[0] = turned[0] ? at[0] : to;
                        } else {
                            Vec3 home = sp.getEyePosition().add(0, -0.4, 0).subtract(at[0]);
                            if (home.length() < 1.5) {
                                return false;
                            }
                            at[0] = at[0].add(home.normalize().scale(1.4));
                        }
                        c.setPos(at[0]);
                        strike(sp, z, Foes.around(sp, at[0].add(0, -0.8, 0), 2 * size).stream().filter(e -> (turned[0] ? back : out).add(e.getUUID())).toList(), 7 * power);
                        return t < 42;
                    }, c::finish);
                }
            }
            case "MOON_1" -> { // Room in the Light
                double r = 7 * size;
                Conjured c = Conjured.seal(w, mid, r, z.element().ordinal(), z.color(), 0xFFFFFF, 5, 124);
                sound(w, mid, Sounds.MOONLIGHT.get(), 1.6f, Sounds.near(0.8f));
                Ongoing.stop(sp, "moonlit");
                Ongoing.start(sp, "moonlit", t -> {
                    if (t % 10 == 0) {
                        for (Player p : w.getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(r * 2 + 8), p -> p.position().distanceTo(mid) < r && (p == sp || !Foes.is(sp, p)))) {
                            p.heal(1.6f);
                            w.sendParticles(Spark.glow(z.color(), 1.6f), p.getX(), p.getY() + 1, p.getZ(), 4, 0.4, 0.7, 0.4, 0.02);
                        }
                        strike(sp, z, Foes.around(sp, mid, r), 2.5f * power);
                    }
                    return t < 120;
                }, c::finish);
            }
            case "BLOOD_0" -> { // What You Owe Me
                List<LivingEntity> who = Foes.around(sp, mid, 13 * size);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                who.stream().limit(12).forEach(e -> Conjured.streak(w, e.position().add(0, e.getBbHeight() * 0.5 - 1, 0), mid, z.color(), 0xFFB0B0));
                sound(w, mid, Sounds.BLOOD.get(), 1.7f, Sounds.near(0.6f));
                sp.heal(Math.min(12, strike(sp, z, who, 11 * power) * 0.25f));
            }
            case "BLOOD_1" -> { // Long Red Line: it isn't free either
                Arts.pay(sp, 0.08f);
                Vec3 d = Manifest.level(sp), from = sp.getEyePosition().add(0, -0.4, 0), to = from;
                while (to.distanceTo(from) < 26 * size && Seconds.open(sp, to, to.add(d))) {
                    to = to.add(d);
                }
                Vec3 end = to;
                Ace.beam(w, from, end, 14, 0.42f, z.color());
                for (double k = 2; k < end.distanceTo(from); k += 1.2) {
                    dust(sp, z, from.add(d.scale(k)), 3, 0.25, 2);
                }
                sound(w, mid, Sounds.BLOOD.get(), 1.4f, Sounds.near(1.1f));
                sound(w, mid, Sounds.WAVE.get(), 1.1f, Sounds.near(0.7f));
                strike(sp, z, Moves.crossed(sp, from.add(d.scale(1.5)).add(0, -0.8, 0), end.add(0, -0.8, 0), 1.5 * size), 24 * power);
            }
            case "STONE_0" -> { // The Ground Has Hands
                List<LivingEntity> who = nearest(sp, 14 * size, 6);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                Ongoing.start(sp, name, t -> {
                    LivingEntity e = who.get(t / 4);
                    if (t % 4 == 0 && e.isAlive()) {
                        Vec3 p = floor(w, e.position(), 6);
                        show(sp, z, p, 28, Mth.clamp(e.getBbWidth() * 1.1, 0.9, 2.4) * size);
                        sound(w, p, Sounds.STONE.get(), 1.3f, Sounds.near(0.6f + 0.02f * t));
                        strike(sp, z, List.of(e), 14 * power);
                        shove(e, new Vec3(0, 0.85, 0));
                    }
                    return t < who.size() * 4 - 1;
                }, () -> { });
            }
            default -> { // Three Hills
                Vec3 p = aim(sp, 22);
                for (int i = 0; i < 3; i++) {
                    double a = i * Math.PI * 2 / 3 + rnd.nextDouble();
                    Vec3 q = i == 0 ? p : floor(w, p.add(Math.cos(a) * 2.4, 0, Math.sin(a) * 2.4), 6);
                    int late = i * 7;
                    Ongoing.start(sp, name, t -> {
                        if (t == late) {
                            mark(sp, z, q, 14, 3.4 * size);
                            show(sp, z, z.element().ordinal(), Conjured.FALL, q, 24, 1.9 * size);
                        }
                        if (t == late + 14) {
                            List<LivingEntity> who = Foes.around(sp, q, 3.6 * size);
                            strike(sp, z, who, 11 * power);
                            who.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2), sp));
                            ripple(sp, z, q, 4);
                            sound(w, q, Sounds.BLAST.get(), 1.1f, Sounds.near(0.6f));
                        }
                        return t < late + 14;
                    }, () -> { });
                }
            }
        }
        return true;
    }
}
