package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.FlashStep;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Transcendent. They were all standing up when it got here. They still are. */
final class Winterkill extends Calling {
    Winterkill() {
        super("winterkill", Rank.TRANSCENDENT, 4, 0xC4EEFF, "day_it_never_thawed", new String[] {"cold_snap", "black_ice", "frozen_solid", "whiteout", "absolute_zero"}, new int[] {15, 14, 28, 42, 130}, new int[] {50, 90, 260, 320, 2400});
    }

    private static void chill(List<LivingEntity> who, int ticks) {
        who.forEach(e -> {
            give(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), Math.min(300, e.getTicksRequiredToFreeze() + ticks)));
        });
    }

    private void flakes(ServerPlayer sp, Vec3 at, int n, double wide) {
        sp.serverLevel().sendParticles(com.ssbleach.fx.Spark.flake(0xE8FAFF, 1.5f), at.x, at.y, at.z, n, wide, wide * 0.6, wide, 0.06);
    }

    private void shatter(ServerPlayer sp, Vec3 at, float pitch) {
        sound(sp, at, SoundEvents.GLASS_BREAK, 2, pitch);
        sound(sp, at, Sounds.ICE.get(), 1.2f, Sounds.near(pitch));
        flakes(sp, at.add(0, 1, 0), 40, 0.8);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                Vec3 p = Arts.aim(sp, 20);
                show(sp, 1, Conjured.RISE, floor(sp, p), 26, 0.95);
                shatter(sp, p, 1.2f);
                List<LivingEntity> who = foes(sp, p, 2.7);
                strike(sp, who, 10);
                chill(who, 60);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 13)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 way = sp.position().subtract(mid);
                int n = (int) Math.ceil(way.length() / 2);
                Set<UUID> met = new HashSet<>();
                also(sp, t -> {
                    if (t % 10 == 1) {
                        for (int i = 0; i <= n; i++) {
                            Vec3 p = floor(sp, mid.add(way.scale(i / (double) Math.max(1, n))));
                            if (t == 1) {
                                show(sp, 1, Conjured.RISE, p, 50, 0.5);
                            }
                            List<LivingEntity> who = foes(sp, p, 1.8);
                            strike(sp, who.stream().filter(e -> met.add(e.getUUID())).toList(), 7.5f);
                            chill(who, 40);
                        }
                        sound(sp, mid, Sounds.ICE.get(), 0.8f, Sounds.near(1.2f));
                    }
                    return t < 46;
                });
            }
            case 2 -> {
                LivingEntity e = Arts.target(sp, 20);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                double size = Math.max(0.95, e.getBbWidth() * 1.25);
                facing(sp, TOMB, e.position(), sp.getYRot(), 44, size);
                sound(sp, e.position(), Sounds.ICE.get(), 1.4f, Sounds.near(0.6f));
                strike(sp, List.of(e), 5);
                Captains.bind(sp, e, 40);
                chill(List.of(e), 80);
                also(sp, t -> {
                    if (t == 38) { // and that's the part that hurts
                        Vec3 p = e.position();
                        shatter(sp, p, 0.7f);
                        ripple(sp, p, 4);
                        strike(sp, List.of(e), 15);
                        List<LivingEntity> near = foes(sp, p, 4).stream().filter(o -> o != e).toList();
                        strike(sp, near, 7);
                        chill(near, 60);
                    }
                    return t < 39 && (e.isAlive() || t < 38);
                });
            }
            case 3 -> {
                sound(sp, mid, Sounds.GALE.get(), 1.4f, Sounds.near(0.8f));
                lasting(sp, "whiteout", t -> { // it goes where you go
                    Vec3 p = sp.position();
                    if (t % 2 == 0) {
                        flakes(sp, p.add(0, 2, 0), 26, 5);
                    }
                    if (t % 10 == 3) {
                        List<LivingEntity> who = foes(sp, p, 9);
                        strike(sp, who, 2.9f);
                        chill(who, 40);
                        who.forEach(e -> give(e, MobEffects.BLINDNESS, 30, 0));
                        sound(sp, p, Sounds.GALE.get(), 0.7f, Sounds.near(1.1f));
                    }
                    if (t % 30 == 0) {
                        mark(sp, p, 30, 9);
                    }
                    return t < 110;
                }, () -> { });
            }
            default -> {
                List<LivingEntity> who = foes(sp, mid, 15);
                mark(sp, mid, 66, 15);
                sound(sp, mid, Sounds.ICE.get(), 2, Sounds.near(0.4f));
                who.stream().limit(14).forEach(e -> facing(sp, TOMB, e.position(), sp.getRandom().nextInt(360), 58, Math.max(1, e.getBbWidth() * 1.3)));
                for (int i = 0; i < 10; i++) {
                    rise(sp, TOMB, floor(sp, round(mid, i * Math.PI / 5, 11)), 62, 1.5 + 0.5 * (i % 2));
                }
                strike(sp, who, 8);
                who.forEach(e -> Captains.bind(sp, e, 54));
                chill(who, 120);
                lasting(sp, "zero", t -> {
                    if (t % 12 == 6 && t < 48) {
                        flakes(sp, mid.add(0, 2, 0), 90, 8);
                        sound(sp, mid, SoundEvents.GLASS_HIT, 2, 0.5f + 0.01f * t);
                    }
                    if (t == 54) {
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(1));
                        shatter(sp, mid, 0.5f);
                        who.stream().filter(LivingEntity::isAlive).limit(10).forEach(e -> flakes(sp, e.position().add(0, 1, 0), 30, 0.8));
                        strike(sp, who, 42);
                    }
                    return t < 55;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 10, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION).modifier(Attributes.MOVEMENT_SPEED, 0.1, Operation.MULTIPLY_TOTAL);
    }

    /** Every second, two of them stop for a moment. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            List<LivingEntity> who = Arts.nearest(sp, 13, 2);
            who.forEach(e -> {
                show(sp, 1, Conjured.RISE, floor(sp, e.position()), 22, Math.max(0.8, e.getBbWidth()));
                shatter(sp, e.position(), 1);
                strike(sp, List.of(e), 4.8f);
            });
            chill(who, 40);
        }
    }

    /** The flaw: it's too warm for it. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && sp.level().getBiome(sp.blockPosition()).value().getBaseTemperature() >= 1.5f ? amount * 0.8f : amount;
    }
}
