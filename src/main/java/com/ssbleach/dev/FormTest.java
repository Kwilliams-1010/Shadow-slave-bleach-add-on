package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.Clash;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Forms;
import com.ssbleach.zanpakuto.Forms.Form;
import com.ssbleach.zanpakuto.Moves;
import com.ssbleach.zanpakuto.Release;
import com.ssbleach.zanpakuto.Scenes;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;

/** What's past a Bankai. Left out of the jar. */
final class FormTest {
    private FormTest() {
    }

    private static final List<Husk> FOES = new ArrayList<>();
    private static float before;
    private static final net.minecraft.server.level.ServerPlayer[] OTHER = {null};

    private static void foes(double... at) {
        FOES.clear();
        for (int i = 0; i < at.length; i++) {
            Husk h = EntityType.HUSK.create(level);
            h.moveTo(sp.getX() + at[i], sp.getY(), sp.getZ() + (i % 2 == 0 ? 0 : 0.8), 90, 0);
            h.setNoAi(true);
            h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            h.setHealth(1000);
            level.addFreshEntity(h);
            FOES.add(h);
        }
    }

    private static float lost(int i) {
        return 1000 - FOES.get(i).getHealth();
    }

    private static void as(Kin k, Rank r) {
        fresh();
        DevAccess.scenes(false);
        DevAccess.endForm(sp);
        DevAccess.release(sp, 0);
        DevAccess.formsRest(sp);
        DevAccess.giveHell(sp, false);
        DevAccess.restBankai(sp);
        Realms.kept(sp).getCompound("ssbleach").remove("omoshi"); // from the tests before these
        PlayerSoulApi.setAspect(sp, null);
        PlayerSoulApi.setRank(sp, r);
        Ladder.grant(sp, 7);
        PlayerSoulApi.setEssence(sp, 5000);
        KinProbe.become(sp, k);
        KinProbe.rested(sp);
        sp.removeAllEffects();
        sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.STORM, Style.FANG, 0));
        sp.setHealth(sp.getMaxHealth());
        sp.getAbilities().invulnerable = false;
        sp.setHealth(sp.getMaxHealth());
    }

    /** Nobody can hurt the one we test with, so this only asks. @return what would have got through */
    private static float blow(float amount) {
        return net.minecraftforge.common.ForgeHooks.onLivingDamage(sp, sp.damageSources().generic(), amount);
    }

    private static void pick(Form f) {
        DevAccess.pick(sp, f);
    }

    /** One of the four: whose it is, that it asks, what it does by itself, what it does when it's told to, and how long until the next. */
    private static void once(Form f) {
        Kin whose = f == Form.SAIGO ? Kin.REAPER : f == Form.HAKUYOKU ? Kin.WAKEFUL : f == Form.GATTAI ? Kin.BEARER : Kin.KEEPSAKER;
        String n = f.id();
        step(34, () -> {
            as(whose, Rank.SUPREME);
            Realms.kept(sp).getCompound("ssbleach").remove("toi");
            for (Form o : Form.values()) {
                DevAccess.give(sp, o, false);
            }
            check(n + " isn't anybody's before the end", !Forms.has(sp, f), "");
            Realms.mark(sp, "toi");
            check(n + " is theirs after it, and nobody else's", Forms.has(sp, f) && java.util.Arrays.stream(Form.values()).filter(o -> o.once() && Forms.has(sp, o)).count() == 1, "");
            foes(5, 7, 8);
            pick(f);
            sp.setHealth(10);
            check(n + " asks first", !Forms.press(sp) && Forms.on(sp) == null, "");
            check(n + " and then comes", Forms.press(sp) && Forms.on(sp) == f && Scenes.worn(sp) == Scenes.CALLINGS.length + 1 + f.ordinal(), Forms.on(sp));
            check(n + ": all of them, and stronger", sp.getHealth() >= sp.getMaxHealth() && sp.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1 && Clash.power(sp) > 0, sp.getHealth());
            check(n + ": wings", sp.getAbilities().mayfly == (f == Form.HAKUYOKU || f == Form.CHO), "");
            before = lost(0);
            FOES.get(0).setPos(sp.getX() + 5, sp.getY(), sp.getZ());
            FOES.get(1).setPos(sp.getX() + 7, sp.getY(), sp.getZ() + 0.8);
            FOES.get(2).setPos(sp.getX() + 8, sp.getY(), sp.getZ());
        });
        step(1, () -> {
            check(n + " doesn't need telling", lost(0) > before, before + " -> " + lost(0));
            sp.lookAt(EntityAnchorArgument.Anchor.EYES, FOES.get(0).position().add(0, 0.9, 0));
            before = lost(2);
        });
        step(72, () -> check(n + "'s great attack", Forms.press(sp), ""));
        step(3, () -> {
            check(n + "'s great attack lands", lost(2) > before + 90, before + " -> " + lost(2));
            DevAccess.endForm(sp);
            check(n + " is over, and not again for hours", Forms.on(sp) == null && Forms.rest(sp, f) > 200000 && Realms.done(sp, "form_once") && !sp.getAbilities().mayfly, Forms.rest(sp, f));
            check(n + ": the rest is remembered", !Forms.press(sp) && Forms.on(sp) == null, "");
        });
    }

    static void plan() {
        step(1, () -> { // as it is after everything else has been tested
            Realms.mark(sp, "omoshi");
            DevAccess.gather(false);
            PlayerSoulApi.setCooldown(sp, com.ssbleach.SsBleach.id("own_bankai"), 2000);
        });
        step(3, () -> {
            as(Kin.REAPER, Rank.SUPREME);
            check("a Reaper has no king in them", !Forms.has(sp, Form.VASTO_LORDE) && !Forms.has(sp, Form.SEGUNDA) && Forms.on(sp) == null, "");
            as(Kin.HOLLOW, Rank.ASCENDED);
            check("nor does a young Hollow", !Forms.has(sp, Form.VASTO_LORDE), "");
        });
        step(25, () -> {
            as(Kin.HOLLOW, Rank.SUPREME);
            foes(4, 6, 9);
            check("an old one has", Forms.has(sp, Form.VASTO_LORDE) && !Forms.has(sp, Form.SEGUNDA), "");
            float scratch = blow(sp.getMaxHealth() * 0.4f);
            check("it doesn't come for a scratch", Forms.on(sp) == null && scratch > 0, scratch);
            float got = blow(100000);
            check("dying brings it", got == 0 && Forms.on(sp) == Form.VASTO_LORDE && sp.getHealth() >= sp.getMaxHealth() * 0.55f, sp.getHealth() + " " + Forms.on(sp));
            check("with a world of its own", Scenes.worn(sp) == Scenes.CALLINGS.length + 1 && Clash.open(sp) && Scenes.color(Scenes.worn(sp)) == Form.VASTO_LORDE.color, Scenes.worn(sp));
            check("and it's stronger", sp.getAttributeValue(Attributes.ARMOR) >= 10 && Clash.power(sp) > 0, sp.getAttributeValue(Attributes.ARMOR));
        });
        step(24, () -> {
            check("it claws at whoever's near by itself", lost(0) > 0, lost(0));
            before = lost(2);
            check("the key makes it roar", Forms.press(sp), "");
        });
        step(3, () -> check("all the way down the line", lost(2) > before + 60, before + " -> " + lost(2)));
        step(3, () -> {
            check("not twice in a row", !Forms.press(sp), "");
            DevAccess.endForm(sp);
            check("and then it's over, and that was tiring", Forms.on(sp) == null && Scenes.worn(sp) == 0 && sp.hasEffect(MobEffects.WEAKNESS), "");
            check("it's remembered", Realms.done(sp, "form") && Realms.done(sp, "form_vasto_lorde"), "");
            check("it has to rest", Forms.rest(sp, Form.VASTO_LORDE) > 9000, Forms.rest(sp, Form.VASTO_LORDE));
            as(Kin.BEARER, Rank.SUPREME);
            check("a Maskbearer has one too", Forms.has(sp, Form.VASTO_LORDE), "");
            check("and it comes for them", blow(100000) == 0 && Forms.on(sp) == Form.VASTO_LORDE, "");
        });
        step(30, () -> {
            as(Kin.REAPER, Rank.SUPREME);
            DevAccess.giveHell(sp, true);
            foes(5, 7);
            check("Hell's comes when it's called", Forms.press(sp) && Forms.on(sp) == Form.HELL && Scenes.worn(sp) == Scenes.CALLINGS.length + 2, Forms.on(sp));
            check("nothing's too hot", net.minecraftforge.common.ForgeHooks.onPlayerAttack(sp, sp.damageSources().lava(), 10) == false && net.minecraftforge.common.ForgeHooks.onPlayerAttack(sp, sp.damageSources().generic(), 10), "");
        });
        step(16, () -> {
            check("chains bring them closer", lost(0) > 0, lost(0));
            before = lost(1);
            sp.setHealth(30);
            check("hooks", Forms.press(sp), "");
        });
        step(40, () -> {
            check("out of the ground, for everybody", lost(1) > before + 40, before + " -> " + lost(1));
            sp.setHealth(20);
            sp.heal(10);
            check("it costs something: they heal badly", Math.abs(sp.getHealth() - 24) < 0.01f, sp.getHealth());
        });
        step(95, () -> {
            FOES.forEach(net.minecraft.world.entity.Entity::discard);
            var rival = new net.minecraftforge.common.util.FakePlayer(level, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("33333333-2222-3333-4444-555555555555"), "Other")) {
                @Override
                public boolean canHarmPlayer(net.minecraft.world.entity.player.Player p) {
                    return true;
                }
            };
            sp.setHealth(sp.getMaxHealth());
            ClashTest.own(rival, Element.ICE, Rank.TRANSCENDENT, 1, 6);
            DevAccess.clashNow(sp);
            check("a form pushes against a Bankai", DevAccess.clash(sp, rival) && DevAccess.clashState(sp) == 1, Clash.power(sp) + " / " + Clash.power(rival));
            OTHER[0] = rival;
        });
        step(30, () -> check("and goes through it", !Clash.open(OTHER[0]) && Forms.on(sp) == Form.HELL, Forms.on(sp)));
        step(3, () -> {
            as(Kin.UNMASKED, Rank.SUPREME);
            foes(8, 9, 12);
            check("the second mask is under the first", Forms.has(sp, Form.SEGUNDA) && !Forms.press(sp), "");
            check("so that one goes first", Kindred.power(sp) && Kindred.released(sp), "");
        });
        step(24, () -> {
            check("and then this", Forms.press(sp) && Forms.on(sp) == Form.SEGUNDA, Forms.on(sp));
            check("with wings", sp.getAbilities().mayfly, "");
        });
        step(14, () -> {
            check("feathers fall", lost(0) > 0, lost(0));
            sp.lookAt(EntityAnchorArgument.Anchor.EYES, FOES.get(0).getBoundingBox().getCenter());
            before = lost(0);
            check("the spear is thrown", Forms.press(sp), "");
        });
        step(3, () -> check("and it lands", lost(0) > before + 90, before + " -> " + lost(0)));
        step(3, () -> {
            DevAccess.endForm(sp);
            check("and the wings go", !sp.getAbilities().mayfly && Forms.on(sp) == null, "");
            as(Kin.REAPER, Rank.SUPREME);
            DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem()));
            DevAccess.giveHell(sp, true);
            check("a Bankai's already enough", Release.inBankai(sp) && !Forms.press(sp) && Forms.on(sp) == null, "");
        });
        step(8, () -> { // the way it really comes
            as(Kin.REAPER, Rank.SUPREME);
            DevAccess.gather(true);
            DevAccess.scenes(true);
            Scenes.want(sp, true);
            DevAccess.giveHell(sp, true);
            check("it grows over them with no scene", Forms.press(sp) && Forms.coming(sp) && !Scenes.in(sp) && Scenes.worn(sp) == Scenes.CALLINGS.length + 2 && sp.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 0.5, Forms.on(sp));
            check("and the key waits until it has", !Forms.press(sp), "");
        });
        step(16, () -> check("it isn't there yet", Forms.coming(sp), ""));
        step(24, () -> {
            check("and then it is, in under a second", !Forms.coming(sp) && Forms.on(sp) == Form.HELL && sp.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1, Forms.on(sp));
            DevAccess.endForm(sp);
            DevAccess.scenes(false);
            as(Kin.HOLLOW, Rank.SUPREME);
            check("the same for the one that comes by itself", blow(100000) == 0 && Forms.coming(sp) && blow(100000) == 0, "");
        });
        step(22, () -> {
            check("which keeps them alive until it's there, and after", Forms.on(sp) == Form.VASTO_LORDE && !Forms.coming(sp) && sp.isAlive(), sp.getHealth());
            DevAccess.endForm(sp);
            DevAccess.gather(false);
        });
        for (Form f : Form.values()) { // the four that come once
            if (f.once()) {
                once(f);
            }
        }
        step(2, () -> {
            as(Kin.REAPER, Rank.SUPREME);
            DevAccess.give(sp, Form.SAIGO, true);
            DevAccess.sure(sp);
            Forms.press(sp);
            DevAccess.endForm(sp);
            check("the last shape leaves a silent sword", Forms.silent(sp) > 11000 && !Release.inShikai(sp), Forms.silent(sp));
        });
        step(8, () -> {
            Moves.press(sp, Moves.KEY_SHIKAI);
            check("it doesn't answer", !Release.inShikai(sp), "");
            DevAccess.formsRest(sp);
        });
        step(3, () -> {
            Moves.press(sp, Moves.KEY_SHIKAI);
            check("until it does", Release.inShikai(sp), "");
        });
        step(3, () -> { // and the slow one
            as(Kin.UNMASKED, Rank.SUPREME);
            DevAccess.gather(true);
            Realms.mark(sp, "toi");
            DevAccess.give(sp, Form.CHO, true);
            pick(Form.CHO);
            DevAccess.sure(sp);
            sp.setHealth(20);
            check("the butterfly spins something first", Forms.press(sp) && Forms.coming(sp) && Forms.on(sp) == Form.CHO, Forms.on(sp));
        });
        step(60, () -> {
            float through = net.minecraftforge.common.ForgeHooks.onLivingHurt(sp, sp.damageSources().generic(), 100);
            check("hardly anything gets in", through < 9, through);
        });
        step(50, () -> check("it heals in there", Forms.coming(sp) && sp.getHealth() > 40, sp.getHealth()));
        step(3, () -> {
            check("and then it opens", !Forms.coming(sp) && Forms.on(sp) == Form.CHO && sp.getAbilities().mayfly && sp.getHealth() >= sp.getMaxHealth(), Forms.on(sp));
            DevAccess.endForm(sp);
            DevAccess.gather(false);
            Realms.kept(sp).getCompound("ssbleach").remove("toi");
            for (Form f : Form.values()) {
                DevAccess.give(sp, f, false);
            }
        });
        step(3, () -> {
            as(Kin.REAPER, Rank.SUPREME);
            FOES.clear();
        });
    }
}
