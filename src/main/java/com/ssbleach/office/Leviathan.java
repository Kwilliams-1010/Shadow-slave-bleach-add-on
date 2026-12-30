package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Sacred. The sea isn't deep because of the water. It's deep because of what's at the bottom. */
final class Leviathan extends Calling {
    Leviathan() {
        super("leviathan", Rank.SACRED, 1, 0x3CC4DA, "thousand_fathoms", new String[] {"first_arm", "undertow", "crushing_depth", "it_comes_up", "deep_water"}, new int[] {20, 16, 32, 46, 135}, new int[] {70, 100, 300, 300, 2400});
    }

    private void splash(ServerPlayer sp, Vec3 at, double wide, float pitch) {
        sp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, (int) (60 * wide), wide, 0.5, wide, 0.3);
        dust(sp, at.add(0, 0.6, 0), (int) (14 * wide), wide * 0.6, 2.2f);
        sound(sp, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, pitch);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle());
        switch (slot) {
            case 0 -> {
                LivingEntity e = Arts.target(sp, 20);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                rise(sp, TENTACLES, floor(sp, e.position()), 32, Math.max(1, e.getBbWidth()));
                splash(sp, e.position(), 1, 0.7f);
                strike(sp, List.of(e), 14.5f);
                give(e, MobEffects.MOVEMENT_SLOWDOWN, 50, 3);
                Arts.shove(e, new Vec3(0, -0.6, 0));
            }
            case 1 -> {
                List<LivingEntity> who = foes(sp, mid, 7);
                if (!FlashStep.dash(sp, 11)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 p = sp.position();
                splash(sp, mid, 2, 0.9f);
                splash(sp, p, 2, 0.7f);
                ripple(sp, p, 5.5);
                who.forEach(e -> Arts.shove(e, Arts.flat(p.subtract(e.position())).scale(1.5).add(0, 0.25, 0))); // they come along whether they like it or not
                also(sp, t -> {
                    if (t == 7) {
                        rise(sp, TENTACLES, floor(sp, p), 26, 1.3);
                        splash(sp, p, 2, 0.6f);
                        strike(sp, foes(sp, p, 6), 10.5f);
                    }
                    return t < 8;
                });
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 20);
                double r = 4.4;
                mark(sp, p, 110, r);
                sound(sp, p, SoundEvents.AMBIENT_UNDERWATER_ENTER, 2, 0.5f);
                also(sp, t -> {
                    if (t % 10 == 2) {
                        List<LivingEntity> who = foes(sp, p, r);
                        strike(sp, who, t == 2 ? 6 : 3.2f);
                        who.forEach(e -> {
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 24, 4);
                            give(e, MobEffects.DIG_SLOWDOWN, 24, 2);
                            Arts.shove(e, new Vec3(0, -0.5, 0));
                        });
                        sp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_POP, p.x, p.y + 1.4, p.z, 40, r * 0.5, 1, r * 0.5, 0.05);
                        dust(sp, p.add(0, 1, 0), 16, r * 0.5, 2);
                    }
                    return t < 106;
                });
            }
            case 3 -> {
                Vec3 p = Arts.aim(sp, 20);
                mark(sp, p, 24, 6);
                sound(sp, p, SoundEvents.ELDER_GUARDIAN_CURSE, 1, 0.6f);
                also(sp, t -> {
                    if (t == 14) {
                        rise(sp, TENTACLES, floor(sp, p), 40, 2.6);
                        ripple(sp, p, 7);
                        splash(sp, p, 4, 0.5f);
                        sound(sp, p, Sounds.BLAST.get(), 1.4f, Sounds.near(0.6f));
                        List<LivingEntity> who = foes(sp, p, 6.5);
                        strike(sp, who, 23);
                        who.forEach(e -> Arts.shove(e, new Vec3(0, 1, 0)));
                    }
                    return t < 15;
                });
            }
            default -> {
                mark(sp, mid, 74, 15);
                sound(sp, mid, SoundEvents.ELDER_GUARDIAN_CURSE, 1.4f, 0.4f);
                lasting(sp, "deep", t -> {
                    if (t % 3 == 0 && t < 54) { // round, and in
                        foes(sp, mid, 15.5).forEach(e -> {
                            Vec3 in = Arts.flat(mid.subtract(e.position()));
                            if (e.position().distanceTo(mid) > 2.5) {
                                Arts.shove(e, in.scale(0.2).add(in.yRot((float) Math.PI / 2).scale(0.24)).add(0, 0.03, 0));
                            }
                        });
                        splash(sp, round(mid, t * 0.5, 9 - t * 0.12), 1.6, 0.9f);
                    }
                    if (t % 11 == 5 && t < 55) {
                        int k = t / 11;
                        for (int i = 0; i < 3; i++) {
                            rise(sp, TENTACLES, floor(sp, round(mid, i * 2.094 + k * 0.6, 5 + k)), 70 - t, 1.5);
                        }
                        strike(sp, foes(sp, mid, 15), 6.5f);
                    }
                    if (t == 64) {
                        rise(sp, TENTACLES, floor(sp, mid.add(f.scale(3))), 34, 4.4);
                        ripple(sp, mid, 15);
                        splash(sp, mid, 8, 0.4f);
                        sound(sp, mid, Sounds.BLAST.get(), 2, Sounds.near(0.4f));
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 40);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(mid)).scale(0.6).add(0, 0.9, 0)));
                    }
                    return t < 65;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 10, Operation.ADDITION).modifier(Attributes.MAX_HEALTH, 20, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 7, Operation.ADDITION);
    }

    /** Two arms at a time. It's got plenty. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 26 == 13) {
            Arts.nearest(sp, 14, 2).forEach(e -> {
                rise(sp, TENTACLES, floor(sp, e.position()), 28, Math.max(1, e.getBbWidth()));
                splash(sp, e.position(), 1, 0.8f);
                strike(sp, List.of(e), 7.6f);
                give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
            });
        }
        if (ticks % 40 == 1) {
            give(sp, MobEffects.WATER_BREATHING, 80, 0);
            give(sp, MobEffects.DOLPHINS_GRACE, 80, 0);
        }
    }

    /** The flaw: it's a long way from home. In the water it's anything but. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return sp.isInWaterOrRain() || e.isInWater() ? amount * 1.15f : released(sp) ? amount : amount * 0.93f;
    }
}
