package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.item.ModItems;
import com.ssbleach.magic.Spell;
import com.ssbleach.magic.SpellProbe;
import com.ssbleach.magic.Spells;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Spells. Left out of the jar. */
final class SpellTest {
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final float HP = 160;
    private static float a, b;
    private static net.minecraft.world.entity.projectile.Arrow arrow;

    private SpellTest() {
    }

    private static LivingEntity husk(double x, double z, double health) {
        Husk h = EntityType.HUSK.create(level);
        h.goalSelector.removeAllGoals(g -> true);
        h.targetSelector.removeAllGoals(g -> true);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        h.setHealth((float) health);
        h.moveTo(0.5 + x, 200, 0.5 + z, 90, 0);
        level.addFreshEntity(h);
        FOES.add(h);
        return h;
    }

    private static void stage() {
        com.ssbleach.combat.Ongoing.stop(sp, null);
        fresh();
        FOES.clear();
        SpellProbe.rest(sp);
        PlayerSoulApi.setEssence(sp, 100000);
        for (double[] p : new double[][]{{6, 0}, {7.5, 1.6}, {7.5, -1.6}, {9.5, 0.6}}) {
            husk(p[0], p[1], HP);
        }
    }

    private static float hurt() {
        float t = 0;
        for (LivingEntity e : FOES) {
            t += HP - Math.max(0, e.getHealth());
        }
        return t;
    }

    static void plan() {
        step(2, () -> {
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            sp.getInventory().clearContent();
            SpellProbe.forget(sp);
            Realms.kept(sp).getCompound("ssbleach").remove("spell");
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            check("nothing's known to begin with, or can be said", !Spells.begin(sp, 0) && !Spells.saying(sp) && !Spells.cast(sp, true), "");
            check("nor what isn't there", !Spells.begin(sp, 99) && !Spells.begin(sp, -1), "");
            var p = Spells.shelf(sp, null);
            check("a Dormant finds three on the shelf", p.options().size() == 4, p.options());
            check("and can't take the others", Spells.picked(sp, "learn_night") != null && !Spells.knows(sp, Spell.NIGHT), "");
            Spells.picked(sp, "learn_needle");
            check("the first is free", Spells.knows(sp, Spell.NEEDLE) && Realms.done(sp, "spell"), "");
            Spells.picked(sp, "learn_stay");
            check("the second isn't", !Spells.knows(sp, Spell.STAY), "");
            sp.getInventory().add(new ItemStack(ModItems.MASK_SHARD.get(), 5));
            sp.getInventory().add(new ItemStack(ModItems.REISHI_DUST.get(), 5));
            Spells.picked(sp, "learn_stay");
            check("but can be paid for", Spells.knows(sp, Spell.STAY) && sp.getInventory().countItem(ModItems.MASK_SHARD.get()) == 1 && sp.getInventory().countItem(ModItems.REISHI_DUST.get()) == 1, "");
            check("nonsense isn't answered", Spells.picked(sp, "learn_") != null && Spells.picked(sp, "junk") == null, "");
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            for (Spell s : Spell.values()) {
                if (!Spells.knows(sp, s)) {
                    SpellProbe.learn(sp, s);
                }
            }
            check("knowing isn't enough without the rank", !Spells.begin(sp, Spell.NIGHT.ordinal()), "");
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
        });
        // muttered and said
        step(3, () -> {
            stage();
            Spells.begin(sp, Spell.NEEDLE.ordinal());
            check("saying it slows them", Spells.saying(sp) && sp.getAttributeValue(Attributes.MOVEMENT_SPEED) < sp.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), sp.getAttributeValue(Attributes.MOVEMENT_SPEED));
            float had = PlayerSoulApi.essence(sp);
            check("let go at once, it works", Spells.cast(sp, true) && PlayerSoulApi.essence(sp) < had && !Spells.saying(sp), PlayerSoulApi.essence(sp));
            check("and rests", !Spells.begin(sp, Spell.NEEDLE.ordinal()) && SpellProbe.resting(sp, Spell.NEEDLE) == 50, "");
            check("muttering teaches nothing", SpellProbe.casts(sp, Spell.NEEDLE) == 0, "");
            a = FOES.get(0).getMaxHealth() - FOES.get(0).getHealth();
        });
        step(20, () -> {
            stage();
            Spells.begin(sp, Spell.NEEDLE.ordinal());
        });
        step(2, () -> {
            Spells.cast(sp, true);
            b = FOES.get(0).getMaxHealth() - FOES.get(0).getHealth();
            check("said in full, it's twice as strong", b > a * 1.85 && b < a * 2.1 && a > 0, a + " " + b);
            check("and it counts", SpellProbe.casts(sp, Spell.NEEDLE) == 1, "");
            stage();
            SpellProbe.casts(sp, Spell.NEEDLE, 119);
            Spells.begin(sp, Spell.NEEDLE.ordinal());
        });
        step(16, () -> { });
        step(2, () -> {
            Spells.cast(sp, true);
            check("often enough, and it's known by heart", Spells.level(sp, Spell.NEEDLE) == 5 && Realms.done(sp, "by_heart"), SpellProbe.casts(sp, Spell.NEEDLE));
            stage();
            Spells.begin(sp, Spell.NEEDLE.ordinal());
            Spells.cast(sp, true);
            check("and then it needn't be said", HP - FOES.get(0).getHealth() > b * 1.2, HP - FOES.get(0).getHealth());
            stage();
            PlayerSoulApi.setEssence(sp, 1);
            check("not without essence", !Spells.begin(sp, Spell.LANTERN.ordinal()), "");
            stage();
            Spells.begin(sp, Spell.LANTERN.ordinal());
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(sp, sp.damageSources().generic(), sp.getMaxHealth() * 0.05f));
            check("a scratch doesn't stop them", Spells.saying(sp), "");
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(sp, sp.damageSources().generic(), sp.getMaxHealth() * 0.3f));
            check("a hard blow does", !Spells.saying(sp) && !Spells.cast(sp, true) && SpellProbe.resting(sp, Spell.LANTERN) == 0, "");
        });
        // the ones that hurt
        int[] takes = {2, 40, 40, 40, 36, 66};
        for (Spell s : new Spell[]{Spell.NEEDLE, Spell.LANTERN, Spell.STRING, Spell.WIND, Spell.MOONS, Spell.NIGHT}) {
            said(s, takes[s.ordinal()], () -> {
                long n = FOES.stream().filter(e -> e.getHealth() < HP - 1).count();
                check(s.id() + " hurts them", n >= (s == Spell.NEEDLE ? 1 : 3), n + " for " + hurt());
            });
        }
        said(Spell.STAY, 8, () -> check("stay holds one", FOES.stream().filter(e -> e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)).count() == 1, ""));
        said(Spell.KNOTS, 4, () -> {
            float had = FOES.get(2).getHealth();
            FOES.get(0).invulnerableTime = 0;
            FOES.get(0).hurt(sp.damageSources().playerAttack(sp), 20);
            check("knots share it out", FOES.get(2).getHealth() < had - 3 && FOES.get(0).getHealth() < HP - 15, FOES.get(0).getHealth() + " " + FOES.get(2).getHealth());
        });
        said(Spell.WALL, 6, () -> {
            arrow = new net.minecraft.world.entity.projectile.Arrow(level, 8, 201.2, 0.5);
            arrow.setOwner(FOES.get(0));
            arrow.setDeltaMovement(-1.2, 0.05, 0);
            arrow.setNoGravity(true);
            level.addFreshEntity(arrow);
        });
        step(6, () -> { });
        step(2, () -> check("the wall stops an arrow", arrow.isRemoved() && arrow.getX() > 2, arrow.position()));
        said(Spell.CHAINS, 16, () -> check("the chain brings one in", FOES.stream().anyMatch(e -> e.distanceTo(sp) < 4), FOES.stream().map(e -> e.distanceTo(sp) + " max " + e.getMaxHealth() + " has " + e.getHealth() + " moving " + e.getDeltaMovement()).toList()));
        said(Spell.PILLARS, 24, () -> check("pillars hold all of them", FOES.stream().filter(e -> e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && e.getHealth() < HP - 1).count() >= 3, hurt()));
        step(2, () -> {
            stage();
            sp.teleportTo(5, 200, 0.5);
        });
        say(Spell.GATE);
        step(30, () -> Spells.cast(sp, true));
        step(2, () -> {
            check("the gate puts them out", FOES.stream().allMatch(e -> e.distanceTo(sp) > 5), FOES.stream().map(e -> e.distanceTo(sp)).toList());
            var h = new net.minecraftforge.event.entity.living.LivingHurtEvent(sp, sp.damageSources().generic(), 10);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(h);
            check("and it's safer inside", h.getAmount() < 6, h.getAmount());
            com.ssbleach.combat.Ongoing.stop(sp, null);
            h = new net.minecraftforge.event.entity.living.LivingHurtEvent(sp, sp.damageSources().generic(), 10);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(h);
            check("while it lasts", h.getAmount() > 9.9, h.getAmount());
        });
        step(2, () -> {
            stage();
            sp.setHealth(5);
        });
        say(Spell.HANDS);
        step(2, () -> {
            Spells.cast(sp, true);
            check("hands mend", sp.getHealth() > 10, sp.getHealth());
            stage();
            sp.setHealth(5);
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200));
        });
        say(Spell.MORNING);
        step(2, () -> {
            Spells.cast(sp, true);
            check("morning mends, and clears", sp.getHealth() > 9 && !sp.hasEffect(MobEffects.POISON) && sp.hasEffect(MobEffects.REGENERATION), sp.getHealth());
            fresh();
            SpellProbe.rest(sp);
            Spells.begin(sp, Spell.STAY.ordinal());
            float had = PlayerSoulApi.essence(sp);
            check("with nobody there it costs nothing", !Spells.cast(sp, true) && PlayerSoulApi.essence(sp) == had && SpellProbe.resting(sp, Spell.STAY) == 0, "");
            FOES.clear();
            SpellProbe.forget(sp);
            sp.removeAllEffects();
        });
    }

    private static void say(Spell s) {
        step(s.chant + 3, () -> Spells.begin(sp, s.ordinal()));
    }

    private static void said(Spell s, int after, Runnable then) {
        step(2, SpellTest::stage);
        say(s);
        step(after, () -> check(s.id() + " can be cast", Spells.cast(sp, true), ""));
        step(2, then);
    }
}
