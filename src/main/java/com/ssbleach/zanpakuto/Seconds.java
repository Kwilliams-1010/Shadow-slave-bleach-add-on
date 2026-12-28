package com.ssbleach.zanpakuto;

import static com.ssbleach.zanpakuto.Arts.aim;
import static com.ssbleach.zanpakuto.Arts.dust;
import static com.ssbleach.zanpakuto.Arts.flat;
import static com.ssbleach.zanpakuto.Arts.floor;
import static com.ssbleach.zanpakuto.Arts.front;
import static com.ssbleach.zanpakuto.Arts.ripple;
import static com.ssbleach.zanpakuto.Arts.say;
import static com.ssbleach.zanpakuto.Arts.show;
import static com.ssbleach.zanpakuto.Arts.shove;
import static com.ssbleach.zanpakuto.Arts.sound;
import static com.ssbleach.zanpakuto.Arts.strike;
import static com.ssbleach.zanpakuto.Arts.target;

import com.ssbleach.captain.Captains;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The other thing each element can do in Shikai. */
final class Seconds {
    private Seconds() {
    }

    static boolean open(ServerPlayer sp, Vec3 from, Vec3 to) {
        return sp.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getType() == HitResult.Type.MISS;
    }

    static boolean go(ServerPlayer sp, Zanpakuto z, float power) {
        ServerLevel w = sp.serverLevel();
        String name = "second";
        switch (z.element()) {
            case FLAME -> { // Bellows: a breath of it, for as long as you can keep it up
                Ongoing.start(sp, name, t -> {
                    Vec3 look = sp.getLookAngle(), from = sp.getEyePosition().add(look.scale(0.8)).add(0, -0.25, 0);
                    for (int i = 0; i < 7; i++) {
                        Vec3 d = look.add(sp.getRandom().nextGaussian() * 0.17, sp.getRandom().nextGaussian() * 0.12, sp.getRandom().nextGaussian() * 0.17).normalize();
                        w.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, d.x, d.y, d.z, 0.42);
                        Vec3 p = from.add(d.scale(1 + sp.getRandom().nextDouble() * 5));
                        w.sendParticles(Spark.glow(i % 3 == 0 ? 0xFFE0A0 : z.color(), 2.6f), p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.02);
                    }
                    if (t % 3 == 0) {
                        Vec3 q = sp.position().add(flat(look).scale(2.2 + t % 9 * 0.45));
                        show(sp, z, floor(w, q, 3), 14, 0.5 + 0.05 * (t % 9));
                    }
                    if (t % 5 == 0) {
                        sound(w, from, Sounds.FIRE.get(), 0.7f, Sounds.near(1.1f));
                        strike(sp, z, front(sp, 7, 34).stream().filter(sp::hasLineOfSight).toList(), 3.6f * power);
                    }
                    return t < 24;
                }, () -> { });
            }
            case ICE -> { // Cold Company: whoever stands next to you is sorry
                Conjured c = Conjured.seal(w, sp.position(), 4.6, z.element().ordinal(), z.color(), 0xFFFFFF, 1.2f, 122);
                sound(w, sp.position(), Sounds.ICE.get(), 1.1f, Sounds.near(0.9f));
                Ongoing.stop(sp, "cold");
                Ongoing.start(sp, "cold", t -> {
                    c.setPos(sp.position());
                    if (t % 20 == 0) {
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false));
                        List<LivingEntity> near = Foes.around(sp, sp.position(), 4.6);
                        near.forEach(e -> {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), sp);
                            show(sp, z, floor(w, e.position(), 4), 18, 0.5);
                        });
                        strike(sp, z, near, 3 * power);
                    }
                    return t < 120;
                }, c::finish);
            }
            case STORM -> { // Loose Spark: it drifts off, and it's in a bad mood
                Vec3 way = sp.getLookAngle();
                Vec3[] at = {sp.getEyePosition().add(way.scale(1.2))};
                Conjured c = Conjured.make(w, Conjured.Kind.ORB, at[0], 0, null, 62, 0.34f, null).painted(z.color(), 0xFFFFFF, 1);
                Ongoing.start(sp, name, t -> {
                    Vec3 to = at[0].add(way.scale(0.3));
                    at[0] = open(sp, at[0], to) ? to : at[0];
                    c.setPos(at[0]);
                    dust(sp, z, at[0], 2, 0.3, 1.2f);
                    if (t % 7 == 3) {
                        Foes.around(sp, at[0], 5.5).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at[0]))).limit(3).forEach(e -> {
                            Conjured.streak(w, at[0].add(0, -1, 0), e.getBoundingBox().getCenter().add(0, -1, 0), z.color(), 0xFFFFFF);
                            strike(sp, z, List.of(e), 2.6f * power);
                        });
                        sound(w, at[0], Sounds.STORM.get(), 0.35f, Sounds.near(1.8f));
                    }
                    return t < 58;
                }, c::finish);
            }
            case WIND -> { // Up and Over
                Vec3 way = flat(sp.getLookAngle()), from = sp.position();
                List<LivingEntity> near = Foes.around(sp, from, 5);
                strike(sp, z, near, 6 * power);
                near.forEach(e -> shove(e, flat(e.position().subtract(from)).scale(1.1).add(0, 0.35, 0)));
                show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, from, 18, 0.9);
                ripple(sp, z, from, 5);
                sound(w, from, Sounds.GALE.get(), 1.1f, Sounds.near(1.3f));
                sp.setDeltaMovement(way.x * 0.85, 1.05, way.z * 0.85);
                sp.hurtMarked = true;
                Ongoing.start(sp, name, t -> {
                    sp.resetFallDistance();
                    return t < 6 || !sp.onGround() && t < 80;
                }, () -> { });
            }
            case SHADOW -> { // Long Shadow: yours reaches further than you do
                Vec3 way = flat(sp.getLookAngle()), from = sp.position();
                Set<UUID> met = new HashSet<>();
                Vec3[] last = {from};
                sound(w, from, Sounds.DUSK.get(), 0.9f, Sounds.near(0.8f));
                Ongoing.start(sp, name, t -> {
                    Vec3 p = floor(w, from.add(way.scale(1.5 + 1.5 * t)).with(Direction.Axis.Y, last[0].y), 3);
                    if (Math.abs(p.y - last[0].y) > 2.2) {
                        return false;
                    }
                    last[0] = p;
                    show(sp, z, p, 30, 0.42);
                    List<LivingEntity> hit = Foes.around(sp, p, 1.6).stream().filter(e -> met.add(e.getUUID())).toList();
                    strike(sp, z, hit, 9 * power);
                    hit.forEach(e -> Captains.bind(sp, e, 40));
                    return t < 9;
                }, () -> { });
            }
            case MOON -> { // Low Moon
                Vec3 p = aim(sp, 16);
                Arts.mark(sp, z, p, 14, 3);
                show(sp, z, Element.MOON.ordinal(), Conjured.FALL, p, 24, 1.7);
                sound(w, sp.position(), Sounds.MOONLIGHT.get(), 1, Sounds.near(1.1f));
                sp.heal(4);
                Ongoing.start(sp, name, t -> {
                    if (t == 14) {
                        ripple(sp, z, p, 3.6);
                        sound(w, p, Sounds.BLAST.get(), 0.7f, Sounds.near(1.1f));
                        strike(sp, z, Foes.around(sp, p, 3.4), 12 * power);
                    }
                    return t < 14;
                }, () -> { });
            }
            case BLOOD -> { // Red Thread
                LivingEntity e = target(sp, 14);
                if (e == null) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                sound(w, sp.position(), Sounds.BLOOD.get(), 1.1f, Sounds.near(0.8f));
                Ongoing.start(sp, name, t -> {
                    if (!e.isAlive() || e.level() != w || e.distanceTo(sp) > 18) {
                        return false; // it snaps
                    }
                    if (t % 10 == 0) {
                        Conjured.streak(w, e.getBoundingBox().getCenter().add(0, -1, 0), sp.position(), z.color(), 0xFFB0B0);
                        sp.heal(Math.min(2, strike(sp, z, List.of(e), 2.4f * power) * 0.4f));
                    }
                    return t < 80;
                }, () -> { });
            }
            case STONE -> { // Thrown Hill
                Vec3[] at = {sp.getEyePosition().add(sp.getLookAngle().scale(1.3))}, go = {sp.getLookAngle().scale(1.15).add(0, 0.16, 0)};
                Conjured c = show(sp, z, Element.STONE.ordinal(), Conjured.FLAT, at[0], 60, 0.55);
                sound(w, sp.position(), Sounds.STONE.get(), 1, Sounds.near(1.1f));
                Ongoing.start(sp, name, t -> {
                    Vec3 to = at[0].add(go[0]);
                    boolean hit = !open(sp, at[0], to) || !Foes.around(sp, at[0].add(0, -0.8, 0), 1.3).isEmpty();
                    if (!hit && t < 50) {
                        at[0] = to;
                        go[0] = go[0].add(0, -0.035, 0);
                        c.setPos(to);
                        return true;
                    }
                    Vec3 p = floor(w, at[0], 3);
                    ripple(sp, z, p, 3.2);
                    show(sp, z, p, 26, 0.9);
                    sound(w, p, Sounds.BLAST.get(), 0.9f, Sounds.near(0.8f));
                    List<LivingEntity> who = Foes.around(sp, at[0].add(0, -0.8, 0), 3.2);
                    strike(sp, z, who, 12 * power);
                    who.forEach(e -> shove(e, new Vec3(0, 0.45, 0)));
                    return false;
                }, c::discard);
            }
        }
        return true;
    }
}
