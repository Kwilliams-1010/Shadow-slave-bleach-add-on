package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Transcendent. Nobody ever thinks about the ground. */
final class Faultwalker extends Calling {
    Faultwalker() {
        super("faultwalker", Rank.TRANSCENDENT, 4, 0xDE9650, "nothing_stays_put", new String[] {"hairline", "upheaval", "sinkhole", "tremor", "big_one"}, new int[] {16, 14, 28, 40, 130}, new int[] {55, 95, 280, 280, 2400});
    }

    private void quake(ServerPlayer sp, Vec3 at, float loud, float pitch) {
        sound(sp, at, Sounds.STONE.get(), loud, Sounds.near(pitch));
        sound(sp, at, SoundEvents.GENERIC_EXPLODE, loud * 0.5f, pitch * 0.7f);
        var under = sp.level().getBlockState(net.minecraft.core.BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!under.isAir()) {
            sp.serverLevel().sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, under), at.x, at.y + 0.2, at.z, 40, 1.2, 0.3, 1.2, 0.2);
        }
    }

    /** Off the ground, but not out of it: being hit pushes them away already, and this takes that back. */
    private static void hop(LivingEntity e, Vec3 mid, double up) {
        Vec3 in = Arts.flat(mid.subtract(e.position()));
        Arts.shove(e, in.scale(e.position().distanceTo(mid) > 3 ? 0.36 : 0).add(0, e.onGround() ? up : -0.3, 0));
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle());
        float yaw = sp.getYRot();
        switch (slot) {
            case 0 -> {
                Set<UUID> met = new HashSet<>();
                also(sp, t -> {
                    Vec3 p = floor(sp, mid.add(f.scale(1.6 + t * 1.5)));
                    if (t % 2 == 0) {
                        facing(sp, FAULT, p, yaw, 30, 0.62 + 0.04 * t);
                        quake(sp, p, 0.9f, 1.2f);
                    }
                    List<LivingEntity> who = foes(sp, p, 2.3).stream().filter(e -> met.add(e.getUUID())).toList();
                    strike(sp, who, 10.5f);
                    who.forEach(e -> Arts.shove(e, new Vec3(0, 0.35, 0)));
                    return t < 8;
                });
            }
            case 1 -> {
                facing(sp, FAULT, mid, yaw, 26, 1);
                quake(sp, mid, 1.2f, 1);
                strike(sp, foes(sp, mid, 3.4), 6);
                sp.setDeltaMovement(f.x * 1.05, 1.05, f.z * 1.05);
                sp.hurtMarked = true;
                lasting(sp, "jump", t -> {
                    sp.resetFallDistance();
                    if (t > 7 && sp.onGround()) {
                        Vec3 p = sp.position();
                        for (int i = 0; i < 3; i++) {
                            facing(sp, FAULT, p, yaw + 60 * i, 32, 1.1);
                        }
                        ripple(sp, p, 5.5);
                        quake(sp, p, 1.6f, 0.7f);
                        List<LivingEntity> who = foes(sp, p, 5.5);
                        strike(sp, who, 9.5f);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(p)).scale(0.6).add(0, 0.5, 0)));
                        return false;
                    }
                    return t < 80;
                }, () -> { });
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 18);
                double r = 4.2;
                mark(sp, p, 74, r);
                for (int i = 0; i < 6; i++) {
                    facing(sp, FAULT, round(p, i * Math.PI / 3, 3.4), i * 60, 74, 0.6);
                }
                quake(sp, p, 1.5f, 0.6f);
                List<LivingEntity> in = foes(sp, p, r);
                strike(sp, in, 7);
                in.forEach(e -> Captains.bind(sp, e, 40));
                also(sp, t -> {
                    if (t % 5 == 0) {
                        foes(sp, p, r + 1.5).forEach(e -> Arts.shove(e, Arts.flat(p.subtract(e.position())).scale(0.16).add(0, -0.3, 0)));
                    }
                    if (t % 10 == 9) {
                        strike(sp, foes(sp, p, r), 2.4f);
                        quake(sp, p, 0.7f, 0.8f);
                    }
                    return t < 70;
                });
            }
            case 3 -> {
                also(sp, t -> {
                    if (t % 6 == 0) {
                        int k = t / 6;
                        double r = 4 + 3.2 * k;
                        ripple(sp, mid, r);
                        quake(sp, mid, 1.4f, 0.9f - 0.1f * k);
                        for (int i = 0; i < 4 + 2 * k; i++) {
                            double a = i * Math.PI * 2 / (4 + 2 * k) + k * 0.5;
                            facing(sp, FAULT, round(mid, a, r - 1), (float) Math.toDegrees(a), 30, 0.7 + 0.1 * k);
                        }
                        List<LivingEntity> who = foes(sp, mid, r).stream().filter(e -> e.onGround() || e.getY() - mid.y < 3).toList();
                        strike(sp, who, 6.2f);
                        who.forEach(e -> {
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                            hop(e, mid, 0.28);
                        });
                    }
                    return t < 24;
                });
            }
            default -> {
                mark(sp, mid, 72, 15);
                sound(sp, mid, SoundEvents.WARDEN_EMERGE, 1.6f, 0.5f);
                lasting(sp, "big", t -> {
                    if (t % 9 == 3 && t < 54) {
                        int k = t / 9;
                        for (int i = 0; i < 5; i++) {
                            double a = sp.getRandom().nextDouble() * Math.PI * 2;
                            facing(sp, FAULT, round(mid, a, 3 + 2 * k), sp.getRandom().nextInt(360), 88 - t, 1.1 + 0.1 * k);
                        }
                        quake(sp, mid, 1.7f, 0.5f + 0.05f * k);
                        ripple(sp, mid, 5 + 2 * k);
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 6.2f);
                        who.forEach(e -> hop(e, mid, 0.24));
                    }
                    if (t == 64) { // and it opens from one end to the other
                        for (int i = -4; i <= 4; i++) {
                            facing(sp, FAULT, mid.add(f.scale(i * 3.2)), yaw, 36, 1.9);
                        }
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 2, Sounds.near(0.4f));
                        quake(sp, mid, 2, 0.4f);
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 27);
                        who.forEach(e -> {
                            e.setSecondsOnFire(5);
                            Arts.shove(e, new Vec3(0, 0.9, 0));
                        });
                    }
                    return t < 65;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 12, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADDITION);
    }

    /** It doesn't stop. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 26 == 13) {
            Vec3 mid = sp.position();
            for (int i = 0; i < 3; i++) {
                facing(sp, FAULT, round(mid, sp.getRandom().nextDouble() * Math.PI * 2, 3 + 4 * sp.getRandom().nextDouble()), sp.getRandom().nextInt(360), 34, 0.8);
            }
            quake(sp, mid, 1, 0.8f);
            List<LivingEntity> who = foes(sp, mid, 8.5);
            strike(sp, who, 5.4f);
            who.forEach(e -> Arts.shove(e, new Vec3(0, 0.24, 0)));
        }
    }

    /** The flaw: it only works with both feet on it. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && !sp.onGround() ? amount * 0.75f : amount;
    }
}
