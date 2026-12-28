package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.realm.Ladder;
import com.ssbleach.zanpakuto.Arts;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Manifest;
import com.ssbleach.zanpakuto.Moves;
import com.ssbleach.zanpakuto.Release;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** What each key does. Left out of the jar. */
final class MoveTest {
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final float HP = 900;

    private MoveTest() {
    }

    private static void husk(double x, double z) {
        var h = EntityType.HUSK.create(level);
        h.goalSelector.removeAllGoals(g -> true);
        h.targetSelector.removeAllGoals(g -> true);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
        h.setHealth(HP);
        h.moveTo(0.5 + x, 200, 0.5 + z, 90, 0);
        level.addFreshEntity(h);
        FOES.add(h);
    }

    private static void stage(int out) {
        com.ssbleach.combat.Ongoing.stop(sp, null);
        fresh();
        FOES.clear();
        sp.removeAllEffects();
        DevAccess.restMoves(sp);
        DevAccess.restBankai(sp);
        DevAccess.release(sp, out);
        PlayerSoulApi.setEssence(sp, 100000);
        for (double[] p : new double[][]{{3.4, 0}, {5, 1.4}, {5, -1.4}, {7.5, 0.4}}) {
            husk(p[0], p[1]);
        }
    }

    /** Nobody can really hurt a player who isn't there, so this only asks whether it would get through. */
    private static boolean lands(int who) {
        return net.minecraftforge.common.ForgeHooks.onPlayerAttack(sp, level.damageSources().mobAttack(FOES.get(who)), 12);
    }

    private static float hurt() {
        float t = 0;
        for (LivingEntity e : FOES) {
            t += HP - Math.max(0, e.getHealth());
        }
        return t;
    }

    private static void hold(ItemStack s) {
        sp.setItemInHand(InteractionHand.MAIN_HAND, s);
    }

    /** One move: it goes, it's paid for, it rests, and it hurts somebody. */
    private static void one(String name, int slot, int wait, java.util.function.Supplier<ItemStack> blade, int out) {
        step(1, () -> {
            stage(0);
            hold(blade.get());
            if (out == 2) {
                check(name + ": Bankai", DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem())), "");
            } else if (out == 1) {
                check(name + ": Shikai", DevAccess.toggle(sp) && Release.inShikai(sp), "");
            }
        });
        step(wait, () -> {
            double[][] at = {{3.4, 0}, {5, 1.4}, {5, -1.4}, {7.5, 0.4}};
            for (int i = 0; i < 4; i++) { // waking it has pushed them about
                FOES.get(i).setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                FOES.get(i).moveTo(0.5 + at[i][0], 200, 0.5 + at[i][1], 90, 0);
            }
            float had = PlayerSoulApi.essence(sp);
            boolean went = Moves.use(sp, slot);
            check(name + " goes", went && PlayerSoulApi.essence(sp) < had, PlayerSoulApi.essence(sp));
            check(name + " rests", !Moves.use(sp, slot), "");
        });
        step(1, () -> check(name + " hurts", hurt() > 5, FOES.stream().map(e -> Math.round(HP - e.getHealth())).toList()));
    }

    static void plan() {
        step(2, () -> {
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            sp.getInventory().clearContent();
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            PlayerSoulApi.setAspect(sp, null);
            DevAccess.scenes(false);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            Ladder.grant(sp, 7);
            stage(0);
            hold(ItemStack.EMPTY);
            check("without a blade, nothing", !Moves.use(sp, 0) && !DevAccess.toggle(sp), "");
            hold(DevAccess.bladeOf(sp, Element.STONE, Style.LASH, 0));
            check("asleep there are two moves and no more", Moves.set(0).size() == 2 && !Moves.use(sp, 2) && !Moves.use(sp, -1) && !Moves.use(sp, 99), "");
            check("right-click does nothing", sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND).getResult() == net.minecraft.world.InteractionResult.PASS && !Release.inShikai(sp) && hurt() == 0, "");
            sp.setShiftKeyDown(true);
            check("nor sneaking", sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND).getResult() == net.minecraft.world.InteractionResult.PASS && !Release.inBankai(sp), "");
            sp.setShiftKeyDown(false);
            check("the key wakes it", DevAccess.toggle(sp) && Release.inShikai(sp) && DevAccess.released(sp.getMainHandItem()) == 1, "");
            check("and puts it back to sleep", DevAccess.toggle(sp) && !Release.inShikai(sp) && DevAccess.released(sp.getMainHandItem()) == 0, "");
            DevAccess.toggle(sp);
            check("Bankai has a key", DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem())) && Moves.state(sp) == Moves.BANKAI, "");
            check("Shikai's does nothing meanwhile", !DevAccess.toggle(sp) && Release.inBankai(sp), "");
            long[] v = Moves.look(sp);
            check("their screen is told", v[0] == 2 && v.length == 12 && v[2] == 31 && v[5] > level.getGameTime() + 500 && v[4] > 0, java.util.Arrays.toString(v));
            DevAccess.release(sp, 1);
            Ladder.grant(sp, 0);
            var done = com.ssbleach.realm.Realms.kept(sp).getCompound("ssbleach").copy();
            com.ssbleach.realm.Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            check("before the story, only its style", Moves.look(sp)[2] == 1 && !Moves.use(sp, 3), Moves.look(sp)[2]);
            com.ssbleach.realm.Realms.kept(sp).put("ssbleach", done);
            Ladder.grant(sp, 7);
            PlayerSoulApi.setRank(sp, Rank.AWAKENED);
            check("nor before the rank", Moves.look(sp)[2] == 3 && !Moves.use(sp, 3), Moves.look(sp)[2]);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
        });
        // a turned blade
        step(6, () -> {
            stage(0);
            check("a blade can be turned", Moves.use(sp, 1) && DevAccess.guarding(sp), "");
            check("and what comes from the front stops there", !lands(0) && !DevAccess.guarding(sp), "");
            check("once", lands(0), "");
        });
        step(1, () -> check("they get one back", hurt() > 5, hurt()));
        step(1, () -> {
            stage(0);
            husk(-3, 0);
            Moves.use(sp, 1);
            check("not from behind", lands(4), "");
        });
        one("first step", 0, 2, () -> DevAccess.bladeOf(sp, Element.STONE, Style.FANG, 0), 0);
        for (Element e : Element.values()) {
            one("second of " + e, 3, 84, () -> DevAccess.bladeOf(sp, e, Style.FANG, 0), 1);
        }
        for (Manifest m : Manifest.values()) {
            for (int k = 0; k < 2; k++) {
                one(m + " " + k, k, 76, () -> DevAccess.bladeFor(sp, Element.values()[m.ordinal() * 2], m), 2);
            }
        }
        for (Element e : Element.values()) {
            for (int k = 0; k < 2; k++) {
                one("deep " + e + " " + k, 2 + k, 64, () -> DevAccess.bladeFor(sp, e, Manifest.CROWN), 2);
            }
        }
        step(44, () -> { // the last one ends it
            stage(0);
            hold(DevAccess.bladeFor(sp, Element.STORM, Manifest.HOST));
            DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem()));
        });
        step(100, () -> check("the fifth is its last act", Moves.use(sp, 4), ""));
        step(1, () -> {
            check("and that's the end of it", !Release.inBankai(sp) && hurt() > 20, hurt());
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            stage(0);
            hold(DevAccess.bladeFor(sp, Element.ICE, Manifest.GIANT));
            DevAccess.aceRested(sp);
            check("a true Bankai has them too", com.ssbleach.zanpakuto.Ace.use(sp) && Moves.look(sp)[1] == 1 && Moves.use(sp, 0) && Moves.use(sp, 2), "");
        });
        step(60, () -> { });
        step(110, () -> check("and its fifth is the last blow", Moves.use(sp, 4), ""));
        step(1, () -> {
            check("which ends it", !com.ssbleach.zanpakuto.Ace.on(sp), "");
            stage(0);
            sp.removeAllEffects();
            DevAccess.aceRested(sp);
            DevAccess.restBankai(sp);
            com.ssbleach.kin.KinProbe.forget(sp);
            sp.getInventory().clearContent();
            com.ssbleach.combat.Ongoing.stop(sp, null);
        });
    }
}
