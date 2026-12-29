package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Divine. Everybody's had this one. Nobody's ever managed to say what it was. */
final class NightTerror extends Calling {
    NightTerror() {
        super("night_terror", Rank.DIVINE, 2, 0x8088FF, "one_that_doesnt_sleep", new String[] {"something_moved", "behind_the_door", "cant_wake_up", "every_eye_open_now", "worst_night"}, new int[] {20, 18, 35, 55, 140}, new int[] {60, 80, 320, 340, 2400});
    }

    /** Out of the dark behind them, and it closes. */
    private void claw(ServerPlayer sp, LivingEntity e, int life, double size) {
        Vec3 back = Arts.flat(e.getLookAngle()).scale(-1.3 - 0.4 * e.getBbWidth());
        Conjured.make(sp.serverLevel(), Conjured.Kind.ART, floor(sp, e.position().add(back)), e.getYRot() + 180, null, life, (float) Math.max(size, e.getBbWidth() * size), null).art(CLAW, Conjured.RISE, color, 0xFFFFFF);
    }

    private static void frighten(List<LivingEntity> who, int ticks) {
        who.forEach(e -> {
            give(e, MobEffects.BLINDNESS, ticks, 0);
            give(e, MobEffects.DARKNESS, ticks + 20, 0);
            if (e instanceof Mob m && !Captains.strong(m)) {
                m.setTarget(null);
                m.getNavigation().stop();
            }
        });
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                LivingEntity e = Arts.target(sp, 24);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                claw(sp, e, 26, 1);
                sound(sp, e.position(), Sounds.SLASH_HEAVY.get(), 1.2f, Sounds.near(0.6f));
                sound(sp, e.position(), SoundEvents.WARDEN_NEARBY_CLOSEST, 1.4f, 0.8f);
                strike(sp, List.of(e), 14);
                frighten(List.of(e), 40);
            }
            case 1 -> {
                LivingEntity e = Arts.target(sp, 24);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                Vec3 back = Arts.flat(e.getLookAngle()).scale(-1.2 - e.getBbWidth());
                for (int i = 0; i < 8; i++) {
                    Vec3 p = floor(sp, e.position().add(back.yRot((float) (i * Math.PI / 4))));
                    if (sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(mid)))) {
                        dust(sp, mid.add(0, 1, 0), 40, 0.5, 2.4f);
                        sp.stopRiding();
                        sp.teleportTo(sp.serverLevel(), p.x, p.y, p.z, (float) Math.toDegrees(Math.atan2(p.x - e.getX(), e.getZ() - p.z)), sp.getXRot());
                        sp.resetFallDistance();
                        give(sp, MobEffects.INVISIBILITY, 40, 0);
                        sound(sp, mid, SoundEvents.WOODEN_DOOR_CLOSE, 1.6f, 0.5f);
                        sound(sp, p, SoundEvents.WOODEN_DOOR_OPEN, 1.6f, 0.5f);
                        strike(sp, List.of(e), 13);
                        return true;
                    }
                }
                say(sp, "ability.ssbleach.flash_step.blocked");
                return false;
            }
            case 2 -> {
                double r = 7;
                mark(sp, mid, 124, r);
                facing(sp, EYE, mid.add(Arts.flat(sp.getLookAngle()).scale(4)), sp.getYRot(), 124, 1.2);
                sound(sp, mid, SoundEvents.WARDEN_HEARTBEAT, 2, 0.7f);
                lasting(sp, "asleep", t -> {
                    if (t % 10 == 2) {
                        List<LivingEntity> who = foes(sp, mid, r);
                        strike(sp, who, 2.8f);
                        who.forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 24, 3));
                        frighten(who, 24);
                    }
                    if (t % 20 == 0) {
                        sound(sp, mid, SoundEvents.WARDEN_HEARTBEAT, 2, 0.7f);
                    }
                    return t < 120;
                }, () -> { });
            }
            case 3 -> { // each of them gets one of their own
                List<LivingEntity> who = Arts.nearest(sp, 16, 6);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                who.forEach(e -> {
                    facing(sp, EYE, e.position().add(Arts.flat(e.getLookAngle()).scale(1.6 + e.getBbWidth())), e.getYRot(), 44, Math.max(0.8, e.getBbWidth()));
                    Captains.bind(sp, e, 34);
                });
                sound(sp, mid, SoundEvents.ENDERMAN_STARE, 1.4f, 0.6f);
                also(sp, t -> {
                    if (t == 30) {
                        who.stream().filter(LivingEntity::isAlive).forEach(e -> {
                            claw(sp, e, 22, 1.1);
                            sound(sp, e.position(), Sounds.SLASH_HEAVY.get(), 1, Sounds.near(0.7f));
                        });
                        strike(sp, who, 29);
                        frighten(who, 60);
                    }
                    return t < 31;
                });
            }
            default -> {
                mark(sp, mid, 74, 15);
                facing(sp, EYE, mid.add(Arts.flat(sp.getLookAngle()).scale(6)), sp.getYRot(), 80, 3.2);
                sound(sp, mid, SoundEvents.WARDEN_ROAR, 1.6f, 0.5f);
                frighten(foes(sp, mid, 15), 80);
                lasting(sp, "worst", t -> {
                    if (t % 9 == 4 && t < 50) {
                        List<LivingEntity> who = foes(sp, mid, 15);
                        who.stream().limit(8).forEach(e -> claw(sp, e, 18, 1));
                        sound(sp, mid, Sounds.SLASH_HEAVY.get(), 1.2f, Sounds.near(0.5f + 0.01f * t));
                        strike(sp, who, 6);
                    }
                    if (t == 62) {
                        for (int i = 0; i < 8; i++) {
                            Conjured.make(sp.serverLevel(), Conjured.Kind.ART, floor(sp, round(mid, i * Math.PI / 4, 11)), 90 + 45 * i, null, 30, 3.2f, null).art(CLAW, Conjured.RISE, color, 0xFFFFFF);
                        }
                        List<LivingEntity> who = foes(sp, mid, 15);
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 1.8f, Sounds.near(0.5f));
                        sound(sp, mid, SoundEvents.WARDEN_SONIC_BOOM, 1.4f, 0.5f);
                        strike(sp, who, 30);
                        who.forEach(e -> Arts.shove(e, Arts.flat(mid.subtract(e.position())).scale(0.8).add(0, 0.4, 0)));
                    }
                    return t < 63;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.3, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 8, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION).modifier(Attributes.ATTACK_SPEED, 0.2, Operation.MULTIPLY_TOTAL);
    }

    /** It's behind one of them. It was behind the last one too. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            List<LivingEntity> who = foes(sp, sp.position(), 14);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                claw(sp, e, 20, 1);
                sound(sp, e.position(), Sounds.SLASH_HEAVY.get(), 0.8f, Sounds.near(0.8f));
                strike(sp, List.of(e), 6.2f);
                give(e, MobEffects.DARKNESS, 60, 0);
            }
        }
    }

    /** The flaw: somebody turned the light on. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && sp.serverLevel().getMaxLocalRawBrightness(sp.blockPosition().above()) >= 14 ? amount * 0.88f : amount;
    }
}
