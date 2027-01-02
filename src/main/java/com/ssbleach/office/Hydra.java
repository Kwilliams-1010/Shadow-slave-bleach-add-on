package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Ascended. Cut one off, and see what happens. */
final class Hydra extends Calling {
    /** Until when a blow grows them another head. */
    private static final Map<UUID, Long> GROWING = new HashMap<>();

    Hydra() {
        super("hydra", Rank.ASCENDED, 5, 0x4FE093, "swamp_that_breathes", new String[] {"spit", "shed_skin", "two_grow_back", "every_head_bites", "nine_heads"}, new int[] {16, 14, 28, 35, 125}, new int[] {50, 90, 320, 260, 2400});
    }

    private void head(ServerPlayer sp, Vec3 at, int life, double size) {
        rise(sp, SERPENTS, floor(sp, at), life, size);
    }

    /** What it spat goes on eating at whatever's standing in it. */
    private void pool(ServerPlayer sp, Vec3 at, double r, int life, float damage) {
        mark(sp, at, life, r);
        also(sp, t -> {
            if (t % 10 == 9) {
                strike(sp, foes(sp, at, r), damage);
                dust(sp, at.add(0, 0.3, 0), 10, r * 0.5, 2);
            }
            return t < life - 4;
        });
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                Vec3 p = Arts.aim(sp, 20);
                line(sp, sp.getEyePosition().add(0, -0.3, 0), p.add(0, 0.5, 0), 6, 0.16f);
                sound(sp, mid, SoundEvents.LLAMA_SPIT, 1.6f, 0.6f);
                sound(sp, p, SoundEvents.LAVA_EXTINGUISH, 0.9f, 1.3f);
                dust(sp, p.add(0, 0.6, 0), 36, 1.1, 2.4f);
                strike(sp, foes(sp, p, 2.7), 10);
                pool(sp, p, 2.7, 80, 1.1f);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 12)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                for (var bad : sp.getActiveEffects().stream().map(net.minecraft.world.effect.MobEffectInstance::getEffect).filter(x -> !x.isBeneficial()).toList()) {
                    sp.removeEffect(bad);
                }
                head(sp, mid, 26, 0.9);
                sound(sp, mid, SoundEvents.SPIDER_AMBIENT, 1.4f, 0.5f);
                also(sp, t -> {
                    if (t == 14) {
                        ripple(sp, mid, 3.6);
                        sound(sp, mid, SoundEvents.LAVA_EXTINGUISH, 1.2f, 0.9f);
                        strike(sp, foes(sp, mid, 3.6), 9);
                        pool(sp, mid, 3, 60, 1.1f);
                    }
                    return t < 15;
                });
            }
            case 2 -> {
                GROWING.put(sp.getUUID(), sp.level().getGameTime() + 160);
                mark(sp, mid, 40, 2);
                sound(sp, mid, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.7f);
                lasting(sp, "growing", t -> {
                    if (t % 20 == 10) {
                        sp.heal(1);
                        dust(sp, sp.position().add(0, 1, 0), 8, 0.5, 1.8f);
                    }
                    return t < 160;
                }, () -> GROWING.remove(sp.getUUID()));
            }
            case 3 -> {
                if (foes(sp, mid, 14).isEmpty()) {
                    nobody(sp);
                    return false;
                }
                also(sp, t -> {
                    if (t % 3 == 0) {
                        List<LivingEntity> who = Arts.nearest(sp, 14, 4);
                        if (!who.isEmpty()) {
                            LivingEntity e = who.get(t / 3 % who.size());
                            head(sp, e.position().add(Arts.flat(mid.subtract(e.position())).scale(1.2)), 20, Math.max(0.6, e.getBbWidth() * 0.8));
                            sound(sp, e.position(), SoundEvents.PHANTOM_BITE, 1.4f, 0.7f);
                            strike(sp, List.of(e), 6);
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                        }
                    }
                    return t < 24;
                });
            }
            default -> {
                sound(sp, mid, SoundEvents.ENDER_DRAGON_GROWL, 2, 0.7f);
                for (int i = 0; i < 9; i++) {
                    facing(sp, SERPENTS, i == 0 ? mid.add(Arts.flat(sp.getLookAngle()).scale(4.5)) : round(mid, i * Math.PI / 4, 8), i == 0 ? sp.getYRot() : 45 * i - 90, 82, i == 0 ? 2.4 : 1.7);
                }
                mark(sp, mid, 80, 13);
                lasting(sp, "nine", t -> {
                    if (t % 9 == 4 && t < 45) {
                        List<LivingEntity> who = foes(sp, mid, 13.5);
                        sound(sp, mid, SoundEvents.PHANTOM_BITE, 2, 0.6f + 0.01f * t);
                        who.stream().limit(9).forEach(e -> line(sp, round(mid, sp.getRandom().nextInt(8) * Math.PI / 4, 8).add(0, 3.4, 0), middle(e), 5, 0.1f));
                        strike(sp, who, 6);
                    }
                    if (t == 58) {
                        ripple(sp, mid, 14);
                        dust(sp, mid.add(0, 1, 0), 170, 7, 3);
                        sound(sp, mid, Sounds.BLAST.get(), 1.5f, Sounds.near(0.9f));
                        sound(sp, mid, SoundEvents.LAVA_EXTINGUISH, 2, 0.6f);
                        strike(sp, foes(sp, mid, 14), 22);
                        pool(sp, mid, 11, 80, 1.2f);
                    }
                    return t < 59;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MAX_HEALTH, 20, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION);
    }

    /** One of them is always hungry, and you're always getting better. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 14 == 7) {
            List<LivingEntity> who = Arts.nearest(sp, 11, 3);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                head(sp, e.position().add(Arts.flat(sp.position().subtract(e.position())).scale(1.2)), 20, Math.max(0.7, e.getBbWidth() * 0.8));
                sound(sp, e.position(), SoundEvents.PHANTOM_BITE, 1.2f, 0.8f);
                strike(sp, List.of(e), 6.6f);
            }
        }
        if (ticks % 40 == 0) {
            sp.heal(2);
        }
    }

    /** The flaw is as old as the story: you burn the stumps. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        if (GROWING.getOrDefault(sp.getUUID(), 0L) > sp.level().getGameTime() && s.getEntity() instanceof LivingEntity e && e != sp) {
            also(sp, t -> {
                if (t == 1 && e.isAlive()) {
                    head(sp, e.position().add(Arts.flat(sp.position().subtract(e.position())).scale(1.1)), 20, Math.max(0.7, e.getBbWidth() * 0.8));
                    sound(sp, e.position(), SoundEvents.PHANTOM_BITE, 1.4f, 0.9f);
                    strike(sp, List.of(e), 6);
                    sp.heal(1.5f);
                }
                return t < 2;
            });
            amount *= 0.8f;
        }
        return s.is(DamageTypeTags.IS_FIRE) ? amount * 1.5f : amount;
    }

    @Override
    void forget() {
        GROWING.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        GROWING.remove(sp.getUUID());
    }
}
