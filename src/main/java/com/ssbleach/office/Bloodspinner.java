package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.zanpakuto.Arts;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Ascended. It isn't their web that's red. It's what goes through it.
 * It was the Thornwright until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class Bloodspinner extends Calling {
    Bloodspinner() {
        super("thornwright", Rank.ASCENDED, 5, 0xD8325E, "the_house_that_grew", new String[] {"prick", "through_the_hedge", "bloodroot", "red_harvest", "garden_of_debts"}, new int[] {8, 10, 24, 30, 100}, new int[] {40, 80, 240, 220, 2400});
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                LivingEntity e = Arts.target(sp, 18);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                pay(sp, 1.5f);
                rise(sp, LEGS, floor(sp, e.position()), 26, Math.max(0.7, e.getBbWidth() * 0.8));
                sound(sp, e.position(), SoundEvents.SPIDER_HURT, 1.4f, 0.5f);
                strike(sp, List.of(e), 11.5f);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 11)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                pay(sp, 1);
                Vec3 to = sp.position(), way = to.subtract(mid);
                int n = (int) Math.ceil(way.length() / 2);
                also(sp, t -> {
                    if (t % 10 == 1) {
                        for (int i = 0; i <= n; i++) {
                            Vec3 p = floor(sp, mid.add(way.scale(i / (double) Math.max(1, n))));
                            if (t == 1) {
                                rise(sp, WEB, p, 50, 0.9);
                            }
                            strike(sp, foes(sp, p, 1.7), t == 1 ? 6 : 1.4f);
                        }
                    }
                    return t < 46;
                });
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 16);
                pay(sp, 2);
                mark(sp, p, 58, 4);
                for (int i = 0; i < 5; i++) {
                    rise(sp, i == 0 ? WEB : LEGS, i == 0 ? floor(sp, p) : floor(sp, round(p, i * Math.PI / 2, 3)), 58, i == 0 ? 4 : 0.7);
                }
                foes(sp, p, 4).forEach(e -> Captains.bind(sp, e, 50));
                sound(sp, p, SoundEvents.SPIDER_AMBIENT, 2, 0.4f);
                float[] drunk = {0};
                also(sp, t -> {
                    if (t % 10 == 2) {
                        float back = Math.min(10 - drunk[0], strike(sp, foes(sp, p, 4), 2.6f) * 0.25f);
                        if (back > 0) {
                            drunk[0] += back;
                            sp.heal(back);
                        }
                    }
                    return t < 54;
                });
            }
            case 3 -> {
                List<LivingEntity> who = Arts.front(sp, 10, 55);
                float empty = 1 - sp.getHealth() / sp.getMaxHealth();
                pay(sp, 2);
                Vec3 f = Arts.flat(sp.getLookAngle());
                for (int i = 0; i < 7; i++) {
                    rise(sp, LEGS, floor(sp, mid.add(f.yRot((float) Math.toRadians(-48 + 16 * i)).scale(4 + 3 * (i % 2)))), 34, 0.9 + 0.5 * empty);
                }
                sound(sp, mid, SoundEvents.SPIDER_DEATH, 2, 0.4f);
                strike(sp, who, 12 + 14 * empty);
            }
            default -> {
                float paid = sp.getMaxHealth() * 0.25f;
                pay(sp, paid);
                for (int i = 0; i < 13; i++) { // a net of them, edge to edge
                    rise(sp, WEB, floor(sp, i == 0 ? mid : round(mid, i * Math.PI / 3 + (i > 6 ? Math.PI / 6 : 0), i > 6 ? 10.4 : 6)), 66, 3.6);
                }
                float[] back = {0};
                lasting(sp, "garden", t -> {
                    if (t % 8 == 0 && t < 40) {
                        int k = t / 8, n = 5 + 3 * k;
                        double r = 3 + 2.6 * k;
                        for (int i = 0; i < n; i++) {
                            rise(sp, LEGS, floor(sp, round(mid, i * Math.PI * 2 / n + k * 0.5, r)), 62 - t, 0.62 + 0.1 * k);
                        }
                        sound(sp, mid, SoundEvents.SPIDER_AMBIENT, 2, 0.4f + 0.05f * k);
                        float more = Math.min(paid + 14 - back[0], strike(sp, foes(sp, mid, r + 1.6), 9.5f) * 0.15f);
                        if (more > 0) {
                            back[0] += more;
                            sp.heal(more);
                        }
                    }
                    return t < 41;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION).modifier(Attributes.ARMOR, 5, Operation.ADDITION).modifier(Attributes.MOVEMENT_SPEED, 0.15, Operation.MULTIPLY_TOTAL);
    }

    /** You're standing in the middle of the nest, wherever you stand. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 14 == 7) {
            Vec3 p = floor(sp, round(sp.position(), sp.getRandom().nextDouble() * Math.PI * 2, 2 + 2.5 * sp.getRandom().nextDouble()));
            rise(sp, sp.getRandom().nextInt(3) == 0 ? WEB : LEGS, p, 60, 0.75);
            List<LivingEntity> who = foes(sp, sp.position(), 6);
            strike(sp, who, 4.2f);
        }
    }

    /** In Bankai what your sword takes, you keep a quarter of. */
    void struck(ServerPlayer sp, float dealt) {
        if (released(sp)) {
            sp.heal(Math.min(4, dealt * 0.25f));
        }
    }

    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        if (released(sp) && s.getEntity() instanceof LivingEntity e && e != sp && s.getDirectEntity() == e) {
            also(sp, t -> {
                if (t == 1) {
                    strike(sp, List.of(e), 3);
                }
                return t < 2;
            });
        }
        return amount;
    }
}
