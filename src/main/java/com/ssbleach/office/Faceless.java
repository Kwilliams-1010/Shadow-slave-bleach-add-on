package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Supreme. It's been a lot of people. It didn't ask any of them. */
final class Faceless extends Calling {
    /** Until when somebody's wearing one that's stronger than they are. */
    private static final Map<UUID, Long> WEARING = new HashMap<>();

    Faceless() {
        super("faceless", Rank.SUPREME, 3, 0xF4E9DA, "thousand_faces", new String[] {"take_a_face", "somebody_else", "borrowed_strength", "turn_around", "nobody_left_to_be"}, new int[] {16, 16, 34, 45, 130}, new int[] {55, 110, 360, 300, 2400});
    }

    private void mask(ServerPlayer sp, Vec3 at, float looking, int life, double size) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, looking, null, life, (float) size, null).art(MASK, Conjured.RISE, 0xFFFFFF, 0xFFFFFF);
    }

    /** Whatever good it was doing them, it does you now. */
    private static int steal(ServerPlayer sp, LivingEntity e) {
        int n = 0;
        for (var x : e.getActiveEffects().stream().filter(x -> x.getEffect().isBeneficial()).toList()) {
            e.removeEffect(x.getEffect());
            if (!x.getEffect().isInstantenous()) {
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(x.getEffect(), Math.min(400, x.getDuration()), Math.min(2, x.getAmplifier())));
                n++;
            }
        }
        return n;
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle());
        switch (slot) {
            case 0 -> {
                LivingEntity e = Arts.target(sp, 20);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                mask(sp, e.position().add(f.scale(-0.8 - 0.5 * e.getBbWidth())).add(0, e.getBbHeight() * 0.35, 0), sp.getYRot(), 20, Math.max(0.6, e.getBbWidth() * 0.7));
                line(sp, middle(e), sp.position().add(0, 1.3, 0), 9, 0.08f);
                sound(sp, e.position(), Sounds.SLASH.get(), 1, Sounds.near(0.7f));
                sound(sp, e.position(), SoundEvents.ARMOR_EQUIP_LEATHER, 2, 0.5f);
                strike(sp, List.of(e), 11);
                steal(sp, e);
                give(e, MobEffects.WEAKNESS, 80, 1);
                sp.heal(2);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 12)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                give(sp, MobEffects.INVISIBILITY, 60, 0);
                mask(sp, mid, sp.getYRot() + 180, 34, 1.1);
                sound(sp, mid, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4f, 0.7f);
                foes(sp, mid, 16).forEach(e -> {
                    if (e instanceof Mob m && !Captains.strong(m)) {
                        m.setTarget(null);
                        m.getNavigation().moveTo(mid.x, mid.y, mid.z, 1.1);
                    }
                });
                also(sp, t -> { // it was only the face they were looking at
                    if (t == 28) {
                        ripple(sp, mid, 4);
                        sound(sp, mid, SoundEvents.GLASS_BREAK, 1.6f, 0.6f);
                        strike(sp, foes(sp, mid, 4), 10);
                    }
                    return t < 29;
                });
            }
            case 2 -> {
                LivingEntity best = foes(sp, mid, 18).stream().max(java.util.Comparator.comparingDouble(LivingEntity::getMaxHealth)).orElse(null);
                if (best == null) {
                    nobody(sp);
                    return false;
                }
                WEARING.put(sp.getUUID(), sp.level().getGameTime() + 160);
                line(sp, middle(best), mid.add(0, 1.3, 0), 12, 0.12f);
                mask(sp, mid.add(f.scale(1.4)), sp.getYRot(), 26, 1);
                sound(sp, mid, SoundEvents.EVOKER_PREPARE_SUMMON, 1.2f, 1.4f);
                strike(sp, List.of(best), 8);
                steal(sp, best);
                give(best, MobEffects.WEAKNESS, 160, 1);
                give(best, MobEffects.MOVEMENT_SLOWDOWN, 100, 1);
                give(sp, MobEffects.REGENERATION, 160, 1);
                lasting(sp, "wearing", t -> {
                    if (t % 10 == 0) {
                        dust(sp, sp.position().add(0, 1.4, 0), 6, 0.4, 1.8f);
                    }
                    return t < 160;
                }, () -> WEARING.remove(sp.getUUID()));
            }
            case 3 -> {
                List<LivingEntity> who = Arts.nearest(sp, 15, 6);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                who.forEach(e -> mask(sp, e.position().add(Arts.flat(e.getLookAngle()).scale(1.5 + e.getBbWidth())).add(0, 0.2, 0), e.getYRot(), 34, Math.max(0.8, e.getBbWidth())));
                sound(sp, mid, SoundEvents.EVOKER_CAST_SPELL, 1.4f, 0.6f);
                strike(sp, who, 9);
                who.forEach(e -> {
                    Captains.bind(sp, e, 24);
                    give(e, MobEffects.BLINDNESS, 60, 0);
                });
                also(sp, t -> {
                    if (t == 22) {
                        who.stream().filter(LivingEntity::isAlive).forEach(e -> sound(sp, e.position(), SoundEvents.GLASS_BREAK, 1.2f, 0.7f));
                        strike(sp, who, 17);
                    }
                    return t < 23;
                });
            }
            default -> {
                List<LivingEntity> who = foes(sp, mid, 15);
                mark(sp, mid, 64, 15);
                for (int i = 0; i < 14; i++) {
                    double a = i * Math.PI / 7;
                    mask(sp, floor(sp, round(mid, a, 11)).add(0, 0.4 + 1.6 * (i % 2), 0), (float) Math.toDegrees(a) + 90, 66, 1.7);
                }
                sound(sp, mid, SoundEvents.EVOKER_PREPARE_WOLOLO, 1.4f, 0.5f);
                who.forEach(e -> {
                    steal(sp, e);
                    Captains.bind(sp, e, 50);
                });
                lasting(sp, "nobody", t -> {
                    if (t % 10 == 4 && t < 45) { // one at a time, off they come
                        who.stream().filter(LivingEntity::isAlive).limit(12).forEach(e -> line(sp, middle(e), round(mid, sp.getRandom().nextInt(14) * Math.PI / 7, 11).add(0, 2.4, 0), 7, 0.07f));
                        sound(sp, mid, SoundEvents.ARMOR_EQUIP_LEATHER, 2, 0.5f + 0.01f * t);
                        strike(sp, who, 5.4f);
                    }
                    if (t == 56) {
                        mask(sp, floor(sp, mid.add(f.scale(7))), sp.getYRot(), 34, 4.6);
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 1.7f, Sounds.near(0.7f));
                        sound(sp, mid, SoundEvents.GLASS_BREAK, 2, 0.4f);
                        strike(sp, who, 34);
                        sp.heal(Math.min(10, 2 * who.size()));
                    }
                    return t < 57;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION).modifier(Attributes.MOVEMENT_SPEED, 0.25, Operation.MULTIPLY_TOTAL).modifier(Attributes.ARMOR, 7, Operation.ADDITION).modifier(Attributes.ATTACK_SPEED, 0.15, Operation.MULTIPLY_TOTAL);
    }

    /** A new one every second, and somebody misses it. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            List<LivingEntity> who = foes(sp, sp.position(), 13);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                mask(sp, e.position().add(Arts.flat(sp.position().subtract(e.position())).scale(0.8 + 0.5 * e.getBbWidth())).add(0, e.getBbHeight() * 0.35, 0), Arts.flat(e.position().subtract(sp.position())).lengthSqr() > 0 ? (float) Math.toDegrees(Math.atan2(sp.getX() - e.getX(), e.getZ() - sp.getZ())) : 0, 18, Math.max(0.6, e.getBbWidth() * 0.7));
                sound(sp, e.position(), SoundEvents.ARMOR_EQUIP_LEATHER, 1.6f, 0.6f);
                strike(sp, List.of(e), 6.2f);
                steal(sp, e);
                sp.heal(1);
            }
        }
    }

    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return WEARING.getOrDefault(sp.getUUID(), 0L) > sp.level().getGameTime() ? amount * 1.2f : amount;
    }

    /** The flaw: there's nobody underneath, and the first knock shows it. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        float in = WEARING.getOrDefault(sp.getUUID(), 0L) > sp.level().getGameTime() ? amount * 0.8f : amount;
        return sp.getHealth() > sp.getMaxHealth() * 0.95f ? in * 1.4f : in;
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        WEARING.remove(sp.getUUID());
    }
}
