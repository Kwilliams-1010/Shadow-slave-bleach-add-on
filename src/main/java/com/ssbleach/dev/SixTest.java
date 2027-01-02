package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.become;
import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.aspect.Abilities;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** The last six Aspects: what each is bad at, and the things only it does. Left out of the jar. */
final class SixTest {
    private SixTest() {
    }

    private static Husk a, b;
    private static final float[] F = new float[4];

    private static Husk husk(double x, double z, double health) {
        Husk h = EntityType.HUSK.create(level);
        h.moveTo(sp.getX() + x, sp.getY(), sp.getZ() + z, 90, 0);
        h.setNoAi(true);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        h.setHealth((float) health);
        level.addFreshEntity(h);
        return h;
    }

    /** What the same swing takes off it. */
    private static float hit(LivingEntity e) {
        float had = e.getHealth();
        e.invulnerableTime = 0;
        e.hurt(sp.damageSources().playerAttack(sp), 40);
        return had - e.getHealth();
    }

    private static boolean near(float is, float want) {
        return Math.abs(is - want) < 0.03f;
    }

    private static void be(String who) {
        sp.setGameMode(GameType.SURVIVAL);
        PlayerSoulApi.setRank(sp, Rank.SUPREME);
        become(SsBleach.id(who), false);
    }

    private static void use(int slot) {
        PlayerSoulApi.setSlotCooldown(sp, slot, 0);
        PlayerSoulApi.setEssence(sp, 400);
        Abilities.tryUse(sp, slot);
    }

    static void plan() {
        // ---- the chains only reach so far
        step(2, () -> {
            be("chainwarden");
            a = husk(3, 0, 1000);
            b = husk(14, 0, 1000);
            float close = hit(a), far = hit(b);
            check("Chainwarden: a fifth less beyond 10 blocks", near(far / close, 0.8f), far + " " + close);
        });
        step(25, () -> {
            F[0] = b.distanceTo(sp);
            a.discard();
            b.setNoAi(false);
            use(0);
        });
        step(2, () -> check("Got You brings it here", b.distanceTo(sp) < F[0] - 4, F[0] + " -> " + b.distanceTo(sp)));
        step(3, () -> {
            check("Chainwarden's Bankai", TransformationApi.start(sp, SsBleach.id("gate_is_shut")).toString().equals("STARTED"), "");
            b.moveTo(sp.getX() + 14, sp.getY(), sp.getZ());
            a = husk(3, 0, 1000);
            check("and then it's all the same how far", near(hit(b) / hit(a), 1), "");
            TransformationApi.end(sp, "test");
        });
        // ---- souls
        step(2, () -> {
            be("harvester");
            a = husk(3, 0, 1000);
            F[0] = hit(a);
            sp.setHealth(sp.getMaxHealth() - 6);
            F[1] = sp.getHealth();
            for (int i = 0; i < 4; i++) {
                b = husk(4, i, 1);
                hit(b);
            }
            float full = hit(a);
            check("Harvester: four souls make up for an empty barn", near(full / F[0], 1.02f / 0.92f), full + " " + F[0]);
            check("and each one heals", sp.getHealth() >= F[1] + 3.9f, F[1] + " -> " + sp.getHealth());
            for (int i = 0; i < 12; i++) {
                b = husk(4, i % 5, 1);
                hit(b);
            }
            full = hit(a);
            check("ten is as many as fit", near(full / F[0], 1.17f / 0.92f), full + " " + F[0]);
        });
        step(2, () -> {
            be("impaler");
            be("harvester");
            a = husk(3, 0, 1000);
            check("another Aspect in between, and they're gone", near(hit(a) / F[0], 1), "");
        });
        step(70, () -> {
            a.discard();
            a = husk(6, 0, 1000);
            use(2);
        });
        step(2, () -> check("the scythe cuts on the way there and on the way back", 1000 - a.getHealth() > 9, 1000 - a.getHealth()));
        // ---- cold
        step(25, () -> be("winterkill")); // the last one's still being put away for a second
        step(24, () -> {
            be("winterkill");
            a = husk(4, 0, 1000);
            b = husk(6, 1.5, 1000);
            use(2);
        });
        step(24, () -> {
            check("Winterkill: it's shut in", a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && a.getHealth() < 1000, a.getHealth());
            F[0] = a.getHealth();
            F[1] = b.getHealth();
        });
        step(2, () -> check("then it breaks, and next to it gets some", a.getHealth() < F[0] - 8 && b.getHealth() < F[1] - 3, a.getHealth() + " " + b.getHealth()));
        step(2, () -> {
            be("winterkill");
            a = husk(3, 0, 1000);
            F[0] = hit(a);
            var hot = sp.server.getLevel(net.minecraft.world.level.Level.NETHER);
            check("hot is somewhere the Nether is", hot.getBiome(new BlockPos(0, 70, 0)).value().getBaseTemperature() >= 1.5f, "");
            check("the test field isn't", level.getBiome(sp.blockPosition()).value().getBaseTemperature() < 1.5f, "");
        });
        // ---- wet
        step(4, () -> {
            be("leviathan");
            level.setWeatherParameters(6000, 0, false, false);
            a = husk(3, 0, 1000);
            F[0] = hit(a);
            level.setBlockAndUpdate(a.blockPosition(), Blocks.WATER.defaultBlockState());
        });
        step(2, () -> {
            float wet = hit(a);
            check("Leviathan: better when they're standing in water", a.isInWater() && near(wet / F[0], 1.15f / 0.93f), wet + " " + F[0]);
            level.setBlockAndUpdate(a.blockPosition(), Blocks.AIR.defaultBlockState());
        });
        step(30, () -> {
            be("leviathan");
            a = husk(6, 0, 1000);
            use(2);
        });
        step(2, () -> check("at the bottom of the sea nobody hurries", a.hasEffect(MobEffects.DIG_SLOWDOWN) && a.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 4 && a.getHealth() < 1000, ""));
        // ---- both feet
        step(2, () -> {
            be("faultwalker");
            a = husk(3, 0, 1000);
            sp.setOnGround(true);
            F[0] = hit(a);
            sp.setOnGround(false);
            F[1] = hit(a);
            sp.setOnGround(true);
            check("Faultwalker: a quarter less in the air", near(F[1] / F[0], 0.75f), F[1] + " " + F[0]);
        });
        step(30, () -> {
            be("faultwalker");
            a = husk(3, 0, 1000);
            b = husk(12, 0, 1000);
            use(3);
        });
        step(2, () -> check("the last wave goes furthest", 1000 - a.getHealth() > 1000 - b.getHealth() && b.getHealth() < 1000, a.getHealth() + " " + b.getHealth()));
        // ---- faces
        step(3, () -> {
            be("faceless");
            a = husk(4, 0, 1000);
            a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 5));
            a.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600, 0));
            use(0);
            check("Faceless: what was good about it is yours now", !a.hasEffect(MobEffects.DAMAGE_BOOST) && a.hasEffect(MobEffects.DIG_SLOWDOWN) && a.hasEffect(MobEffects.WEAKNESS), "");
            var mine = sp.getEffect(MobEffects.DAMAGE_BOOST);
            check("but not all of it, and not for ever", mine != null && mine.getAmplifier() == 2 && mine.getDuration() <= 400, mine);
        });
        step(3, () -> {
            be("faceless");
            sp.removeAllEffects();
            a = husk(4, 0, 1000);
            a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0));
            use(0);
            var mine = sp.getEffect(MobEffects.DAMAGE_RESISTANCE);
            check("even what never ran out runs out on you", mine != null && !mine.isInfiniteDuration() && mine.getDuration() <= 400, mine);
            check("and it doesn't swirl in front of your eyes", mine != null && !mine.isVisible() && mine.showIcon(), mine);
            sp.removeAllEffects();
        });
        step(2, () -> {
            com.ssbleach.combat.Ongoing.start(sp, "broken on purpose", t -> {
                throw new IllegalStateException("on purpose");
            }, () -> F[3] = 77);
            F[3] = 0;
        });
        step(3, () -> check("a move that goes wrong ends by itself, and nothing else does", F[3] == 77, F[3]));
        step(2, () -> {
            be("faceless");
            sp.setHealth(sp.getMaxHealth());
            F[0] = took();
            sp.setHealth(sp.getMaxHealth() * 0.9f);
            F[1] = took();
            check("the first knock is the worst", near(F[0] / F[1], 1.4f), F[0] + " " + F[1]);
            a = husk(3, 0, 1000);
            b = husk(5, 2, 2000);
            F[2] = hit(a);
            use(2);
            check("the strongest one's face, not the nearest one's", b.hasEffect(MobEffects.WEAKNESS) && !a.hasEffect(MobEffects.WEAKNESS), "");
            float with = hit(a);
            check("and it hits harder", near(with / F[2], 1.2f), with + " " + F[2]);
            sp.setHealth(sp.getMaxHealth() * 0.9f);
            float now = took();
            check("and takes less", near(now / F[1], 0.8f), now + " " + F[1]);
        });
        step(170, () -> { });
        step(2, () -> check("until it wears off", near(hit(a) / F[2], 1), ""));
        step(2, () -> {
            for (String id : List.of("chainwarden", "harvester", "winterkill", "leviathan", "faultwalker", "faceless")) {
                var words = net.minecraft.locale.Language.getInstance();
                check(id + "'s Aspect, flaw and Bankai have words", words.has("aspect.ssbleach." + id) && words.has("aspect.ssbleach." + id + ".flaw.desc") && words.has("scene.ssbleach.says." + id), id);
                check(id + " has a picture on its card", SixTest.class.getResource("/assets/ssbleach/textures/gui/office_" + id + ".png") != null, "");
                for (String what : List.of("sky_", "over_", "ground_", "lines_", "mote_", "glyph_")) {
                    check(what + id, SixTest.class.getResource("/assets/ssbleach/textures/domain/" + what + id + ".png") != null, "");
                }
            }
        });
    }

    private static float took() {
        return com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id("faceless")).orElseThrow().passives().get(0).onTakeDamage(sp, sp.damageSources().generic(), 10);
    }
}
