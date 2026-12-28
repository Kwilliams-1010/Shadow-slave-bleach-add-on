package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Dormant. Somebody has to do the lamps. */
final class Lamplighter extends Calling {
    private static final Map<UUID, List<Conjured>> LAMPS = new HashMap<>();

    Lamplighter() {
        super("lamplighter", Rank.SLEEPER, 15, 0xFFC65A, "lane_of_a_thousand_lamps", new String[] {"set_a_lamp", "follow_the_light", "warm_circle", "spilled_oil", "every_lamp_lit"}, new int[] {15, 10, 30, 35, 120}, new int[] {60, 60, 400, 260, 2400});
    }

    private void lamp(ServerPlayer sp, Vec3 at, int life) {
        Conjured c = rise(sp, LANTERN, at, life, 1);
        List<Conjured> mine = LAMPS.computeIfAbsent(sp.getUUID(), k -> new ArrayList<>());
        mine.removeIf(l -> l.isRemoved() || l.level() != sp.level());
        mine.add(c);
        also(sp, t -> {
            if (t % 10 == 5) {
                strike(sp, foes(sp, at, 3.2), 1.3f);
                dust(sp, at.add(0, 1.5, 0), 5, 0.4, 2.2f);
            }
            return t < life - 6 && !c.isRemoved();
        });
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        switch (slot) {
            case 0 -> {
                Vec3 p = Arts.aim(sp, 18);
                lamp(sp, p, 140);
                ripple(sp, p, 3.2);
                sound(sp, p, SoundEvents.LANTERN_PLACE, 1.4f, 0.8f);
                strike(sp, foes(sp, p, 3.2), 6.5f);
            }
            case 1 -> {
                List<Conjured> mine = LAMPS.getOrDefault(sp.getUUID(), List.of()).stream().filter(l -> !l.isRemoved() && l.level() == sp.level() && l.distanceTo(sp) < 40 && l.distanceTo(sp) > 1.5).toList();
                Vec3 look = sp.getLookAngle();
                Conjured to = mine.stream().max(java.util.Comparator.comparingDouble(l -> l.position().add(0, 1, 0).subtract(sp.getEyePosition()).normalize().dot(look))).orElse(null);
                if (to == null) {
                    say(sp, "ability.ssbleach.follow_the_light.none");
                    return false;
                }
                Vec3 was = sp.position();
                for (int i = 0; i < 8; i++) {
                    Vec3 p = floor(sp, round(to.position(), i * Math.PI / 4, 1.1));
                    if (sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(was)))) {
                        line(sp, was.add(0, 1, 0), p.add(0, 1, 0), 8, 0.12f);
                        sp.stopRiding();
                        sp.teleportTo(p.x, p.y, p.z);
                        sp.resetFallDistance();
                        sp.heal(2);
                        sound(sp, p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 1.5f);
                        return true;
                    }
                }
                say(sp, "ability.ssbleach.flash_step.blocked");
                return false;
            }
            case 2 -> {
                Vec3 p = sp.position();
                mark(sp, p, 140, 5);
                rise(sp, LANTERN, floor(sp, p.add(Arts.flat(sp.getLookAngle()).scale(1.6))), 140, 1.15);
                sound(sp, p, SoundEvents.CAMPFIRE_CRACKLE, 2, 0.8f);
                lasting(sp, "circle", t -> {
                    if (t % 20 == 10) {
                        for (Player f : sp.level().getEntitiesOfClass(Player.class, sp.getBoundingBox().move(p.subtract(sp.position())).inflate(5), f -> f == sp || !com.ssbleach.combat.Foes.is(sp, f))) {
                            f.heal(1.5f);
                        }
                        foes(sp, p, 5).forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                        sp.serverLevel().sendParticles(Spark.flame(1.4f), p.x, p.y + 0.3, p.z, 14, 2.4, 0.2, 2.4, 0.01);
                    }
                    return t < 140;
                }, () -> { });
            }
            case 3 -> {
                List<LivingEntity> who = Arts.front(sp, 9, 40);
                Vec3 f = Arts.flat(sp.getLookAngle());
                for (int i = 1; i <= 4; i++) {
                    for (int side = -1; side <= 1; side++) {
                        Vec3 p = floor(sp, sp.position().add(f.yRot(side * 0.45f).scale(i * 2.1)));
                        Conjured.make(sp.serverLevel(), Conjured.Kind.FLAMES, p, sp.getYRot() + side * 25, null, 60 + i * 4, 1.3f, null).painted(color, 0xFFFFFF, 1.6f);
                    }
                }
                sound(sp, sp.position(), Sounds.FIRE.get(), 1.3f, Sounds.near(0.7f));
                strike(sp, who, 12);
                who.forEach(e -> e.setSecondsOnFire(6));
            }
            default -> {
                Vec3 mid = sp.position();
                lasting(sp, "all", t -> {
                    if (t % 8 == 0 && t < 32) {
                        int k = t / 8, n = 5 + 3 * k;
                        double r = 4 + 3.2 * k;
                        for (int i = 0; i < n; i++) {
                            Vec3 p = floor(sp, round(mid, i * Math.PI * 2 / n + k, r));
                            rise(sp, LANTERN, p, 76 - t, 1 + 0.1 * k);
                        }
                        ripple(sp, mid, r + 1.6);
                        sound(sp, mid, SoundEvents.LANTERN_PLACE, 2, 0.6f + 0.15f * k);
                        strike(sp, foes(sp, mid, r + 1.6), 9);
                    }
                    if (t == 60) {
                        ripple(sp, mid, 15);
                        dust(sp, mid.add(0, 1.5, 0), 160, 7, 3);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(1.2f));
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 16);
                        who.forEach(e -> e.setSecondsOnFire(6));
                    }
                    return t < 61;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.2, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 3, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION);
    }

    /** The street comes with you: a lamp lights wherever you've been, and each one throws a spark at somebody. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 40 == 2 && LAMPS.getOrDefault(sp.getUUID(), List.of()).stream().filter(l -> !l.isRemoved()).noneMatch(l -> l.distanceTo(sp) < 3)) {
            lamp(sp, floor(sp, sp.position().subtract(Arts.flat(sp.getLookAngle()).scale(1.4))), 200);
        }
        if (ticks % 20 == 10) {
            LAMPS.getOrDefault(sp.getUUID(), List.of()).stream().filter(l -> !l.isRemoved() && l.level() == sp.level()).limit(6).forEach(l -> foes(sp, l.position(), 9).stream().findFirst().ifPresent(e -> {
                line(sp, l.position().add(0, 1.4, 0), middle(e), 6, 0.1f);
                strike(sp, List.of(e), 3.2f);
                e.setSecondsOnFire(3);
            }));
        }
    }

    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return amount * (e.isOnFire() ? 1.1f : 1) * (dark(sp) && !released(sp) ? 0.75f : 1);
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        LAMPS.remove(sp.getUUID());
    }
}
