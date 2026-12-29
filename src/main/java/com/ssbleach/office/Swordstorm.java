package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Awakened. It was only ever a question of having enough of them. */
final class Swordstorm extends Calling {
    Swordstorm() {
        super("swordstorm", Rank.AWAKENED, 8, 0xA9CBFF, "sky_full_of_swords", new String[] {"first_volley", "ride_the_blade", "circling_steel", "nowhere_to_hide", "ten_thousand_swords"}, new int[] {14, 12, 26, 35, 125}, new int[] {45, 80, 280, 260, 2400});
    }

    private void drop(ServerPlayer sp, Vec3 at, int life, double size) {
        show(sp, SWORD, Conjured.DROP, floor(sp, at), life + Conjured.DROPS, size);
    }

    /** One that flies out of the air beside them and into somebody. */
    private void send(ServerPlayer sp, Vec3 from, LivingEntity e, int late, float damage) {
        Conjured[] c = {null};
        also(sp, t -> {
            if (t == late) {
                c[0] = show(sp, SWORD, Conjured.FLAT, from, 14, 0.62);
                sound(sp, from, SoundEvents.TRIDENT_THROW, 0.7f, 1.5f);
            }
            if (t >= late) {
                c[0].setPos(from.lerp(middle(e), Math.min(1, (t - late) / 5.0)));
            }
            if (t == late + 5) {
                c[0].finish();
                sound(sp, e.position(), Sounds.SLASH.get(), 0.7f, Sounds.near(1.4f));
                strike(sp, List.of(e), damage);
            }
            return t < late + 5 && e.isAlive();
        });
    }

    private Vec3 beside(ServerPlayer sp, int i) {
        Vec3 f = Arts.flat(sp.getLookAngle());
        return sp.position().add(f.yRot((float) Math.PI / 2).scale((i % 2 == 0 ? 1 : -1) * (1.2 + 0.5 * (i / 2)))).add(0, 2.4 + 0.3 * (i % 3), 0);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                List<LivingEntity> who = Arts.front(sp, 20, 40);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                List<LivingEntity> near = who.stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).toList();
                for (int i = 0; i < 3; i++) {
                    send(sp, beside(sp, i), near.get(i % near.size()), 2 * i, 3.1f);
                }
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 14)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 way = sp.position().subtract(mid);
                int n = (int) Math.ceil(way.length() / 2);
                Set<UUID> met = new HashSet<>();
                also(sp, t -> {
                    if (t < n) {
                        drop(sp, mid.add(way.scale((t + 0.5) / n)), 26, 0.8);
                    }
                    if (t >= Conjured.DROPS && t - Conjured.DROPS < n) {
                        Vec3 p = mid.add(way.scale((t - Conjured.DROPS + 0.5) / n));
                        sound(sp, p, Sounds.SLASH.get(), 0.6f, Sounds.near(1.2f));
                        strike(sp, foes(sp, p, 2.2).stream().filter(e -> met.add(e.getUUID())).toList(), 7);
                    }
                    return t < n + Conjured.DROPS;
                });
            }
            case 2 -> {
                int n = 5;
                Conjured[] all = new Conjured[n];
                for (int i = 0; i < n; i++) {
                    all[i] = show(sp, SWORD, Conjured.FLAT, mid.add(0, 1, 0), 130, 0.55);
                }
                Map<UUID, Integer> met = new HashMap<>();
                lasting(sp, "circle", t -> {
                    for (int i = 0; i < n; i++) {
                        all[i].setPos(round(sp.position(), t * 0.32 + i * Math.PI * 2 / n, 3).add(0, 1.05, 0));
                    }
                    List<LivingEntity> hit = foes(sp, sp.position(), 4.1).stream().filter(e -> t - met.getOrDefault(e.getUUID(), -99) >= 10).toList();
                    hit.forEach(e -> met.put(e.getUUID(), t));
                    if (!hit.isEmpty()) {
                        sound(sp, sp.position(), Sounds.SLASH.get(), 0.5f, Sounds.near(1.7f));
                        strike(sp, hit, 2.3f);
                    }
                    return t < 120;
                }, () -> java.util.Arrays.stream(all).forEach(Conjured::finish));
            }
            case 3 -> { // walls don't come into it
                List<LivingEntity> who = foes(sp, mid, 18).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).limit(6).toList();
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                int n = Math.max(3, 12 / who.size());
                sound(sp, mid, SoundEvents.TRIDENT_RIPTIDE_1, 1.4f, 1.3f);
                also(sp, t -> {
                    if (t % 3 == 0 && t / 3 < n) {
                        who.stream().filter(LivingEntity::isAlive).forEach(e -> drop(sp, e.position(), 22, 0.9));
                    }
                    if (t >= Conjured.DROPS && (t - Conjured.DROPS) % 3 == 0 && (t - Conjured.DROPS) / 3 < n) {
                        sound(sp, who.get(0).position(), Sounds.SLASH.get(), 0.8f, Sounds.near(1));
                        strike(sp, who, n > 6 ? 3 : 4.6f);
                    }
                    return t < 3 * n + Conjured.DROPS;
                });
            }
            default -> {
                mark(sp, mid, 70, 13);
                sound(sp, mid, SoundEvents.TRIDENT_RIPTIDE_3, 2, 0.7f);
                lasting(sp, "rain", t -> {
                    if (t < 50) {
                        for (int i = 0; i < 2; i++) {
                            drop(sp, round(mid, sp.getRandom().nextDouble() * Math.PI * 2, 13 * Math.sqrt(sp.getRandom().nextDouble())), 60 - t / 2, 0.8 + 0.7 * sp.getRandom().nextDouble());
                        }
                    }
                    if (t % 6 == 5 && t < 53) {
                        sound(sp, mid, Sounds.SLASH.get(), 1, Sounds.near(0.9f + 0.01f * t));
                        strike(sp, foes(sp, mid, 13.5), 4.6f);
                    }
                    if (t == 60) {
                        foes(sp, mid, 14).stream().limit(8).forEach(e -> drop(sp, e.position(), 30, 2.6));
                    }
                    if (t == 60 + Conjured.DROPS) {
                        ripple(sp, mid, 14);
                        sound(sp, mid, Sounds.BLAST.get(), 1.5f, Sounds.near(1));
                        sound(sp, mid, Sounds.SLASH_HEAVY.get(), 1.4f, Sounds.near(0.6f));
                        strike(sp, foes(sp, mid, 14), 18);
                    }
                    return t < 61 + Conjured.DROPS;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ATTACK_SPEED, 0.3, Operation.MULTIPLY_TOTAL).modifier(Attributes.MOVEMENT_SPEED, 0.2, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION);
    }

    /** They come down by themselves, two a second. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 10 == 5) {
            List<LivingEntity> who = foes(sp, sp.position(), 13);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                drop(sp, e.position(), 18, 0.9);
                also(sp, t -> {
                    if (t == Conjured.DROPS) {
                        sound(sp, e.position(), Sounds.SLASH.get(), 0.7f, Sounds.near(1.1f));
                        strike(sp, List.of(e), 3.1f);
                    }
                    return t < Conjured.DROPS + 1;
                });
            }
        }
    }

    /** The flaw: all those swords, and not one shield. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        return s.is(DamageTypeTags.IS_PROJECTILE) ? amount * 1.4f : amount;
    }
}
