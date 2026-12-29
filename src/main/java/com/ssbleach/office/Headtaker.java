package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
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

/**
 * Awakened. Lets go of the rope, and leaves the rest to gravity.
 * It was the Kite Runner until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class Headtaker extends Calling {
    Headtaker() {
        super("kite_runner", Rank.AWAKENED, 8, 0xE2505A, "a_hundred_strings", new String[] {"razor_line", "catch_the_wind", "reel_in", "tailspin", "high_wind"}, new int[] {14, 12, 22, 35, 125}, new int[] {45, 90, 140, 240, 2400});
    }

    /** One comes down, and it's down already by the time anybody looks up. */
    private void drop(ServerPlayer sp, Vec3 at, int life, double size) {
        show(sp, BLADE, Conjured.DROP, floor(sp, at), life + Conjured.DROPS, size);
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        switch (slot) {
            case 0 -> {
                SlashWaves.launch(new SlashWave(sp, new SlashWave.Shape(2.4, 26, 2.6, 0.35), 8 * power(sp), color, 0xFFFFFF, e -> { }));
                sound(sp, sp.position(), SoundEvents.TRIDENT_THROW, 1.2f, 0.7f);
            }
            case 1 -> {
                Vec3 f = Arts.flat(sp.getLookAngle());
                Conjured k = Conjured.make(sp.serverLevel(), Conjured.Kind.ART, sp.position().add(0, 2.6, 0), sp.getYRot(), null, 60, 0.9f, null).art(BLADE, Conjured.RISE, color, 0xFFFFFF);
                sp.setDeltaMovement(f.x * 1.15, 1.15, f.z * 1.15);
                sp.hurtMarked = true;
                give(sp, MobEffects.SLOW_FALLING, 70, 0);
                sound(sp, sp.position(), SoundEvents.CHAIN_BREAK, 2, 0.7f);
                lasting(sp, "rope", t -> {
                    k.setPos(sp.position().add(0, 2.4, 0));
                    return t < 58 && !(t > 12 && sp.onGround());
                }, k::finish);
            }
            case 2 -> {
                LivingEntity e = Arts.target(sp, 22);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                line(sp, sp.getEyePosition().add(0, -0.4, 0), middle(e), 8, 0.08f);
                sound(sp, e.position(), SoundEvents.CHAIN_PLACE, 2, 0.6f);
                strike(sp, List.of(e), 9);
                Vec3 to = sp.position().add(Arts.flat(sp.getLookAngle()).scale(1.8)).subtract(e.position());
                Arts.shove(e, new Vec3(to.x * 0.2, 0.32 + Math.max(0, to.y * 0.12), to.z * 0.2));
                give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
                also(sp, t -> { // and there's a place kept for them where they land
                    if (t == 6) {
                        drop(sp, e.position(), 18, 0.8);
                    }
                    if (t == 6 + Conjured.DROPS && e.isAlive()) {
                        sound(sp, e.position(), Sounds.SLASH_HEAVY.get(), 1, Sounds.near(0.8f));
                    }
                    return t < 7 + Conjured.DROPS;
                });
            }
            case 3 -> {
                // On foot, looking a little down should still send it along the ground and not into it.
                Vec3 look = sp.getLookAngle(), way = sp.onGround() && look.y < 0 && look.y > -0.5 ? Arts.flat(look) : look;
                Vec3[] at = {sp.getEyePosition().add(0, -0.4, 0)};
                Conjured k = show(sp, BLADE, Conjured.FLAT, at[0], 60, 1);
                Map<UUID, Integer> met = new HashMap<>();
                also(sp, t -> {
                    Vec3 home = sp.getEyePosition().add(0, -0.4, 0).subtract(at[0]);
                    boolean back = t > 18;
                    if (back && home.length() < 1.5 || t > 54) {
                        k.finish();
                        return false;
                    }
                    Vec3 step = back ? home.normalize().scale(1.25) : way.scale(1 - 0.045 * t).add(way.cross(new Vec3(0, 1, 0)).scale(0.5 * Math.sin(t * 0.55)));
                    if (sp.level().getBlockState(net.minecraft.core.BlockPos.containing(at[0].add(step))).getCollisionShape(sp.level(), net.minecraft.core.BlockPos.containing(at[0].add(step))).isEmpty() || back) {
                        at[0] = at[0].add(step);
                    }
                    k.setPos(at[0]);
                    List<LivingEntity> hit = foes(sp, at[0].add(0, -0.8, 0), 2.8).stream().filter(e -> t - met.getOrDefault(e.getUUID(), -9) >= 7).toList();
                    hit.forEach(e -> met.put(e.getUUID(), t));
                    strike(sp, hit, 4.6f);
                    if (t % 5 == 0) {
                        sound(sp, at[0], Sounds.SLASH.get(), 0.7f, Sounds.near(1.7f));
                    }
                    return true;
                });
            }
            default -> {
                Vec3 mid = sp.position();
                List<LivingEntity> who = foes(sp, mid, 13);
                mark(sp, mid, 50, 13);
                sound(sp, mid, SoundEvents.CHAIN_BREAK, 2, 0.5f);
                lasting(sp, "heads", t -> {
                    if (t % 6 == 0 && t < 30) {
                        who.stream().filter(LivingEntity::isAlive).limit(10).forEach(e -> line(sp, middle(e), middle(e).add(0, 14, 0), 7, 0.06f)); // hauled up by it
                    }
                    if (t < 26) {
                        who.forEach(e -> {
                            if (e.isAlive() && t % 2 == 0) {
                                Arts.shove(e, new Vec3(0, t < 14 ? 0.24 : 0.12, 0));
                                e.resetFallDistance();
                            }
                        });
                        if (t % 8 == 4) {
                            strike(sp, who, 4);
                        }
                    }
                    if (t == 36) {
                        who.forEach(e -> Arts.shove(e, new Vec3(0, -2.2, 0)));
                    }
                    if (t == 44 - Conjured.DROPS) {
                        who.stream().filter(LivingEntity::isAlive).limit(10).forEach(e -> drop(sp, e.position(), 34, 1.5));
                        for (int i = 0; i < 8; i++) {
                            drop(sp, round(mid, i * Math.PI / 4, 9), 30, 1.9);
                        }
                    }
                    if (t == 44) {
                        ripple(sp, mid, 13);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(0.9f));
                        sound(sp, mid, SoundEvents.ANVIL_LAND, 1.6f, 0.5f);
                        who.forEach(e -> dust(sp, e.position(), 16, 0.8, 2.4f));
                        strike(sp, who, 27);
                    }
                    return t < 45;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.35, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_SPEED, 0.25, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 3, Operation.ADDITION);
    }

    /** The hall is full of them, and none of the ropes are new. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 8 == 4) {
            List<LivingEntity> who = foes(sp, sp.position(), 11);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                drop(sp, e.position(), 14, 0.75);
                also(sp, t -> {
                    if (t == Conjured.DROPS) {
                        sound(sp, e.position(), Sounds.SLASH.get(), 0.8f, Sounds.near(0.7f));
                        strike(sp, List.of(e), 2.2f);
                    }
                    return t < Conjured.DROPS + 1;
                });
            }
        }
        if (ticks % 40 == 1) {
            give(sp, MobEffects.JUMP, 60, 2);
        }
    }

    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return amount * (!sp.onGround() ? 1.2f : 1) * (e.getHealth() < e.getMaxHealth() * 0.2f ? 1.2f : 1);
    }

    /** The flaw: their own neck is out as well. But they don't mind a fall. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        return s.is(DamageTypeTags.IS_FALL) ? 0 : s.getEntity() instanceof LivingEntity ? amount * 1.15f : amount;
    }
}
