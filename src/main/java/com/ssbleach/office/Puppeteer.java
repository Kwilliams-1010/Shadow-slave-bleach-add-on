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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Ascended. Nobody's fighting you. They only think they are. */
final class Puppeteer extends Calling {
    Puppeteer() {
        super("puppeteer", Rank.ASCENDED, 5, 0xFF93A8, "everybodys_strings", new String[] {"one_string", "change_places", "dance", "fight_each_other", "last_act"}, new int[] {14, 16, 26, 40, 125}, new int[] {45, 120, 260, 340, 2400});
    }

    /** From something nobody can see, a long way up. */
    private void strings(ServerPlayer sp, LivingEntity e, int life) {
        Vec3 top = middle(e).add(0, 9, 0);
        double w = e.getBbWidth() * 0.6;
        line(sp, middle(e).add(w, 0.3, 0), top.add(0.8, 0, 0), life, 0.035f);
        line(sp, middle(e).add(-w, 0.3, 0), top.add(-0.8, 0, 0), life, 0.035f);
        line(sp, middle(e).add(0, e.getBbHeight() * 0.5, 0), top, life, 0.035f);
    }

    private static void snap(ServerPlayer sp, Vec3 at, float pitch) {
        sound(sp, at, SoundEvents.LEASH_KNOT_BREAK, 1.6f, pitch);
        sound(sp, at, SoundEvents.CROSSBOW_SHOOT, 0.7f, 1.8f);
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
                line(sp, sp.getEyePosition().add(0, -0.4, 0), middle(e), 8, 0.06f);
                strings(sp, e, 10);
                snap(sp, e.position(), 1.2f);
                strike(sp, List.of(e), 9.5f);
                Arts.shove(e, f.yRot((float) Math.PI / 2 * (sp.getRandom().nextBoolean() ? 1 : -1)).scale(1.1).add(0, 0.3, 0));
                foes(sp, e.position(), 3).stream().filter(o -> o != e).limit(3).forEach(o -> strike(sp, List.of(o), 3)); // whoever it's thrown into
            }
            case 1 -> {
                LivingEntity e = Arts.target(sp, 22);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                Vec3 to = e.position();
                boolean heavy = Captains.strong(e);
                Vec3 at = heavy ? floor(sp, to.add(Arts.flat(to.subtract(mid)).scale(e.getBbWidth() + 1.2))) : to;
                if (!sp.level().noCollision(sp, sp.getBoundingBox().move(at.subtract(mid))) || !heavy && !sp.level().noCollision(e, e.getBoundingBox().move(mid.subtract(to)))) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                sp.stopRiding();
                sp.teleportTo(at.x, at.y, at.z);
                sp.resetFallDistance();
                if (!heavy) {
                    e.stopRiding();
                    e.teleportTo(mid.x, mid.y, mid.z);
                }
                strings(sp, e, 14);
                show(sp, PUPPET, Conjured.RISE, floor(sp, mid), 20, 0.9);
                snap(sp, mid, 0.8f);
                sound(sp, at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 0.8f);
                strike(sp, List.of(e), 7);
                Captains.bind(sp, e, 24);
            }
            case 2 -> {
                List<LivingEntity> who = Arts.front(sp, 14, 45).stream().limit(4).toList();
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                sound(sp, mid, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, 0.8f);
                who.forEach(e -> Captains.bind(sp, e, 50));
                also(sp, t -> {
                    if (t % 10 == 0) {
                        who.stream().filter(LivingEntity::isAlive).forEach(e -> {
                            strings(sp, e, 11);
                            Arts.shove(e, new Vec3(0.3 * Math.sin(t), 0.22, 0.3 * Math.cos(t)));
                            e.setYRot(e.getYRot() + 90);
                        });
                        sound(sp, mid, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, 0.7f + 0.02f * t);
                        strike(sp, who, 3);
                    }
                    return t < 50;
                });
            }
            case 3 -> { // everybody but the heaviest does as they're told
                List<LivingEntity> who = foes(sp, mid, 13);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                sound(sp, mid, SoundEvents.EVOKER_PREPARE_ATTACK, 1.6f, 1.2f);
                strike(sp, who, 7);
                lasting(sp, "turned", t -> {
                    List<LivingEntity> left = who.stream().filter(e -> e.isAlive() && e.level() == sp.level()).toList();
                    if (t % 12 == 0) {
                        for (LivingEntity e : left) {
                            LivingEntity other = left.stream().filter(o -> o != e).min(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(e))).orElse(null);
                            if (t % 24 == 0) {
                                strings(sp, e, 24);
                            }
                            if (e instanceof Mob m && !Captains.strong(m)) {
                                m.setTarget(null);
                                if (other != null) {
                                    m.getNavigation().moveTo(other, 1.3);
                                }
                            }
                            if (other == null || e.distanceTo(other) < 3.4 + e.getBbWidth()) { // alone, it's their own hand
                                e.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                                strike(sp, List.of(other == null ? e : other), 2.2f);
                            }
                        }
                    }
                    return t < 120 && !left.isEmpty();
                }, () -> { });
            }
            default -> {
                List<LivingEntity> who = foes(sp, mid, 14);
                mark(sp, mid, 60, 14);
                sound(sp, mid, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, 0.5f);
                for (int i = 0; i < 8; i++) {
                    show(sp, PUPPET, Conjured.RISE, floor(sp, round(mid, i * Math.PI / 4, 10)), 66, 1.7);
                }
                who.forEach(e -> Captains.bind(sp, e, 50));
                lasting(sp, "act", t -> {
                    if (t < 32 && t % 2 == 0) {
                        who.stream().filter(LivingEntity::isAlive).forEach(e -> {
                            Arts.shove(e, new Vec3(0, t < 14 ? 0.24 : 0.12, 0));
                            e.resetFallDistance();
                        });
                    }
                    if (t % 10 == 2 && t < 42) {
                        who.stream().filter(LivingEntity::isAlive).limit(12).forEach(e -> strings(sp, e, 11));
                        sound(sp, mid, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, 0.6f + 0.02f * t);
                        strike(sp, who, 3.4f);
                    }
                    if (t == 44) { // and somebody takes the scissors to it
                        snap(sp, mid, 0.5f);
                        who.forEach(e -> Arts.shove(e, new Vec3(0, -2.4, 0)));
                    }
                    if (t == 52) {
                        ripple(sp, mid, 14);
                        sound(sp, mid, Sounds.BLAST.get(), 1.6f, Sounds.near(0.8f));
                        who.forEach(e -> dust(sp, e.position(), 16, 0.8, 2.4f));
                        strike(sp, who, 32);
                    }
                    return t < 53;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.MOVEMENT_SPEED, 0.2, Operation.MULTIPLY_TOTAL).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION).modifier(Attributes.ARMOR, 6, Operation.ADDITION);
    }

    /** Two of them, thrown at each other, every second. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 20 == 10) {
            List<LivingEntity> who = new java.util.ArrayList<>(foes(sp, sp.position(), 13));
            java.util.Collections.shuffle(who);
            if (!who.isEmpty()) {
                LivingEntity a = who.get(0), b = who.size() > 1 ? who.get(1) : null;
                strings(sp, a, 10);
                snap(sp, a.position(), 1);
                if (b != null) {
                    strings(sp, b, 10);
                    Vec3 d = b.position().subtract(a.position()).normalize();
                    Arts.shove(a, d.scale(0.8).add(0, 0.3, 0));
                    Arts.shove(b, d.scale(-0.8).add(0, 0.3, 0));
                    strike(sp, List.of(a, b), 4.4f);
                } else {
                    Arts.shove(a, new Vec3(0, 0.5, 0));
                    strike(sp, List.of(a), 6.4f);
                }
            }
        }
    }

    /** The flaw: it isn't much of a show with only one on the stage. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        return !released(sp) && foes(sp, sp.position(), 16).size() < 2 ? amount * 0.88f : amount;
    }
}
