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
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Sacred. Whatever's buried under here is enormous, and it's on your side. */
final class BoneColossus extends Calling {
    /** Until when somebody's standing inside its chest. */
    private static final Map<UUID, Long> INSIDE = new HashMap<>();

    BoneColossus() {
        super("bone_colossus", Rank.SACRED, 1, 0xF0DFB8, "giant_underneath", new String[] {"bone_hand", "one_stride", "rib_cage", "back_of_the_hand", "it_stands_up"}, new int[] {20, 16, 32, 45, 135}, new int[] {70, 100, 340, 300, 2400});
    }

    private void hand(ServerPlayer sp, Vec3 at, int life, double size, float yaw) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.ART, floor(sp, at), yaw, null, life, (float) size, null).art(BONEHAND, Conjured.RISE, color, 0xFFFFFF);
    }

    private void crack(ServerPlayer sp, Vec3 at, float pitch) {
        sound(sp, at, SoundEvents.BONE_BLOCK_BREAK, 2, pitch);
        sound(sp, at, Sounds.STONE.get(), 1.2f, Sounds.near(pitch));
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
                hand(sp, e.position().add(f.scale(1)), 34, Math.max(1, e.getBbWidth()), sp.getYRot());
                crack(sp, e.position(), 0.8f);
                strike(sp, List.of(e), 14);
                Captains.bind(sp, e, 26);
            }
            case 1 -> {
                if (!FlashStep.dash(sp, 11)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 p = sp.position();
                rise(sp, RIBS, floor(sp, p), 26, 1.5);
                ripple(sp, p, 5.5);
                crack(sp, p, 0.6f);
                List<LivingEntity> who = foes(sp, p, 5.5);
                strike(sp, who, 10);
                who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(p)).scale(0.8).add(0, 0.45, 0)));
            }
            case 2 -> {
                INSIDE.put(sp.getUUID(), sp.level().getGameTime() + 120);
                Conjured c = Conjured.make(sp.serverLevel(), Conjured.Kind.ART, floor(sp, mid), sp.getYRot(), null, 124, 1.9f, null).art(RIBS, Conjured.RISE, color, 0xFFFFFF);
                crack(sp, mid, 0.7f);
                lasting(sp, "cage", t -> {
                    if (sp.position().distanceTo(mid) > 5) {
                        return false;
                    }
                    if (t % 10 == 4) {
                        strike(sp, foes(sp, mid, 5), 2.8f);
                    }
                    return t < 120;
                }, () -> {
                    INSIDE.remove(sp.getUUID());
                    c.finish();
                });
            }
            case 3 -> {
                hand(sp, mid.add(f.scale(3.5)), 26, 2.1, sp.getYRot() + 90);
                sound(sp, mid, Sounds.GALE.get(), 1.2f, Sounds.near(0.6f));
                crack(sp, mid, 0.5f);
                List<LivingEntity> who = Arts.front(sp, 12, 65);
                strike(sp, who, 21);
                who.forEach(e -> Arts.shove(e, f.scale(1.5).add(0, 0.5, 0)));
            }
            default -> { // three times, and then with both
                mark(sp, mid, 66, 14);
                sound(sp, mid, SoundEvents.WARDEN_EMERGE, 2, 0.6f);
                for (int i = 0; i < 5; i++) { // most of it is still down there
                    facing(sp, RIBS, round(mid, i * Math.PI * 2 / 5 + 0.6, 11), 72 * i, 92, 2.6);
                }
                lasting(sp, "stands", t -> {
                    if (t % 14 == 6 && t < 40) {
                        Vec3 p = floor(sp, round(mid, sp.getRandom().nextDouble() * Math.PI * 2, 6));
                        hand(sp, p, 34, 3, sp.getRandom().nextInt(360));
                        ripple(sp, p, 8);
                        crack(sp, p, 0.5f);
                        strike(sp, foes(sp, mid, 14), 9);
                    }
                    if (t == 60) {
                        for (int i = 0; i < 6; i++) {
                            hand(sp, round(mid, i * Math.PI / 3, 8), 38, 3.4, -90 + 60 * i);
                        }
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 2, Sounds.near(0.4f));
                        crack(sp, mid, 0.4f);
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 40);
                        who.forEach(e -> {
                            give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 3);
                            Arts.shove(e, new Vec3(0, 0.7, 0));
                        });
                    }
                    return t < 61;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 14, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 7, Operation.ADDITION);
    }

    /** A hand comes down where the most of them are. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 36 == 18) {
            List<LivingEntity> who = foes(sp, sp.position(), 13);
            who.stream().max(java.util.Comparator.comparingInt(e -> foes(sp, e.position(), 4).size())).ifPresent(e -> {
                Vec3 p = e.position();
                hand(sp, p, 26, 1.9, sp.getRandom().nextInt(360));
                ripple(sp, p, 4.5);
                crack(sp, p, 0.6f);
                strike(sp, foes(sp, p, 4.5), 9);
            });
        }
    }

    /** The flaw: it's old, and a really hard knock goes right through it. */
    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        float in = INSIDE.getOrDefault(sp.getUUID(), 0L) > sp.level().getGameTime() ? amount * 0.5f : amount;
        return in > sp.getMaxHealth() * 0.25f ? in * 1.25f : in;
    }

    @Override
    void forget() {
        INSIDE.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        INSIDE.remove(sp.getUUID());
    }
}
