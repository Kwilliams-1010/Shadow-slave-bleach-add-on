package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.Kindred;
import com.ssbleach.kin.Mastery;
import com.ssbleach.magic.Spell;
import com.ssbleach.magic.Spells;
import com.ssbleach.realm.Ladder;
import com.ssbleach.rematch.Rematches;
import com.ssbleach.squad.Squad;
import com.ssbleach.squad.SquadProbe;
import com.ssbleach.squad.Squads;
import com.ssbleach.zanpakuto.Bond;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Forms;

/** An operator's word. Left out of the jar. */
final class AdminTest {
    private AdminTest() {
    }

    private static int run(String line, int level) {
        try {
            return sp.server.getCommands().getDispatcher().execute(line, sp.createCommandSourceStack().withPermission(level));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            return -1;
        }
    }

    private static int run(String line) {
        return run(line, 2);
    }

    private static String at() {
        return Squads.honour(sp) + " " + Squads.seat(sp);
    }

    static void plan() {
        step(3, () -> {
            fresh();
            sp.setHealth(sp.getMaxHealth());
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            SquadProbe.leave(sp);
            SquadProbe.tag(sp).putInt("honour", 0);
            check("nobody but an operator", run("bleach honor add @s 50", 0) == -1, "");
            check("help", run("bleach") == 1 && run("bleach help") == 1, "");
            check("honor without a squad is kept", run("bleach honor add @s 130") == 1 && Squads.honour(sp) == 130 && Squads.seat(sp) == 0, at());
            check("and counts when they join", run("bleach squad @s gate") == 1 && Squads.of(sp) == Squad.GATE && Squads.seat(sp) == 2, at());
            check("adding it raises them", run("bleach honor add @s 140") == 1 && Squads.honour(sp) == 270 && Squads.seat(sp) == 3, at());
            check("taking it lowers them", run("bleach honor take @s 200") == 1 && Squads.honour(sp) == 70 && Squads.seat(sp) == 1, at());
            check("never under nothing", run("bleach honor take @s 5000") == 1 && Squads.honour(sp) == 0 && Squads.seat(sp) == 0, at());
            check("or exactly", run("bleach honor set @s 460") == 1 && Squads.honour(sp) == 460 && Squads.seat(sp) == 4, at());
            check("captain by name", run("bleach seat @s captain") == 1 && Squads.seat(sp) == Squads.CAPTAIN && Squads.honour(sp) == 700, at());
            check("another squad, the same seat", run("bleach squad @s road") == 1 && Squads.of(sp) == Squad.ROAD && Squads.seat(sp) == 5 && Squads.honour(sp) == 700, at());
            check("and down again", run("bleach seat @s fifth") == 1 && Squads.seat(sp) == 2 && Squads.honour(sp) == 120, at());
            check("out", run("bleach squad @s none") == 1 && Squads.of(sp) == null && run("bleach seat @s captain") == 0, at());
            check("a race", run("bleach race @s hollow") == 1 && Kindred.of(sp) == Kin.HOLLOW, Kindred.of(sp));
            check("and its deeds", run("bleach deeds @s") == 1 && Kindred.master(sp), "");
            check("the story", run("bleach story @s 4") == 1 && Ladder.chapter(sp) >= 4, Ladder.chapter(sp));
            check("a mask", run("bleach mask @s 3") == 1 && Mastery.level(sp) == 3, Mastery.level(sp));
            check("a spell by heart", run("bleach spell master @s " + Spell.values()[0].id()) == 1 && Spells.level(sp, Spell.values()[0]) == Spell.BY_HEART, "");
            check("every spell", run("bleach spell learn @s all") == 1 && java.util.Arrays.stream(Spell.values()).allMatch(s -> Spells.knows(sp, s)), "");
            check("rematches", run("bleach rematch @s 3") == 1 && Rematches.best(sp, 0) == 3 && Rematches.open(sp, 0) == 4, Rematches.best(sp, 0));
            check("a form", run("bleach form give @s segunda") == 1 && Forms.has(sp, Forms.Form.SEGUNDA) && run("bleach form take @s segunda") == 1 && !Forms.has(sp, Forms.Form.SEGUNDA), "");
        });
        step(20, () -> {
            DevAccess.realBlade(sp);
            check("a blade", run("bleach blade @s 6 3") == 1 && Bond.stands(sp) == 63, Bond.stands(sp));
        });
        step(5, () -> {
            check("it stays that way, whatever the story says", Bond.stands(sp) == 63, Bond.stands(sp));
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_bankai"), 2000);
            check("nothing rests", run("bleach rest @s") == 1 && PlayerSoulApi.cooldown(sp, SsBleach.id("own_bankai")) == 0, PlayerSoulApi.cooldown(sp, SsBleach.id("own_bankai")));
            check("info", run("bleach info @s") == 1, "");
            run("bleach squad @s gate");
            check("all of it", run("bleach max @s") == 1 && Ladder.chapter(sp) == 7 && Bond.stands(sp) == 85 && Squads.seat(sp) == 5 && Rematches.best(sp, 2) == 5 && Forms.has(sp, Forms.Form.HELL), Bond.stands(sp) + " " + at());
            check("and rematches can be taken back", run("bleach rematch @s 0") == 1 && Rematches.best(sp, 2) == 0, Rematches.best(sp, 2));
        });
    }
}
