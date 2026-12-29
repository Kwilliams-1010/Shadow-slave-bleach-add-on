package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.zanpakuto.Arts;
import com.ssbleach.zanpakuto.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Divine. What was there before anything was, and it was never full.
 * It was the Wordless until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class VoidEater extends Calling {
    VoidEater() {
        super("wordless", Rank.DIVINE, 2, 0xE8479E, "a_page_with_nothing_on_it", new String[] {"strike_out", "between_the_lines", "the_margin", "borrowed_names", "full_stop"}, new int[] {20, 14, 35, 55, 140}, new int[] {60, 60, 320, 360, 2400});
    }

    /** Whatever was helping them has been eaten. */
    private static void blank(LivingEntity e) {
        for (MobEffect f : e.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(MobEffect::isBeneficial).toList()) {
            e.removeEffect(f);
        }
    }

    /** One of the eight elements, brought back up for a moment, in its own colour. */
    private void borrow(ServerPlayer sp, Element of, LivingEntity e, float damage) {
        Vec3 p = floor(sp, e.position());
        int how = of == Element.STORM ? Conjured.STRIKE : of == Element.MOON || of == Element.WIND ? Conjured.SPIN : Conjured.RISE;
        Conjured.make(sp.serverLevel(), Conjured.Kind.ART, p, sp.getRandom().nextFloat() * 360, null, of == Element.STORM ? 11 : 26, (float) Math.max(0.8, e.getBbWidth() * 0.9), null).art(of.ordinal(), how, of.color, 0xFFFFFF);
        sound(sp, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.7f + 0.1f * of.ordinal());
        strike(sp, List.of(e), damage);
        switch (of) {
            case FLAME -> e.setSecondsOnFire(4);
            case ICE, SHADOW -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 3);
            case WIND, STONE -> Arts.shove(e, new Vec3(0, 0.4, 0));
            case MOON, BLOOD -> sp.heal(1.5f);
            default -> { }
        }
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                rise(sp, MAW, floor(sp, mid.add(Arts.flat(sp.getLookAngle()).scale(2.6))), 20, 1);
                SlashWaves.launch(new SlashWave(sp, new SlashWave.Shape(2.1, 22, 2.4, 0.7), 11 * power(sp), 0x16161C, 0xFFFFFF, VoidEater::blank));
                sound(sp, mid, SoundEvents.RAVAGER_ATTACK, 1.6f, 0.6f);
                sound(sp, mid, Sounds.SLASH_HEAVY.get(), 1, Sounds.near(0.7f));
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 16)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 to = sp.position(), way = to.subtract(mid);
                Set<UUID> met = new HashSet<>();
                line(sp, mid.add(0, 1, 0), to.add(0, 1, 0), 10, 0.2f);
                for (double d = 0; d <= way.length(); d += 1) {
                    strike(sp, foes(sp, mid.add(way.normalize().scale(d)), 2).stream().filter(e -> met.add(e.getUUID())).toList(), 12);
                }
                rise(sp, MAW, floor(sp, mid), 22, 0.8);
                rise(sp, MAW, floor(sp, to), 22, 0.8);
                sound(sp, to, SoundEvents.STRIDER_EAT, 2, 0.5f);
            }
            case 2 -> {
                double r = 5;
                mark(sp, mid, 120, r);
                for (int i = 0; i < 6; i++) {
                    rise(sp, MAW, floor(sp, round(mid, i * Math.PI / 3, r)), 120, 0.8);
                }
                sound(sp, mid, SoundEvents.WARDEN_ROAR, 1.2f, 1.2f);
                lasting(sp, "margin", t -> {
                    for (Projectile a : sp.level().getEntitiesOfClass(Projectile.class, sp.getBoundingBox().move(mid.subtract(sp.position())).inflate(r + 1), a -> a.getOwner() != sp)) {
                        dust(sp, a.position(), 6, 0.1, 1.4f);
                        a.discard();
                    }
                    if (t % 10 == 2) {
                        List<LivingEntity> who = foes(sp, mid, r);
                        strike(sp, who, 2.4f);
                        who.forEach(e -> {
                            blank(e);
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 3);
                        });
                        if (sp.position().distanceTo(mid) < r) {
                            give(sp, MobEffects.DAMAGE_RESISTANCE, 20, 1);
                        }
                    }
                    return t < 114;
                }, () -> { });
            }
            case 3 -> {
                if (foes(sp, mid, 16).isEmpty()) {
                    nobody(sp);
                    return false;
                }
                lasting(sp, "names", t -> {
                    if (t % 5 == 0) {
                        List<LivingEntity> who = Arts.nearest(sp, 16, 5);
                        if (!who.isEmpty()) {
                            borrow(sp, Element.values()[t / 5], who.get(t / 5 % who.size()), 7.5f);
                        }
                    }
                    return t < 39;
                }, () -> { });
            }
            default -> {
                List<LivingEntity> who = foes(sp, mid, 15);
                who.stream().limit(14).forEach(e -> rise(sp, MAW, floor(sp, e.position()), 56, Math.max(1.2, e.getBbWidth() * 1.4)));
                for (int i = 0; i < 10; i++) {
                    rise(sp, MAW, floor(sp, round(mid, i * Math.PI / 5, 12)), 56, 1.6);
                }
                mark(sp, mid, 50, 15);
                sound(sp, mid, SoundEvents.WARDEN_ROAR, 2, 0.6f);
                who.forEach(e -> {
                    blank(e);
                    Captains.bind(sp, e, 44);
                });
                lasting(sp, "stop", t -> {
                    if (t == 40) {
                        ripple(sp, mid, 16);
                        sound(sp, mid, SoundEvents.RAVAGER_ROAR, 2, 0.5f);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(0.5f));
                        who.stream().filter(LivingEntity::isAlive).limit(16).forEach(e -> {
                            Vec3 m = middle(e);
                            line(sp, m.add(-2.4, 1.2, 0), m.add(2.4, -1.2, 0), 9, 0.14f);
                        });
                        strike(sp, who, 48);
                    }
                    return t < 41;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.3, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 7, Operation.ADDITION).modifier(Attributes.ARMOR, 8, Operation.ADDITION).modifier(Attributes.ATTACK_SPEED, 0.2, Operation.MULTIPLY_TOTAL);
    }

    /** It eats, and now and then something it ate comes back up. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 24 == 12) {
            List<LivingEntity> who = Arts.nearest(sp, 12, 4);
            if (!who.isEmpty()) {
                LivingEntity e = who.get(sp.getRandom().nextInt(who.size()));
                rise(sp, MAW, floor(sp, e.position()), 22, Math.max(0.8, e.getBbWidth()));
                borrow(sp, Element.values()[ticks / 24 % 8], e, 6.5f);
            }
        }
    }

    /** The flaw: it's hard to fill. */
    @Override
    public float essenceRegenMultiplier(ServerPlayer sp) {
        return 0.65f;
    }
}
