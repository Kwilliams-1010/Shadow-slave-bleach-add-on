package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Awakened. He's got a chain for everybody, and none of them are long. */
final class Chainwarden extends Calling {
    Chainwarden() {
        super("chainwarden", Rank.AWAKENED, 8, 0xFF7440, "gate_is_shut", new String[] {"got_you", "swing_across", "shackles", "drag_under", "every_door_locked"}, new int[] {14, 12, 26, 36, 125}, new int[] {45, 80, 260, 270, 2400});
    }

    private void chain(ServerPlayer sp, Vec3 from, Vec3 to, int life) {
        Vec3 way = to.subtract(from);
        if (way.length() > 0.5) {
            Conjured.make(sp.serverLevel(), Conjured.Kind.BEAM, from, 0, null, life, 0.09f, null).painted(0x3A2A28, color, 1).point(way.normalize(), (float) way.length());
            for (double d = 0.4; d < way.length(); d += 0.9) {
                Vec3 p = from.add(way.normalize().scale(d));
                sp.serverLevel().sendParticles(com.ssbleach.fx.Spark.glow(color, 1.3f), p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.005);
            }
        }
    }

    private static void rattle(ServerPlayer sp, Vec3 at, float pitch) {
        sound(sp, at, SoundEvents.CHAIN_PLACE, 2, pitch);
        sound(sp, at, SoundEvents.CHAIN_HIT, 2, pitch * 0.8f);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle()), hand = sp.getEyePosition().add(0, -0.4, 0);
        switch (slot) {
            case 0 -> {
                LivingEntity e = Arts.target(sp, 22);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                chain(sp, hand, middle(e), 9);
                rattle(sp, e.position(), 1);
                strike(sp, List.of(e), 9);
                e.setSecondsOnFire(3);
                Vec3 to = mid.add(f.scale(2)).subtract(e.position());
                Arts.shove(e, new Vec3(to.x * 0.17, 0.28 + Math.max(0, to.y * 0.1), to.z * 0.17));
            }
            case 1 -> {
                Vec3 end = hand.add(sp.getLookAngle().scale(26));
                var hit = sp.level().clip(new net.minecraft.world.level.ClipContext(hand, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, sp));
                Vec3 to = hit.getLocation(), way = to.subtract(mid);
                chain(sp, hand, to, 10);
                rattle(sp, mid, 1.3f);
                double k = Math.min(2.3, 0.5 + way.length() * 0.09);
                sp.setDeltaMovement(way.normalize().scale(k).add(0, 0.35, 0));
                sp.hurtMarked = true;
                Set<UUID> met = new HashSet<>();
                lasting(sp, "swing", t -> { // and whoever's in the way of it
                    sp.resetFallDistance();
                    strike(sp, foes(sp, sp.position(), 2.4).stream().filter(e -> met.add(e.getUUID())).toList(), 7);
                    return t < 100 && !(t > 5 && (sp.onGround() || sp.isInWater()));
                }, () -> { });
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 18);
                mark(sp, p, 60, 3.4);
                rise(sp, CHAINS, p, 60, 1);
                rattle(sp, p, 0.7f);
                List<LivingEntity> who = foes(sp, p, 3.4);
                strike(sp, who, 6.5f);
                who.forEach(e -> {
                    Captains.bind(sp, e, 50);
                    e.setSecondsOnFire(4);
                });
                also(sp, t -> {
                    if (t % 10 == 9) {
                        strike(sp, foes(sp, p, 3.4), 1.8f);
                    }
                    return t < 52;
                });
            }
            case 3 -> {
                List<LivingEntity> who = Arts.nearest(sp, 14, 6);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                Vec3 p = floor(sp, mid.add(f.scale(3.5)));
                rise(sp, CHAINS, p, 44, 1.5);
                who.forEach(e -> chain(sp, p.add(0, 0.6, 0), middle(e), 16));
                rattle(sp, p, 0.6f);
                also(sp, t -> {
                    if (t < 14 && t % 2 == 0) {
                        who.stream().filter(e -> e.isAlive() && e.position().distanceTo(p) > 1.6).forEach(e -> Arts.shove(e, p.subtract(e.position()).normalize().scale(0.42).add(0, 0.05, 0)));
                    }
                    if (t == 16) {
                        ripple(sp, p, 5);
                        rattle(sp, p, 0.5f);
                        sound(sp, p, Sounds.BLAST.get(), 1, Sounds.near(0.8f));
                        strike(sp, who, 14.5f);
                        who.forEach(e -> {
                            e.setSecondsOnFire(5);
                            Captains.bind(sp, e, 24);
                        });
                    }
                    return t < 17;
                });
            }
            default -> {
                List<LivingEntity> who = foes(sp, mid, 14);
                mark(sp, mid, 66, 14);
                for (int i = 0; i < 8; i++) {
                    rise(sp, CHAINS, floor(sp, round(mid, i * Math.PI / 4, 9)), 70, 1.7);
                }
                rattle(sp, mid, 0.5f);
                sound(sp, mid, SoundEvents.IRON_DOOR_CLOSE, 2, 0.5f);
                who.forEach(e -> Captains.bind(sp, e, 54));
                lasting(sp, "locked", t -> {
                    if (t % 10 == 2 && t < 44) { // tighter every time
                        who.stream().filter(LivingEntity::isAlive).limit(12).forEach(e -> {
                            for (int i = 0; i < 3; i++) {
                                chain(sp, round(e.position(), i * 2.1 + t, 5).add(0, 5, 0), middle(e), 10);
                            }
                        });
                        rattle(sp, mid, 0.5f + 0.012f * t);
                        strike(sp, who, 4.6f);
                    }
                    if (t == 54) {
                        ripple(sp, mid, 14);
                        sound(sp, mid, Sounds.BLAST.get(), 1.7f, Sounds.near(0.6f));
                        sound(sp, mid, SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
                        strike(sp, who, 27);
                        who.forEach(e -> {
                            e.setSecondsOnFire(6);
                            Arts.shove(e, new Vec3(0, -1.4, 0));
                        });
                    }
                    return t < 55;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 8, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 5, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 0.5, Operation.ADDITION);
    }

    /** Two of them get a tug every second, and it's never gentle. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            Arts.nearest(sp, 14, 2).forEach(e -> {
                chain(sp, middle(e).add(sp.getRandom().nextDouble() * 6 - 3, 9, sp.getRandom().nextDouble() * 6 - 3), middle(e), 9);
                rattle(sp, e.position(), 1.1f);
                strike(sp, List.of(e), 4.3f);
                e.setSecondsOnFire(3);
                Vec3 to = sp.position().subtract(e.position());
                if (to.length() > 3) {
                    Arts.shove(e, to.normalize().scale(0.5).add(0, 0.12, 0));
                }
            });
        }
    }

    /** The flaw: they only reach so far. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && e.distanceTo(sp) > 10 ? amount * 0.8f : amount;
    }
}
