package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.fx.Conjured;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Ascended. Strings lightning between people the way others string lamps. */
final class Wirewalker extends Calling {
    /** What somebody has soaked up, waiting to be let go. */
    private static final Map<UUID, Float> HELD = new HashMap<>();

    Wirewalker() {
        super("wirewalker", Rank.ASCENDED, 5, 0xF7E26B, "city_without_a_switch", new String[] {"live_wire", "ride_the_wire", "static_net", "grounding", "the_whole_grid"}, new int[] {15, 12, 28, 32, 125}, new int[] {50, 80, 220, 300, 2400});
    }

    /** From one to the next to the next, a little weaker each time. */
    private void chain(ServerPlayer sp, Vec3 from, LivingEntity first, int most, float damage) {
        List<LivingEntity> met = new ArrayList<>();
        LivingEntity e = first;
        Vec3 at = from;
        for (int i = 0; i < most && e != null; i++) {
            line(sp, at, middle(e), 7, 0.09f);
            dust(sp, middle(e), 8, 0.4, 2);
            met.add(e);
            at = middle(e);
            strike(sp, List.of(e), damage * (float) Math.pow(0.8, i));
            Vec3 here = at;
            e = foes(sp, e.position(), 8).stream().filter(o -> !met.contains(o) && o.isAlive()).min(java.util.Comparator.comparingDouble(o -> middle(o).distanceToSqr(here))).orElse(null);
        }
        sound(sp, at, Sounds.STORM.get(), 0.7f, Sounds.near(1.7f));
    }

    private void bolt(ServerPlayer sp, Vec3 at, double size) {
        show(sp, STORM, Conjured.STRIKE, at, 11, size);
        dust(sp, at.add(0, 0.6, 0), 16, 0.7, 2.4f);
        sound(sp, at, Sounds.STORM.get(), 0.8f, Sounds.near(1.2f));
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
                chain(sp, sp.getEyePosition().add(0, -0.4, 0), e, 4, 9);
            }
            case 1 -> {
                LivingEntity e = Arts.target(sp, 22);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                if (!Arts.beside(sp, e, Arts.flat(e.position().subtract(mid)))) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                line(sp, mid.add(0, 1, 0), sp.position().add(0, 1, 0), 9, 0.16f);
                sound(sp, sp.position(), SoundEvents.TRIDENT_THUNDER, 0.6f, 1.8f);
                strike(sp, List.of(e), 8);
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 16);
                double r = 5;
                mark(sp, p, 100, r);
                also(sp, t -> {
                    if (t % 10 == 2) {
                        int k = t / 10;
                        for (int i = 0; i < 3; i++) {
                            double a = k * 0.7 + i * 1.05;
                            line(sp, round(p, a, r).add(0, 0.5, 0), round(p, a + Math.PI, r).add(0, 0.5, 0), 11, 0.05f);
                        }
                        List<LivingEntity> who = foes(sp, p, r);
                        strike(sp, who, 2.3f);
                        who.forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 3));
                        sound(sp, p, SoundEvents.BEE_LOOP, 0.7f, 2);
                    }
                    return t < 98;
                });
            }
            case 3 -> {
                HELD.put(sp.getUUID(), 0f);
                sound(sp, mid, SoundEvents.BEACON_ACTIVATE, 1, 2);
                lasting(sp, "ground", t -> {
                    if (t % 6 == 0) {
                        dust(sp, sp.position().add(0, 1, 0), 6, 0.5, 1.8f);
                    }
                    return t < 80;
                }, () -> {
                    Float held = HELD.remove(sp.getUUID());
                    if (held != null && sp.isAlive() && !sp.isRemoved()) {
                        Vec3 p = sp.position();
                        for (int i = 0; i < 5; i++) {
                            bolt(sp, floor(sp, round(p, i * Math.PI * 2 / 5, 3.6)), 0.9);
                        }
                        ripple(sp, p, 7);
                        strike(sp, foes(sp, p, 7), 11 + Math.min(16, held / Math.max(1, power(sp))));
                    }
                });
            }
            default -> lasting(sp, "grid", t -> {
                if (t % 4 == 0) {
                    List<LivingEntity> who = foes(sp, sp.position(), 15);
                    if (!who.isEmpty()) {
                        LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                        bolt(sp, floor(sp, e.position()), 1.6);
                        strike(sp, foes(sp, e.position(), 2.5), 7);
                    }
                    bolt(sp, floor(sp, round(sp.position(), sp.getRandom().nextDouble() * 6.28, 5 + 9 * sp.getRandom().nextDouble())), 1.4);
                }
                return t < 80;
            }, () -> { });
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.3, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_SPEED, 0.3, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 3, Operation.ADDITION);
    }

    /** Every wire in the city is live, and you're standing in the middle of them. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            foes(sp, sp.position(), 9).stream().findAny().ifPresent(e -> chain(sp, sp.position().add(0, 1.4, 0), e, 3, 3.4f));
        }
    }

    /** In Bankai a blow with the sword jumps to whoever is near. */
    void struck(ServerPlayer sp, LivingEntity e, float dealt) {
        if (released(sp)) {
            also(sp, t -> {
                if (t == 1) {
                    foes(sp, e.position(), 6).stream().filter(o -> o != e).limit(3).forEach(o -> {
                        line(sp, middle(e), middle(o), 6, 0.06f);
                        strike(sp, List.of(o), Math.min(6, dealt * 0.3f / Math.max(1, power(sp))));
                    });
                }
                return t < 2;
            });
        }
    }

    /** The flaw: don't get wet. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        float in = amount * (sp.isInWaterOrRain() ? 1.25f : 1);
        if (HELD.containsKey(sp.getUUID()) && s.getEntity() != null) {
            HELD.merge(sp.getUUID(), in * 0.5f, Float::sum);
            return in * 0.5f;
        }
        return in;
    }

    @Override
    void forget() {
        HELD.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        HELD.remove(sp.getUUID());
        super.onRemoved(sp);
    }
}
