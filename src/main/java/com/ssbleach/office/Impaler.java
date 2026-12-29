package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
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

/** Dormant. Iron comes up under people. There's nothing more to it than that, and there doesn't need to be. */
final class Impaler extends Calling {
    Impaler() {
        super("impaler", Rank.SLEEPER, 15, 0xD8705A, "field_of_iron", new String[] {"skewer", "up_on_a_spike", "iron_fence", "row_after_row", "forest_of_stakes"}, new int[] {13, 12, 28, 35, 120}, new int[] {50, 90, 300, 250, 2400});
    }

    private void spike(ServerPlayer sp, Vec3 at, int life, double size) {
        rise(sp, SPIKES, floor(sp, at), life, size);
    }

    private static void ring(ServerPlayer sp, Vec3 at, float pitch) {
        sound(sp, at, SoundEvents.ANVIL_LAND, 0.7f, pitch);
        sound(sp, at, Sounds.STONE.get(), 1, Sounds.near(pitch));
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle());
        switch (slot) {
            case 0 -> {
                Vec3 p = Arts.aim(sp, 18);
                spike(sp, p, 30, 0.95);
                ring(sp, p, 1.3f);
                List<LivingEntity> who = foes(sp, p, 2.6);
                strike(sp, who, 9);
                who.forEach(e -> Arts.shove(e, new Vec3(0, 0.45, 0)));
            }
            case 1 -> {
                spike(sp, mid, 24, 1.3);
                ring(sp, mid, 1);
                sp.setDeltaMovement(f.x * 0.9, 1.2, f.z * 0.9);
                sp.hurtMarked = true;
                strike(sp, foes(sp, mid, 3), 6);
                lasting(sp, "jump", t -> {
                    sp.resetFallDistance();
                    if (t > 8 && sp.onGround()) {
                        Vec3 p = sp.position();
                        for (int i = 0; i < 8; i++) {
                            spike(sp, round(p, i * Math.PI / 4, 3), 34, 0.8);
                        }
                        ripple(sp, p, 5);
                        ring(sp, p, 0.8f);
                        List<LivingEntity> who = foes(sp, p, 5);
                        strike(sp, who, 9);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(p)).scale(0.4).add(0, 0.45, 0)));
                        return false;
                    }
                    return t < 80;
                }, () -> { });
            }
            case 2 -> {
                mark(sp, mid, 116, 4.4);
                for (int i = 0; i < 12; i++) {
                    spike(sp, round(mid, i * Math.PI / 6, 3.8), 116, 0.7);
                }
                ring(sp, mid, 0.9f);
                lasting(sp, "fence", t -> {
                    if (t % 10 == 2) { // it's only the fence that hurts, and only from the outside
                        List<LivingEntity> who = foes(sp, mid, 5.4).stream().filter(e -> e.position().distanceTo(mid) > 2.2).toList();
                        strike(sp, who, t == 2 ? 6 : 2.4f);
                        who.forEach(e -> {
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                            Arts.shove(e, Arts.flat(e.position().subtract(mid)).scale(0.35));
                        });
                        if (sp.position().distanceTo(mid) < 3.8) {
                            give(sp, MobEffects.DAMAGE_RESISTANCE, 14, 0);
                        }
                    }
                    return t < 110;
                }, () -> { });
            }
            case 3 -> {
                Set<UUID> met = new HashSet<>();
                also(sp, t -> {
                    if (t % 2 == 0) {
                        double d = 2 + t * 0.9;
                        for (int side = -1; side <= 1; side++) {
                            Vec3 p = floor(sp, mid.add(f.scale(d)).add(f.yRot((float) Math.PI / 2).scale(side * 1.7)));
                            spike(sp, p, 30, 0.72 + 0.02 * t);
                            List<LivingEntity> who = foes(sp, p, 1.9).stream().filter(e -> met.add(e.getUUID())).toList();
                            strike(sp, who, 13);
                            who.forEach(e -> Arts.shove(e, new Vec3(0, 0.6, 0)));
                        }
                        ring(sp, mid.add(f.scale(d)), 0.8f + 0.03f * t);
                    }
                    return t < 16;
                });
            }
            default -> {
                mark(sp, mid, 60, 14);
                lasting(sp, "forest", t -> {
                    if (t % 8 == 0 && t < 40) {
                        int k = t / 8, n = 5 + 3 * k;
                        double r = 3.2 + 2.5 * k;
                        for (int i = 0; i < n; i++) {
                            spike(sp, round(mid, i * Math.PI * 2 / n + k * 0.4, r), 88 - t, 0.95 + 0.1 * k);
                        }
                        ring(sp, mid, 0.6f + 0.1f * k);
                        strike(sp, foes(sp, mid, r + 1.6), 8);
                    }
                    if (t == 56) { // and then one for each of them
                        List<LivingEntity> who = foes(sp, mid, 15);
                        who.stream().limit(12).forEach(e -> spike(sp, e.position(), 34, Math.max(1.5, e.getBbWidth() * 1.4)));
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(0.8f));
                        ring(sp, mid, 0.5f);
                        strike(sp, who, 18);
                        who.forEach(e -> Arts.shove(e, new Vec3(0, 0.8, 0)));
                    }
                    return t < 57;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 9, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 0.5, Operation.ADDITION);
    }

    /** Every second, under two of them. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            Arts.nearest(sp, 13, 2).forEach(e -> {
                spike(sp, e.position(), 24, Math.max(0.8, e.getBbWidth()));
                ring(sp, e.position(), 1.2f);
                strike(sp, List.of(e), 4.4f);
            });
        }
    }

    /** The flaw: iron only comes up so far. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && !e.onGround() && e.getY() - floor(sp, e.position()).y > 2.5 ? amount * 0.75f : amount;
    }
}
