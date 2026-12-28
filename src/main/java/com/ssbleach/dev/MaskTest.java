package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.ichigo.HollowState;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.kin.Mastery;
import com.ssbleach.realm.Realms;
import net.minecraft.world.effect.MobEffects;

/** Getting used to a mask. Left out of the jar. */
final class MaskTest {
    private static final float[] F = new float[4];

    private MaskTest() {
    }

    private static boolean press() {
        sp.setShiftKeyDown(true);
        boolean ok = Kindred.power(sp);
        sp.setShiftKeyDown(false);
        return ok;
    }

    private static void hit(float share) {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(sp, sp.damageSources().generic(), sp.getMaxHealth() * share));
    }

    static void plan() {
        step(105, () -> {
            fresh();
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            sp.setInvulnerable(true);
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            KinProbe.become(sp, Kin.BEARER);
            KinProbe.mask(sp, 1);
            KinProbe.maskRested(sp);
            PlayerSoulApi.setEssence(sp, 200);
            check("a new mask stays on for 15 seconds", Mastery.level(sp) == 1 && Mastery.lasts(sp) == 300, Mastery.lasts(sp));
            check("it goes on", press() && Kindred.masked(sp), "");
        });
        step(1, () -> {
            int w = Mastery.worn(sp);
            check("wearing it is counted, by the second", w >= 4 && w <= 6, w);
            check("and it already lasts a bit longer", Mastery.lasts(sp) > 300 && Mastery.lasts(sp) < 330, Mastery.lasts(sp));
            Hollow h = ModEntities.LESSER_HOLLOW.get().create(level);
            h.setNoAi(true);
            h.moveTo(sp.getX() + 2, sp.getY(), sp.getZ(), 0, 0);
            level.addFreshEntity(h);
            h.hurt(sp.damageSources().playerAttack(sp), 100000);
            check("a defeated enemy is worth five seconds", Mastery.worn(sp) == w + 5, Mastery.worn(sp));
            press();
            check("it comes off", !Kindred.masked(sp), "");
        });
        step(45, () -> F[0] = Mastery.worn(sp));
        step(1, () -> {
            check("nothing's learned with it off", Mastery.worn(sp) == F[0], F[0]);
            int[] want = {300, 600, 1200, 2400, 6000, 12000};
            boolean ok = true;
            int last = 0;
            for (int l = 1; l <= 6; l++) {
                KinProbe.mask(sp, l);
                ok &= Mastery.level(sp) == l && Mastery.lasts(sp) == want[l - 1] && Mastery.lasts(sp) > last;
                last = Mastery.lasts(sp);
            }
            check("each level lasts longer", ok && !Mastery.forever(sp), last);
            KinProbe.mask(sp, 6);
            KinProbe.maskRested(sp);
            PlayerSoulApi.setEssence(sp, 200);
            check("on once more", press(), "");
            KinProbe.wear(sp, 3000);
            check("two hours makes it theirs", Mastery.forever(sp) && Realms.done(sp, "mask_forever"), Mastery.worn(sp));
            KinProbe.wear(sp, 100);
            check("and that's as far as it goes", Mastery.worn(sp) == 7200, Mastery.worn(sp));
            Kindred.lend(sp, 100);
            net.minecraft.nbt.CompoundTag kept = Realms.kept(sp).getCompound("ssbleach_kin");
            check("it's on for good, even after an ultimate borrowed it", kept.getLong("mask") == Mastery.EVER, kept.getLong("mask"));
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(sp, false));
            check("and after dying", Kindred.masked(sp), "");
            PlayerSoulApi.setEssence(sp, 0);
            check("off and on again, for nothing and at once", press() && !Kindred.masked(sp) && press() && Kindred.masked(sp) && press(), PlayerSoulApi.essence(sp));
            press();
            KinProbe.mask(sp, 2);
            check("taking the mastery away takes the rest", Kindred.masked(sp) && kept.getLong("mask") < Mastery.EVER, "");
            KinProbe.become(sp, Kin.REAPER);
        });
        step(4, () -> { // it comes by itself
            fresh();
            KinProbe.become(sp, Kin.BEARER);
            KinProbe.mask(sp, 2);
            KinProbe.maskRested(sp);
            PlayerSoulApi.setEssence(sp, 0);
            sp.setHealth(sp.getMaxHealth());
            hit(0.2f);
            check("one blow doesn't bring the mask", !Kindred.masked(sp), "");
            sp.tickCount += 250;
            hit(0.2f);
            check("nor another, long after", !Kindred.masked(sp), "");
            hit(0.2f);
            check("two together do, for nothing", Kindred.masked(sp), PlayerSoulApi.essence(sp));
            press();
            hit(0.9f);
            check("but not before it's rested", !Kindred.masked(sp), "");
            KinProbe.maskRested(sp);
            sp.setHealth(sp.getMaxHealth() * 0.4f);
            hit(0.15f);
            check("when they're low, less will do", Kindred.masked(sp), "");
            KinProbe.become(sp, Kin.REAPER);
            hit(0.9f);
            check("a Reaper hasn't got one", !Kindred.masked(sp), "");
            sp.setHealth(sp.getMaxHealth());
            PlayerSoulApi.setAspect(sp, Ichigo.ASPECT);
            PlayerSoulApi.setSlotCooldown(sp, 3, 0);
            hit(0.4f);
            check("Ichigo's comes too", HollowState.masked(sp), "");
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setSlotCooldown(sp, 3, 0);
        });
        // the other mask
        step(8, () -> {
            fresh();
            PlayerSoulApi.setAspect(sp, Ichigo.ASPECT);
            KinProbe.mask(sp, 1);
            PlayerSoulApi.setEssence(sp, 100000);
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
            check("the Hollow Mask goes on", HollowState.masked(sp), "");
        });
        step(3, () -> {
            check("and doesn't rest until it's off", PlayerSoulApi.slotCooldown(sp, 3) == 0, PlayerSoulApi.slotCooldown(sp, 3));
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
            check("used again, it comes off", !HollowState.masked(sp), "");
        });
        step(6, () -> { });
        step(8, () -> {
            check("and then it rests", PlayerSoulApi.slotCooldown(sp, 3) > 800, PlayerSoulApi.slotCooldown(sp, 3));
            KinProbe.mask(sp, 7);
            PlayerSoulApi.setSlotCooldown(sp, 3, 0);
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
            sp.setHealth(sp.getMaxHealth() * 0.5f);
            F[1] = sp.getHealth();
        });
        step(420, () -> { });
        step(8, () -> {
            check("mastered, it's still on long after", HollowState.masked(sp), "");
            check("and eats nothing", sp.getHealth() >= F[1], F[1] + " -> " + sp.getHealth());
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
        });
        step(2, () -> {
            check("off, with no rest", !HollowState.masked(sp) && PlayerSoulApi.slotCooldown(sp, 3) == 0, PlayerSoulApi.slotCooldown(sp, 3));
            KinProbe.mask(sp, 1);
            sp.setInvulnerable(false);
            sp.removeEffect(MobEffects.WEAKNESS);
        });
    }
}
