package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.fx.Conjured;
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

/**
 * Awakened. Everything they do is heard, and most of it is felt.
 * It was the Bell Ringer until 2.11.0. Its ids are still that Aspect's, so that whoever has it in their soul keeps it.
 */
final class Banshee extends Calling {
    private static final Map<UUID, Integer> HITS = new HashMap<>();
    /** Until when somebody is listening for a blow. */
    private static final Map<UUID, Long> LISTENING = new HashMap<>();

    Banshee() {
        super("bell_ringer", Rank.AWAKENED, 8, 0x9FEFE6, "one_note_forever", new String[] {"toll", "echo", "hush", "answer", "last_bell"}, new int[] {14, 24, 22, 30, 125}, new int[] {50, 240, 240, 260, 2400});
    }

    /** One of them opens her mouth, and she's looking at you. */
    private Conjured face(ServerPlayer sp, Vec3 at, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, sp.getYRot(), null, life, (float) size, null).art(WAIL, Conjured.RISE, color, 0xFFFFFF);
    }

    private void ring(ServerPlayer sp, Vec3 at, double r, float damage, double push, float pitch) {
        ripple(sp, at, r);
        sound(sp, at, SoundEvents.GHAST_SCREAM, 1.5f, 0.55f + 0.45f * pitch);
        sound(sp, at, Sounds.BLAST.get(), 0.6f, Sounds.near(1.1f + 0.3f * pitch));
        List<LivingEntity> who = foes(sp, at, r);
        strike(sp, who, damage);
        if (push > 0) {
            who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(at)).scale(push).add(0, 0.2, 0)));
        }
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                face(sp, floor(sp, mid.add(Arts.flat(sp.getLookAngle()).scale(3))), 18, 1.1);
                ring(sp, mid, 6, 7.5f, 0.6, 1);
            }
            case 1 -> {
                Vec3 p = floor(sp, Arts.aim(sp, 14));
                show(sp, WAIL, Conjured.SPIN, p, 96, 0.9);
                also(sp, t -> {
                    if (t % 20 == 10) {
                        ring(sp, p, 5, 4.2f, 0, 0.8f + 0.1f * (t / 20));
                    }
                    return t < 90;
                });
            }
            case 2 -> {
                List<LivingEntity> who = Arts.front(sp, 13, 50);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                sound(sp, mid, SoundEvents.ENDERMAN_STARE, 1.2f, 1.6f);
                who.forEach(e -> {
                    give(e, MobEffects.WEAKNESS, 120, 1);
                    give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
                    dust(sp, middle(e), 10, 0.5, 2);
                    if (e instanceof Mob m && !com.ssbleach.captain.Captains.strong(m)) {
                        m.setTarget(null);
                        m.getNavigation().stop();
                    }
                });
                strike(sp, who, 5);
            }
            case 3 -> {
                LISTENING.put(sp.getUUID(), sp.level().getGameTime() + 50);
                mark(sp, mid, 50, 1.6);
                sound(sp, mid, SoundEvents.PHANTOM_AMBIENT, 2, 0.5f);
            }
            default -> {
                Vec3 p = Arts.aim(sp, 20);
                mark(sp, p, 30, 9);
                Conjured b = face(sp, p, 60, 4.2);
                sound(sp, p, SoundEvents.WARDEN_SONIC_CHARGE, 2, 0.8f);
                lasting(sp, "wail", t -> {
                    if (t == 29) {
                        ring(sp, p, 10, 38, 0.9, 0.5f);
                        sound(sp, p, SoundEvents.WARDEN_SONIC_BOOM, 2, 0.7f);
                        sound(sp, p, Sounds.BLAST.get(), 1.8f, Sounds.near(0.5f));
                        foes(sp, p, 10).forEach(e -> give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                    }
                    if (t == 44 || t == 56) {
                        ring(sp, p, 12, 6, 0, t == 44 ? 0.6f : 0.7f);
                    }
                    return t < 57;
                }, b::finish);
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 8, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 5, Operation.ADDITION).modifier(Attributes.MOVEMENT_SPEED, 0.1, Operation.MULTIPLY_TOTAL);
    }

    /** Again, every two seconds, and each is louder than the last. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 40 == 20) {
            int n = Math.min(8, ticks / 40);
            face(sp, floor(sp, round(sp.position(), sp.getRandom().nextDouble() * Math.PI * 2, 3)), 24, 0.9 + 0.12 * n);
            ring(sp, sp.position(), 6 + 0.5 * n, 4.5f + 0.7f * n, 0, 0.6f + 0.05f * n);
        }
    }

    /** Every fifth blow of the sword screams. */
    void struck(ServerPlayer sp, LivingEntity e) {
        if (HITS.merge(sp.getUUID(), 1, Integer::sum) % 5 == 0) {
            Vec3 at = e.position();
            also(sp, t -> {
                if (t == 1) {
                    ring(sp, at, 3.5, 4, 0, 1.4f);
                }
                return t < 2;
            });
        }
    }

    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        Long until = LISTENING.get(sp.getUUID());
        if (until != null && s.getEntity() instanceof LivingEntity && s.getEntity() != sp && LISTENING.remove(sp.getUUID()) != null && until >= sp.level().getGameTime()) {
            Vec3 at = sp.position();
            also(sp, t -> {
                if (t == 1) {
                    ring(sp, at, 7, 15, 0.8, 0.7f);
                }
                return t < 2;
            });
            return amount * 0.2f;
        }
        return amount;
    }

    /** The flaw: everybody hears. */
    void heard(ServerPlayer sp) {
        for (Mob m : sp.level().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(28), m -> m.getTarget() == null && com.ssbleach.combat.Foes.is(sp, m) && !sp.getAbilities().invulnerable)) {
            m.setTarget(sp);
        }
    }

    @Override
    void forget() {
        HITS.clear();
        LISTENING.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        HITS.remove(sp.getUUID());
        LISTENING.remove(sp.getUUID());
    }
}
