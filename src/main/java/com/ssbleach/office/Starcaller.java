package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.Foes;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Dormant. Knows every star by name, and they come when they're called.
 * It was the Lamplighter until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class Starcaller extends Calling {
    private static final Map<UUID, List<Conjured>> STARS = new HashMap<>();
    private static final int LANDS = Conjured.LANDS;

    Starcaller() {
        super("lamplighter", Rank.SLEEPER, 15, 0xFFC65A, "lane_of_a_thousand_lamps", new String[] {"set_a_lamp", "follow_the_light", "warm_circle", "spilled_oil", "every_lamp_lit"}, new int[] {15, 10, 30, 35, 120}, new int[] {60, 60, 400, 260, 2400});
    }

    private Conjured fall(ServerPlayer sp, Vec3 at, int life, double size) {
        return show(sp, STAR, Conjured.LAND, at, life + LANDS, size);
    }

    /** One comes down, hits as it lands, and burns where it lies. */
    private void call(ServerPlayer sp, Vec3 at, int life, float hit) {
        Conjured c = fall(sp, at, life, 1);
        List<Conjured> mine = STARS.computeIfAbsent(sp.getUUID(), k -> new ArrayList<>());
        mine.removeIf(l -> l.isRemoved() || l.level() != sp.level());
        mine.add(c);
        sound(sp, at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2f, 0.6f);
        also(sp, t -> {
            if (t == LANDS) {
                ripple(sp, at, 3.2);
                sound(sp, at, Sounds.BLAST.get(), 0.8f, Sounds.near(1.5f));
                strike(sp, foes(sp, at, 3.2), hit);
            } else if (t > LANDS && t % 10 == 5) {
                strike(sp, foes(sp, at, 3.2), 1.3f);
                dust(sp, at.add(0, 1, 0), 5, 0.5, 2.2f);
            }
            return t < life + LANDS - 6 && !c.isRemoved();
        });
    }

    private static List<Conjured> lying(ServerPlayer sp) {
        return STARS.getOrDefault(sp.getUUID(), List.of()).stream().filter(l -> !l.isRemoved() && l.level() == sp.level()).toList();
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        switch (slot) {
            case 0 -> call(sp, Arts.aim(sp, 18), 140, 6.5f);
            case 1 -> {
                Vec3 look = sp.getLookAngle();
                Conjured to = lying(sp).stream().filter(l -> l.distanceTo(sp) < 40 && l.distanceTo(sp) > 1.5).max(Comparator.comparingDouble(l -> l.position().add(0, 1, 0).subtract(sp.getEyePosition()).normalize().dot(look))).orElse(null);
                if (to == null) {
                    say(sp, "ability.ssbleach.follow_the_light.none");
                    return false;
                }
                Vec3 was = sp.position();
                for (int i = 0; i < 8; i++) {
                    Vec3 p = floor(sp, round(to.position(), i * Math.PI / 4, 1.5));
                    if (sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(was)))) {
                        Conjured.streak(sp.serverLevel(), was, p, color, 0xFFFFFF);
                        sp.stopRiding();
                        sp.teleportTo(p.x, p.y, p.z);
                        sp.resetFallDistance();
                        sp.heal(2);
                        dust(sp, p.add(0, 1, 0), 30, 0.6, 2);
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
                fall(sp, floor(sp, p.add(Arts.flat(sp.getLookAngle()).scale(1.8))), 128, 0.7);
                sound(sp, p, SoundEvents.CAMPFIRE_CRACKLE, 2, 0.8f);
                lasting(sp, "circle", t -> {
                    if (t % 20 == 10) {
                        for (Player f : sp.level().getEntitiesOfClass(Player.class, sp.getBoundingBox().move(p.subtract(sp.position())).inflate(5), f -> f == sp || !Foes.is(sp, f))) {
                            f.heal(1.5f);
                        }
                        foes(sp, p, 5).forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                        sp.serverLevel().sendParticles(Spark.flame(1.4f), p.x, p.y + 0.3, p.z, 14, 2.4, 0.2, 2.4, 0.01);
                    }
                    return t < 140;
                }, () -> { });
            }
            case 3 -> { // one comes in low, and what it drags behind it stays alight
                List<LivingEntity> who = Arts.front(sp, 9, 40);
                Vec3 f = Arts.flat(sp.getLookAngle()), from = sp.position();
                float yaw = sp.getYRot();
                Conjured c = Conjured.make(sp.serverLevel(), Conjured.Kind.ART, from.add(f.scale(1.4)).add(0, 0.5, 0), yaw, null, 16, 0.8f, null).art(STAR, Conjured.SPIN, color, 0xFFFFFF);
                lasting(sp, "tail", t -> {
                    if (t < 9) {
                        c.setPos(from.add(f.scale(1.4 + t * 0.95)).add(0, 0.5, 0));
                        dust(sp, c.position().add(0, 0.6, 0), 8, 0.5, 2.4f);
                    }
                    if (t % 2 == 1 && t < 9) {
                        for (int side = -1; side <= 1; side++) {
                            Vec3 p = floor(sp, from.add(f.yRot(side * 0.45f).scale((t / 2 + 1) * 2.1)));
                            Conjured.make(sp.serverLevel(), Conjured.Kind.FLAMES, p, yaw + side * 25, null, 60 + t * 2, 1.3f, null).painted(color, 0xFFFFFF, 1.6f);
                        }
                    }
                    return t < 10;
                }, () -> { });
                sound(sp, from, Sounds.FIRE.get(), 1.3f, Sounds.near(0.7f));
                strike(sp, who, 12);
                who.forEach(e -> e.setSecondsOnFire(6));
            }
            default -> { // four rings of them, and then the one they were all in front of
                Vec3 mid = sp.position();
                sound(sp, mid, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, 0.5f);
                lasting(sp, "all", t -> {
                    if (t % 8 == 0 && t < 32) {
                        int k = t / 8, n = 5 + 3 * k;
                        double r = 4 + 3.2 * k;
                        for (int i = 0; i < n; i++) {
                            fall(sp, floor(sp, round(mid, i * Math.PI * 2 / n + k, r)), 66 - t, 0.8 + 0.1 * k);
                        }
                    }
                    if (t >= LANDS && (t - LANDS) % 8 == 0 && t < LANDS + 32) {
                        int k = (t - LANDS) / 8;
                        double r = 5.6 + 3.2 * k;
                        ripple(sp, mid, r);
                        sound(sp, mid, Sounds.BLAST.get(), 1, Sounds.near(1.5f - 0.1f * k));
                        strike(sp, foes(sp, mid, r), 9);
                    }
                    if (t == 60 - LANDS) {
                        fall(sp, floor(sp, mid.add(Arts.flat(sp.getLookAngle()).scale(6))), 50, 3.4);
                    }
                    if (t == 60) {
                        ripple(sp, mid, 15);
                        dust(sp, mid.add(0, 1.5, 0), 160, 7, 3);
                        sound(sp, mid, Sounds.BLAST.get(), 1.8f, Sounds.near(0.8f));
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

    /** They don't wait to be called any more: one comes down every two seconds, and each that's lying there throws a spark at somebody. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 40 == 2) {
            List<LivingEntity> near = foes(sp, sp.position(), 20).stream().filter(e -> lying(sp).stream().noneMatch(l -> l.distanceTo(e) < 3)).toList();
            if (!near.isEmpty()) {
                call(sp, floor(sp, near.get(sp.getRandom().nextInt(near.size())).position()), 160, 3.5f);
            } else if (lying(sp).stream().noneMatch(l -> l.distanceTo(sp) < 4)) {
                call(sp, floor(sp, round(sp.position(), sp.getRandom().nextDouble() * Math.PI * 2, 5)), 160, 3.5f);
            }
        }
        if (ticks % 20 == 10) {
            lying(sp).stream().filter(l -> l.tickCount > LANDS).limit(6).forEach(l -> foes(sp, l.position(), 9).stream().findFirst().ifPresent(e -> {
                line(sp, l.position().add(0, 0.8, 0), middle(e), 6, 0.1f);
                strike(sp, List.of(e), 2.6f);
                e.setSecondsOnFire(3);
            }));
        }
    }

    /** Whether something is over their head. Asked of the land, not of the light, since some worlds have no daylight at all. */
    private static boolean covered(ServerPlayer sp) {
        return sp.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getBlockX(), sp.getBlockZ()) > sp.getEyeY();
    }

    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return amount * (e.isOnFire() ? 1.1f : 1) * (covered(sp) && !released(sp) ? 0.85f : 1);
    }

    @Override
    void forget() {
        STARS.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        STARS.remove(sp.getUUID());
    }
}
