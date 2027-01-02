package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Conjured;
import com.ssbleach.zanpakuto.Arts;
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

/**
 * Sacred. Everything falls towards something. Now it's you.
 * It was the Weighmaster until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class Singularity extends Calling {
    private record Tied(LivingEntity to, long until) {
    }

    private static final Map<UUID, Tied> BALANCE = new HashMap<>();

    Singularity() {
        super("weighmaster", Rank.SACRED, 1, 0x9C7BFF, "court_of_even_hands", new String[] {"weigh", "put_it_down", "even_hands", "take_the_measure", "the_last_weight"}, new int[] {18, 15, 30, 45, 135}, new int[] {70, 90, 300, 320, 2400});
    }

    /** Drags them that way. Those too heavy to lift only slide. */
    private static void pull(List<LivingEntity> who, Vec3 to, double hard) {
        who.forEach(e -> {
            Vec3 d = to.subtract(e.position());
            if (e.isAlive() && d.length() > 1.2) {
                Arts.shove(e, d.normalize().scale(Captains.strong(e) ? hard * 0.35 : hard).add(0, 0.06, 0));
            }
        });
    }

    private void hole(ServerPlayer sp, Vec3 at, int life, double size) {
        show(sp, HOLE, Conjured.SPIN, at, life, size);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> { // the more there is of them, the more it costs them
                LivingEntity e = Arts.target(sp, 18);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                hole(sp, e.position(), 26, Math.max(0.8, e.getBbWidth()));
                sound(sp, e.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 0.5f);
                strike(sp, List.of(e), 8 + Math.min(10, e.getHealth() * 0.05f / Math.max(1, power(sp))));
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 9)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 p = sp.position();
                ripple(sp, p, 5);
                sound(sp, p, SoundEvents.ANVIL_LAND, 1, 0.6f);
                List<LivingEntity> who = foes(sp, p, 5);
                strike(sp, who, 9);
                who.forEach(e -> {
                    give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 3);
                    Arts.shove(e, new Vec3(0, -0.4, 0));
                });
            }
            case 2 -> {
                LivingEntity e = Arts.target(sp, 20);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                BALANCE.put(sp.getUUID(), new Tied(e, sp.level().getGameTime() + 140));
                line(sp, sp.position().add(0, 1.2, 0), middle(e), 12, 0.12f);
                sound(sp, mid, SoundEvents.BEACON_POWER_SELECT, 1.6f, 0.5f);
                lasting(sp, "balance", t -> {
                    if (t % 14 == 0 && e.isAlive()) {
                        line(sp, sp.position().add(0, 1.2, 0), middle(e), 14, 0.05f);
                    }
                    return t < 140 && e.isAlive() && e.level() == sp.level();
                }, () -> BALANCE.remove(sp.getUUID()));
            }
            case 3 -> {
                List<LivingEntity> who = foes(sp, mid, 11);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                ripple(sp, mid, 11);
                Vec3 in = mid.add(Arts.flat(sp.getLookAngle()).scale(3.4));
                hole(sp, in, 44, 1.7);
                sound(sp, mid, SoundEvents.PORTAL_TRIGGER, 1, 0.5f);
                also(sp, t -> {
                    if (t % 3 == 0) {
                        pull(who, in, 0.34);
                    }
                    return t < 24;
                });
                for (LivingEntity e : who) {
                    if (e.getMaxHealth() > sp.getMaxHealth()) {
                        strike(sp, List.of(e), 18);
                    } else {
                        strike(sp, List.of(e), 10);
                        Captains.bind(sp, e, 50);
                    }
                }
            }
            default -> {
                List<LivingEntity> all = foes(sp, mid, 16);
                LivingEntity most = all.stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
                if (most == null) {
                    nobody(sp);
                    return false;
                }
                Vec3 p = floor(sp, most.position());
                mark(sp, p, 36, 6);
                hole(sp, p, 50, 4);
                sound(sp, p, SoundEvents.PORTAL_TRIGGER, 1.4f, 0.4f);
                Captains.bind(sp, most, 40);
                lasting(sp, "last", t -> {
                    if (t % 3 == 0 && t < 33) {
                        pull(foes(sp, p, 15), p, 0.4);
                    }
                    if (t == 35) {
                        ripple(sp, p, 14);
                        sound(sp, p, SoundEvents.ANVIL_LAND, 2, 0.4f);
                        sound(sp, p, Sounds.BLAST.get(), 2, Sounds.near(0.5f));
                        strike(sp, List.of(most), 58);
                        strike(sp, foes(sp, p, 13).stream().filter(e -> e != most).toList(), 26);
                    }
                    return t < 36;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 10, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 0.6, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 7, Operation.ADDITION);
    }

    /** Whoever has the most left falls in first. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            foes(sp, sp.position(), 12).stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).ifPresent(e -> {
                hole(sp, e.position(), 18, Math.max(0.7, e.getBbWidth() * 0.8));
                strike(sp, List.of(e), 6);
                give(e, MobEffects.MOVEMENT_SLOWDOWN, 25, 2);
            });
        }
    }

    /** The flaw: there's not much left to pull on in somebody who's nearly gone. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return e.getHealth() < e.getMaxHealth() * 0.25f && !released(sp) ? amount * 0.75f : amount;
    }

    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        float in = amount * (released(sp) ? 0.8f : 1);
        Tied t = BALANCE.get(sp.getUUID());
        if (t != null && s.getEntity() != null && t.to.isAlive() && t.until > sp.level().getGameTime()) {
            float half = in / 2;
            also(sp, k -> {
                if (k == 1) {
                    strike(sp, List.of(t.to), Math.min(12, half / Math.max(1, power(sp)) + 2));
                }
                return k < 2;
            });
            return half;
        }
        return in;
    }

    @Override
    void forget() {
        BALANCE.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        BALANCE.remove(sp.getUUID());
    }
}
