package com.ssbleach.office;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Captains;
import com.ssbleach.zanpakuto.Arts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Dormant. Slow, hard to move, and in no hurry: they all come to you in the end. */
final class Gravekeeper extends Calling {
    /** Those who are under the ground right now. */
    private static final Set<UUID> UNDER = new HashSet<>();

    Gravekeeper() {
        super("gravekeeper", Rank.SLEEPER, 15, 0xB9C4A2, "the_yard_remembers", new String[] {"spadeful", "dig_in", "open_plot", "a_row_of_stones", "full_yard"}, new int[] {12, 20, 30, 45, 120}, new int[] {50, 200, 260, 300, 2400});
    }

    private static void earth(ServerPlayer sp, Vec3 at, int n, double wide) {
        sp.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), at.x, at.y + 0.2, at.z, n, wide, 0.3, wide, 0.12);
    }

    private void stone(ServerPlayer sp, LivingEntity e, float damage, double size) {
        Vec3 p = floor(sp, e.position());
        rise(sp, GRAVE, p, 34, Math.max(size, e.getBbWidth() * 0.9 * size));
        earth(sp, p, 24, 0.6);
        sound(sp, p, Sounds.STONE.get(), 1.2f, Sounds.near(0.6f));
        strike(sp, List.of(e), damage);
        Arts.shove(e, new Vec3(0, 0.45, 0));
    }

    @Override
    boolean use(ServerPlayer sp, int slot) {
        Vec3 mid = sp.position();
        switch (slot) {
            case 0 -> {
                List<LivingEntity> who = Arts.front(sp, 6, 45);
                for (int i = 1; i < 6; i++) {
                    earth(sp, mid.add(Arts.flat(sp.getLookAngle()).scale(i)), 26, 0.25 * i);
                }
                sound(sp, mid, SoundEvents.SHOVEL_FLATTEN, 1.6f, 0.7f);
                strike(sp, who, 7.5f);
                who.forEach(e -> {
                    give(e, MobEffects.BLINDNESS, 50, 0);
                    give(e, MobEffects.MOVEMENT_SLOWDOWN, 50, 2);
                });
            }
            case 1 -> {
                earth(sp, mid, 70, 0.6);
                sound(sp, mid, SoundEvents.ROOTED_DIRT_BREAK, 1.8f, 0.6f);
                com.ssbleach.combat.Ongoing.stop(sp, id.getPath() + "/under");
                UNDER.add(sp.getUUID());
                give(sp, MobEffects.INVISIBILITY, 40, 0);
                lasting(sp, "under", t -> {
                    if (t % 6 == 0) {
                        earth(sp, sp.position(), 12, 0.4);
                    }
                    return t < 36;
                }, () -> {
                    UNDER.remove(sp.getUUID());
                    if (sp.isAlive() && !sp.isRemoved()) {
                        Vec3 p = sp.position();
                        earth(sp, p, 90, 1.6);
                        ripple(sp, p, 5.5);
                        sound(sp, p, Sounds.BLAST.get(), 0.9f, Sounds.near(0.8f));
                        List<LivingEntity> who = foes(sp, p, 5.5);
                        strike(sp, who, 9);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(p)).scale(0.7).add(0, 0.5, 0)));
                    }
                });
            }
            case 2 -> {
                Vec3 p = Arts.aim(sp, 16);
                mark(sp, p, 64, 3);
                List<LivingEntity> who = foes(sp, p, 3);
                for (int i = 0; i < 5; i++) {
                    Vec3 g = floor(sp, round(p, i * Math.PI * 2 / 5, 2.8));
                    rise(sp, GRAVE, g, 62, 0.8);
                    earth(sp, g, 16, 0.5);
                }
                sound(sp, p, SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5f);
                strike(sp, who, 6);
                who.forEach(e -> Captains.bind(sp, e, 60));
            }
            case 3 -> {
                List<LivingEntity> who = Arts.nearest(sp, 14, 6);
                if (who.isEmpty()) {
                    nobody(sp);
                    return false;
                }
                also(sp, t -> {
                    if (t % 5 == 0 && t / 5 < who.size()) {
                        stone(sp, who.get(t / 5), 14, 1);
                    }
                    return t < who.size() * 5;
                });
            }
            default -> {
                sound(sp, mid, Sounds.GONG.get(), 2, Sounds.near(0.4f));
                mark(sp, mid, 50, 13);
                lasting(sp, "yard", t -> {
                    if (t % 6 == 0 && t < 30) {
                        int k = t / 6, n = 4 + 2 * k;
                        for (int i = 0; i < n; i++) {
                            Vec3 g = floor(sp, round(mid, i * Math.PI * 2 / n + k * 0.4, 3 + 2.4 * k));
                            rise(sp, GRAVE, g, 74 - t, 1.05);
                            earth(sp, g, 12, 0.5);
                        }
                        sound(sp, mid, Sounds.STONE.get(), 1.6f, Sounds.near(0.5f));
                    }
                    if (t == 12) {
                        foes(sp, mid, 13).forEach(e -> Captains.bind(sp, e, 40));
                    }
                    if (t == 46) {
                        List<LivingEntity> who = foes(sp, mid, 13);
                        ripple(sp, mid, 14);
                        sound(sp, mid, Sounds.BLAST.get(), 1.8f, Sounds.near(0.5f));
                        strike(sp, who, 38);
                        sp.heal(Math.min(12, 2 * who.size()));
                    }
                    return t < 47;
                }, () -> { });
            }
        }
        return true;
    }

    @Override
    TransformationDefinition.Builder shape(TransformationDefinition.Builder b) {
        return b.modifier(Attributes.ARMOR, 12, Operation.ADDITION).modifier(Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADDITION).modifier(Attributes.ATTACK_DAMAGE, 4, Operation.ADDITION);
    }

    /** A stone comes up under somebody every second and a half. */
    @Override
    void bankai(ServerPlayer sp, int ticks) {
        if (ticks % 30 == 15) {
            List<LivingEntity> who = foes(sp, sp.position(), 9);
            if (!who.isEmpty()) {
                stone(sp, who.get(sp.getRandom().nextInt(who.size())), 6, 0.8);
            }
        }
    }

    /** Whoever falls while the yard is open is remembered with a stone, and it isn't gentle about it. */
    @Override
    public void onKill(ServerPlayer sp, LivingEntity dead) {
        if (released(sp)) {
            Vec3 p = floor(sp, dead.position());
            rise(sp, GRAVE, p, 60, 1.2);
            ripple(sp, p, 4);
            strike(sp, foes(sp, p, 4).stream().filter(e -> e != dead && e.isAlive()).toList(), 7);
            sp.heal(4);
        }
    }

    @Override
    public float onTakeDamage(ServerPlayer sp, DamageSource s, float amount) {
        return amount * (UNDER.contains(sp.getUUID()) ? 0.1f : 0.88f);
    }

    /** The flaw: nobody has ever seen one run. */
    @Override
    public void tickSecond(ServerPlayer sp) {
        slow(sp, true);
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        super.onRemoved(sp);
        UNDER.remove(sp.getUUID());
        slow(sp, false);
    }

    /** Put on once, and taken off with the Aspect. */
    private static void slow(ServerPlayer sp, boolean on) {
        var key = SsBleach.id("gravekeeper_step");
        boolean has = PlayerSoulApi.hasModifier(sp, key, Attributes.MOVEMENT_SPEED);
        if (on && !has) {
            PlayerSoulApi.addModifier(sp, key, Attributes.MOVEMENT_SPEED, -0.1, Operation.MULTIPLY_TOTAL, false);
        } else if (!on && has) {
            PlayerSoulApi.removeModifier(sp, key, Attributes.MOVEMENT_SPEED);
        }
    }
}
