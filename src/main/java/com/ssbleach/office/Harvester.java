package com.ssbleach.office;

import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Supreme. It's been a good year. */
final class Harvester extends Calling {
    /** How many are in already. They don't keep for ever. */
    private static final Map<UUID, Integer> SOULS = new HashMap<>();
    private static final int MOST = 10;

    Harvester() {
        super("harvester", Rank.SUPREME, 3, 0xDCCB7C, "field_is_ready", new String[] {"wide_sweep", "called_for", "thrown_scythe", "bring_them_in", "harvest_moon"}, new int[] {16, 16, 28, 45, 130}, new int[] {50, 100, 240, 300, 2400});
    }

    private void sweep(ServerPlayer sp, Vec3 at, double r, int life) {
        show(sp, SCYTHE, Conjured.FLAT, at.add(0, 1.1, 0), life, r / 2.6);
        sound(sp, at, Sounds.SLASH_HEAVY.get(), 1.1f, Sounds.near(0.7f));
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position(), f = Arts.flat(sp.getLookAngle());
        switch (slot) {
            case 0 -> {
                sweep(sp, mid.add(f.scale(1.6)), 4, 11);
                strike(sp, Arts.front(sp, 6, 85), 10);
            }
            case 1 -> {
                LivingEntity e = Arts.target(sp, 22);
                if (e == null) {
                    nobody(sp);
                    return false;
                }
                for (int i = 0; i < 8; i++) {
                    Vec3 p = floor(sp, e.position().add(Arts.flat(mid.subtract(e.position())).yRot((float) (i * Math.PI / 4)).scale(1.4 + e.getBbWidth())));
                    if (sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(mid)))) {
                        Conjured.streak(sp.serverLevel(), mid, p, color, 0xFFFFFF);
                        sp.stopRiding();
                        sp.teleportTo(p.x, p.y, p.z);
                        sp.resetFallDistance();
                        sweep(sp, e.position(), 2.6, 10);
                        sound(sp, p, SoundEvents.SOUL_ESCAPE, 2, 0.7f);
                        strike(sp, List.of(e), e.getHealth() < e.getMaxHealth() * 0.3f ? 17 : 11);
                        return true;
                    }
                }
                say(sp, "ability.ssbleach.flash_step.blocked");
                return false;
            }
            case 2 -> {
                Vec3[] at = {sp.getEyePosition().add(0, -0.4, 0)};
                Vec3 look = sp.getLookAngle(), way = sp.onGround() && look.y < 0 && look.y > -0.5 ? f : look;
                Conjured k = show(sp, SCYTHE, Conjured.FLAT, at[0], 60, 1);
                Map<UUID, Integer> met = new HashMap<>();
                also(sp, t -> {
                    Vec3 home = sp.getEyePosition().add(0, -0.4, 0).subtract(at[0]);
                    boolean back = t > 18;
                    if (back && home.length() < 1.5 || t > 54) {
                        k.finish();
                        return false;
                    }
                    Vec3 step = back ? home.normalize().scale(1.3) : way.scale(1.05 - 0.045 * t);
                    var to = net.minecraft.core.BlockPos.containing(at[0].add(step));
                    if (back || sp.level().getBlockState(to).getCollisionShape(sp.level(), to).isEmpty()) {
                        at[0] = at[0].add(step);
                    }
                    k.setPos(at[0]);
                    List<LivingEntity> hit = foes(sp, at[0].add(0, -0.8, 0), 3).stream().filter(e -> t - met.getOrDefault(e.getUUID(), -9) >= 7).toList();
                    hit.forEach(e -> met.put(e.getUUID(), t));
                    strike(sp, hit, 5.2f);
                    if (t % 5 == 0) {
                        sound(sp, at[0], Sounds.SLASH.get(), 0.8f, Sounds.near(0.9f));
                    }
                    return true;
                });
            }
            case 3 -> {
                List<LivingEntity> who = foes(sp, mid, 12);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                sweep(sp, mid, 9, 22);
                sound(sp, mid, SoundEvents.SOUL_ESCAPE, 2, 0.5f);
                also(sp, t -> {
                    if (t % 3 == 0 && t < 12) {
                        who.stream().filter(e -> e.isAlive() && e.distanceTo(sp) > 2.4).forEach(e -> Arts.shove(e, sp.position().subtract(e.position()).normalize().scale(0.5).add(0, 0.06, 0)));
                    }
                    if (t == 13) {
                        sweep(sp, sp.position(), 5, 12);
                        ripple(sp, sp.position(), 7);
                        strike(sp, who, 17);
                        sp.heal(Math.min(8, 1.5f * who.size()));
                    }
                    return t < 14;
                });
            }
            default -> {
                mark(sp, mid, 70, 15);
                sound(sp, mid, Sounds.GONG.get(), 2, Sounds.near(0.5f));
                lasting(sp, "moon", t -> {
                    if (t % 9 == 4 && t < 48) {
                        int k = t / 9;
                        sweep(sp, mid, 6 + 2 * k, 12);
                        strike(sp, foes(sp, mid, 7 + 2 * k), 8);
                    }
                    if (t == 60) {
                        for (int i = 0; i < 6; i++) {
                            show(sp, SCYTHE, Conjured.SPIN, round(mid, i * Math.PI / 3, 8), 22, 3);
                        }
                        ripple(sp, mid, 15);
                        sound(sp, mid, Sounds.BLAST.get(), 1.7f, Sounds.near(0.6f));
                        sound(sp, mid, SoundEvents.SOUL_ESCAPE, 2, 0.4f);
                        List<LivingEntity> who = foes(sp, mid, 15);
                        strike(sp, who, 29);
                        sp.heal(Math.min(12, 2 * who.size()));
                    }
                    return t < 61;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ATTACK_DAMAGE, 7, Operation.ADDITION).modifier(Attributes.MOVEMENT_SPEED, 0.25, Operation.MULTIPLY_TOTAL).modifier(Attributes.ARMOR, 5, Operation.ADDITION);
    }

    /** It goes round by itself. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 24 == 12) {
            List<LivingEntity> who = foes(sp, sp.position(), 7.5);
            if (!who.isEmpty()) {
                sweep(sp, sp.position(), 6.5, 12);
                strike(sp, who, 6.2f);
            }
        }
    }

    @Override
    public void onKill(ServerPlayer sp, LivingEntity dead) {
        int n = Math.min(MOST, SOULS.merge(sp.getUUID(), 1, Integer::sum));
        SOULS.put(sp.getUUID(), n);
        line(sp, middle(dead), sp.position().add(0, 1.2, 0), 10, 0.06f);
        sound(sp, dead.position(), SoundEvents.SOUL_ESCAPE, 2, 1);
        sp.heal(released(sp) ? 4 : 1);
        sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("ability.ssbleach.harvester.souls", n, MOST), true);
    }

    @Override
    public void tickSecond(ServerPlayer sp) {
        if (sp.tickCount % 300 < 20) {
            SOULS.computeIfPresent(sp.getUUID(), (k, n) -> n > 1 ? n - 1 : null);
        }
    }

    /** The flaw: an empty barn. Every one that's brought in makes up for it, and then some. */
    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity e, DamageSource s, float amount) {
        int n = SOULS.getOrDefault(sp.getUUID(), 0);
        return amount * ((released(sp) ? 1 : 0.92f) + 0.025f * n);
    }

    @Override
    void forget() {
        SOULS.clear();
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        SOULS.remove(sp.getUUID());
    }
}
