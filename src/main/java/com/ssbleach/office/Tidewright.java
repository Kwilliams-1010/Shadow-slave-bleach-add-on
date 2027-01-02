package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Conjured;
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

/** Supreme. The moon does the pulling; somebody has to tell it when. */
final class Tidewright extends Calling {
    /** Those whose tide is out, so that the next one comes in. */
    private static final Set<UUID> OUT = new HashSet<>();

    Tidewright() {
        super("tidewright", Rank.SUPREME, 2, 0xC4D2FF, "the_second_moon", new String[] {"tide", "moonstep", "two_crescents", "drowned_light", "moonfall"}, new int[] {16, 12, 35, 45, 130}, new int[] {60, 60, 320, 320, 2400});
    }

    private void tide(ServerPlayer sp, Vec3 at, double r, boolean in, float damage) {
        ripple(sp, at, r);
        sound(sp, at, in ? SoundEvents.CONDUIT_ACTIVATE : SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, in ? 0.7f : 0.9f);
        List<LivingEntity> who = foes(sp, at, r);
        strike(sp, who, damage);
        who.forEach(e -> {
            Vec3 way = at.subtract(e.position()).multiply(1, 0, 1);
            Arts.shove(e, in ? way.scale(0.19).add(0, 0.25, 0) : Arts.flat(way).scale(-1.25).add(0, 0.35, 0));
        });
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                boolean push = OUT.remove(sp.getUUID());
                if (!push) {
                    OUT.add(sp.getUUID());
                }
                tide(sp, mid, push ? 7 : 10, !push, push ? 10 : 6.5f);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 13)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                show(sp, MOON, Conjured.SPIN, mid, 24, 0.9);
                also(sp, t -> {
                    if (t == 14) {
                        ripple(sp, mid, 4.5);
                        dust(sp, mid.add(0, 1, 0), 30, 1.2, 2.4f);
                        sound(sp, mid, SoundEvents.AMETHYST_BLOCK_BREAK, 1.6f, 0.7f);
                        strike(sp, foes(sp, mid, 4.5), 9);
                    }
                    return t < 15;
                });
            }
            case 2 -> {
                Conjured[] moons = {show(sp, MOON, Conjured.FLAT, mid, 140, 0.8), show(sp, MOON, Conjured.FLAT, mid, 140, 0.8)};
                sound(sp, mid, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 1.2f);
                lasting(sp, "crescents", t -> {
                    for (int i = 0; i < 2; i++) {
                        moons[i].setPos(round(sp.position(), t * 0.32 + i * Math.PI, 3.3).add(0, 1.1, 0));
                    }
                    if (t % 8 == 4) {
                        strike(sp, foes(sp, sp.position(), 5), 4f);
                    }
                    return t < 130;
                }, () -> {
                    moons[0].finish();
                    moons[1].finish();
                });
            }
            case 3 -> {
                Vec3 p = Arts.aim(sp, 20);
                double r = 4;
                mark(sp, p, 90, r);
                Conjured.make(sp.serverLevel(), Conjured.Kind.BEAM, p.add(0, 26, 0), 0, null, 86, 1.5f, null).painted(color, 0xFFFFFF, 1).point(new Vec3(0, -1, 0), 22.5f);
                sound(sp, p, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.6f);
                also(sp, t -> {
                    if (t % 10 == 6) {
                        List<LivingEntity> who = foes(sp, p, r);
                        strike(sp, who, 3.6f);
                        who.forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
                        dust(sp, p.add(0, 1, 0), 12, 1.6, 2.2f);
                        if (sp.position().distanceTo(p) < r) {
                            sp.heal(2);
                        }
                    }
                    return t < 82;
                });
            }
            default -> {
                Vec3 p = Arts.aim(sp, 24);
                mark(sp, p, 46, 11);
                show(sp, MOON, Conjured.FALL, p, 56, 6.4);
                lasting(sp, "fall", t -> {
                    if (t % 6 == 0 && t < 42) {
                        foes(sp, p, 14).forEach(e -> Arts.shove(e, p.subtract(e.position()).multiply(1, 0, 1).scale(0.09)));
                    }
                    if (t == 46) {
                        ripple(sp, p, 13);
                        dust(sp, p.add(0, 1, 0), 160, 5, 3.4f);
                        sound(sp, p, Sounds.BLAST.get(), 2, Sounds.near(0.4f));
                        sound(sp, p, SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 0.4f);
                        List<LivingEntity> who = foes(sp, p, 11);
                        strike(sp, who, 45);
                        who.forEach(e -> Arts.shove(e, new Vec3(0, 0.8, 0)));
                    }
                    return t < 47;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.25, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION);
    }

    /** A moon of your own. In, and out, and in. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 40 == 20) {
            boolean in = ticks % 80 == 20;
            tide(sp, sp.position(), in ? 11 : 8, in, 6);
            show(sp, MOON, Conjured.SPIN, sp.position().add(0, 3.4, 0), 36, 1.1);
        }
        if (ticks % 40 == 1) {
            give(sp, MobEffects.JUMP, 60, 1);
            give(sp, MobEffects.SLOW_FALLING, 60, 0);
        }
    }

    /** Stronger under its own light. The flaw is the other half of the day. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        if (released(sp) || !sp.level().dimensionType().hasSkyLight() || sp.level().dimensionType().hasFixedTime()) {
            return amount;
        }
        return amount * (sp.level().isNight() ? 1.15f : sp.level().canSeeSky(sp.blockPosition().above()) ? 0.8f : 1);
    }

    @Override
    void forget() {
        OUT.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        OUT.remove(sp.getUUID());
    }
}
