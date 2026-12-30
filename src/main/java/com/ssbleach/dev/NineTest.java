package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.lore.LoreBooks;
import com.shadowslavemod.quest.QuestLoader;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Hitotsu;
import com.ssbleach.hollow.Kudaki;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.item.ModItems;
import com.ssbleach.nine.Gathered;
import com.ssbleach.nine.Hall;
import com.ssbleach.nine.Nine;
import com.ssbleach.nine.NineProbe;
import com.ssbleach.nine.Room;
import com.ssbleach.nine.Tenth;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Forms;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** The nine pieces: two places, two bosses, and what they leave. Left out of the jar. */
final class NineTest {
    private NineTest() {
    }

    private static final Set<Object> SEEN = new HashSet<>();
    private static final float[] F = new float[8];
    private static Husk foe;
    private static Hitotsu he;
    private static Kudaki it;
    private static final Vec3 AT = new Vec3(0.5, 0, 0.5);

    private static Husk husk(double x, double z) {
        Husk h = EntityType.HUSK.create(level);
        h.moveTo(sp.getX() + x, sp.getY(), sp.getZ() + z, 90, 0);
        h.setNoAi(true);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        h.setHealth(1000);
        level.addFreshEntity(h);
        return h;
    }

    private static Vec3 beside(double x) {
        return sp.position().add(x, 0, 0);
    }

    static void plan() {
        step(2, () -> {
            for (var r : List.of(Hall.LEVEL, Room.LEVEL)) {
                check(r.location() + " exists", sp.server.getLevel(r) != null, "");
            }
            for (String q : List.of("the_ones_who_walk", "nobody_sits_down", "who_was_many", "a_name_on_the_wall", "on_the_cloth", "further_down", "eight_things", "who_broke_it", "and_daughter", "what_it_wants", "settled", "again_then")) {
                check("quest " + q, QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("hitotsu/the_first_of_us", "kudaki/the_tenth", "kudaki/the_night_i_made_it", "crowded_hall/lunch", "crowded_hall/who_goes_where", "broken_room/house_rules", "broken_room/what_we_do_with_him")) {
                check("lore " + l, LoreBooks.get(SsBleach.id(l)) != null, "");
            }
            check("both of what they leave are Memories", MemoryApi.exists(Nine.FACES) && MemoryApi.exists(Nine.TENTH), "");
            for (var l : List.of(Hall.LOOT, Room.LOOT, SsBleach.id("entities/hitotsu"), SsBleach.id("entities/kudaki"))) {
                check("loot " + l, !sp.server.getLootData().getLootTable(l).equals(LootTable.EMPTY), "");
            }
            NineProbe.shapes((what, ok) -> check(what, ok, ""));
            var words = Language.getInstance();
            for (String k : List.of("talk.ssbleach.captain.line.4", "talk.ssbleach.gatekeeper.found", "talk.ssbleach.smith.bring", "talk.ssbleach.archivist.nine.all", "squad.ssbleach.line.brief", "squad.ssbleach.chained.brief", "squad.ssbleach.lost.past.field", "squad.ssbleach.begins.line", "squad.ssbleach.at.chained",
                    "rematch.ssbleach.twist.kudaki.1.say", "rematch.ssbleach.lesson.hitotsu.2", "form.ssbleach.cho.settled", "dimension.ssbleach.broken_room.piece.7", "entity.ssbleach.kudaki.last.1", "scene.ssbleach.says.hitotsu", "scene.ssbleach.boss.kudaki")) {
                check("words for " + k, words.has(k), k);
            }
        });
        doors();
        hitotsu();
        kudaki();
        left();
        paths();
    }

    private static void doors() {
        step(2, () -> {
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            var kept = Realms.kept(sp).getCompound("ssbleach").copy();
            Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            Ladder.grant(sp, 0);
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            check("the mask doesn't fit until the forest's king has gone", "item.ssbleach.intact_mask.king".equals(Ladder.shut(sp, Hall.LEVEL)), Ladder.shut(sp, Hall.LEVEL));
            Realms.mark(sp, "fisher");
            Realms.mark(sp, "king");
            PlayerSoulApi.setRank(sp, Rank.ASCENDED);
            check("or for anybody below Transcendent", "item.ssbleach.intact_mask.rank".equals(Ladder.shut(sp, Hall.LEVEL)), Ladder.shut(sp, Hall.LEVEL));
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            check("and then it does", Ladder.shut(sp, Hall.LEVEL) == null, "");
            check("but not from up here", "item.ssbleach.intact_mask.not_here".equals(Hall.refuses(sp)), Hall.refuses(sp));
            for (String s : List.of("zero", "meridian", "omoshi")) {
                Realms.mark(sp, s);
            }
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            check("the line stops at the bottom until Hitotsu is gone", "item.ssbleach.plumb_line.hall".equals(Ladder.shut(sp, Room.LEVEL)), Ladder.shut(sp, Room.LEVEL));
            Realms.mark(sp, "hitotsu");
            check("and then goes on", Ladder.shut(sp, Room.LEVEL) == null, "");
            check("none of it counts as a chapter", Ladder.chapter(sp) == 5, Ladder.chapter(sp));
            Realms.kept(sp).put("ssbleach", kept);
        });
    }

    private static void hitotsu() {
        step(4, () -> {
            fresh();
            foe = husk(-3, 0);
            sp.setPos(sp.getX() + 220, sp.getY(), sp.getZ());
            he = ModEntities.HITOTSU.get().create(level);
            he.moveTo(foe.getX() + 9, foe.getY(), foe.getZ(), 90, 0);
            he.setTarget(foe);
            level.addFreshEntity(he);
            SEEN.clear();
            F[0] = 0;
        });
        for (int i = 0; i < 170; i++) {
            int n = i;
            step(5, () -> {
                SEEN.add(he.state());
                F[0] += foe.getMaxHealth() - foe.getHealth();
                foe.setHealth(foe.getMaxHealth());
                he.setTarget(foe);
                if (n % 34 == 20) { // somebody who runs
                    foe.setPos(he.getX() + 12, foe.getY(), he.getZ());
                }
            });
        }
        step(1, () -> {
            check("Hitotsu claws, leaps, throws faces and burns", SEEN.containsAll(List.of(Hitotsu.Move.CLAWS, Hitotsu.Move.LEAP, Hitotsu.Move.FACES, Hitotsu.Move.CERO)) && F[0] > 150, SEEN + " " + F[0]);
            foe.setPos(he.getX() + 3, foe.getY(), he.getZ());
            he.now(Hitotsu.Move.CALL);
        });
        step(3, () -> { });
        step(1, () -> {
            check("he calls, and they come", he.meals().size() >= 4 && he.meals().stream().allMatch(h -> Nine.walking(h) && h.getTarget() == null), he.meals().size());
            F[1] = (float) he.meals().stream().mapToDouble(h -> h.distanceTo(he)).average().orElse(0);
        });
        step(30, () -> { });
        step(1, () -> {
            float now = (float) he.meals().stream().mapToDouble(h -> h.distanceTo(he)).average().orElse(0);
            check("they walk to him", now < F[1] - 1.5f, F[1] + " to " + now);
            List.copyOf(he.meals()).forEach(h -> h.hurt(level.damageSources().generic(), 100000));
        });
        step(4, () -> { });
        step(1, () -> {
            check("nobody gets there, and he falls over", he.state() == Hitotsu.Move.STARVE, he.state());
            F[2] = he.getHealth();
            he.invulnerableTime = 0;
            he.hurt(level.damageSources().magic(), 60);
            check("he feels more of it then", (F[2] - he.getHealth()) * com.ssbleach.hollow.Might.HITOTSU > 85, (F[2] - he.getHealth()) * com.ssbleach.hollow.Might.HITOTSU);
            he.setHealth(he.getMaxHealth() * 0.6f);
            F[2] = he.getHealth();
            he.now(Hitotsu.Move.CALL);
        });
        step(215, () -> { });
        step(12, () -> { });
        step(1, () -> {
            check("if they get there he's better for it", he.getHealth() > F[2] && he.state() != Hitotsu.Move.STARVE && he.meals().isEmpty(), F[2] + " to " + he.getHealth() + " " + he.state() + " " + he.meals().size());
            he.setHealth(he.getMaxHealth() * 0.3f);
            SEEN.clear();
        });
        for (int i = 0; i < 80; i++) {
            step(5, () -> {
                SEEN.add(he.state());
                foe.setHealth(foe.getMaxHealth());
                he.setTarget(foe);
            });
        }
        step(1, () -> {
            check("below half, hands come up", SEEN.contains(Hitotsu.Move.CROWD), SEEN);
            he.hurt(level.damageSources().genericKill(), 1e6f);
            check("and he can be beaten", !he.isAlive() && he.state() == Hitotsu.Move.DYING, he.state());
        });
        step(Hitotsu.DYING + 8, () -> { });
        step(1, () -> {
            check("nothing of his is left lying about", he.isRemoved() && level.getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, he.getBoundingBox().inflate(60)).isEmpty(), "");
        });
    }

    private static void kudaki() {
        step(4, () -> {
            fresh();
            foe = husk(-3, 0);
            sp.setPos(sp.getX() + 220, sp.getY(), sp.getZ());
            it = ModEntities.KUDAKI.get().create(level);
            it.moveTo(foe.getX() + 10, foe.getY() + 1, foe.getZ(), 90, 0);
            it.setTarget(foe);
            level.addFreshEntity(it);
            SEEN.clear();
            F[0] = 0;
        });
        for (int i = 0; i < 190; i++) {
            step(5, () -> {
                SEEN.add(it.state());
                F[0] += foe.getMaxHealth() - foe.getHealth();
                foe.setHealth(foe.getMaxHealth());
                it.setTarget(foe);
            });
        }
        step(1, () -> {
            check("Kudaki sends out the pieces, puts up walls, asks, and Hell pulls", SEEN.containsAll(List.of(Kudaki.Move.SHARDS, Kudaki.Move.WALL, Kudaki.Move.ASK, Kudaki.Move.HOOKS)) && F[0] > 150, SEEN + " " + F[0]);
            check("he stays off the ground, and near it", it.getY() > foe.getY() + 0.5 && it.getY() < foe.getY() + 3, it.getY() - foe.getY());
            check("he keeps all nine until he's hurt", it.pieces() == 9, it.pieces());
            it.now(Kudaki.Move.ASK);
            foe.setHealth(500);
        });
        step(60, () -> { });
        step(20, () -> {
            foe.setPos(it.answers()[0].x, foe.getY(), it.answers()[0].z);
            F[1] = foe.getHealth();
        });
        step(1, () -> {
            check("the violet answer gives you more of what you have", foe.getHealth() > F[1] + 100, F[1] + " to " + foe.getHealth());
            foe.setHealth(1000);
            it.now(Kudaki.Move.ASK);
        });
        step(60, () -> { });
        step(20, () -> {
            foe.setPos(it.answers()[1].x, foe.getY(), it.answers()[1].z);
            foe.setHealth(1000);
        });
        step(1, () -> {
            F[2] = 1000 - foe.getHealth();
            foe.setHealth(1000);
            check("the gold one doesn't", F[2] > 30, F[2]);
            F[3] = it.getHealth();
            it.invulnerableTime = 0;
            it.hurt(level.damageSources().magic(), 100);
            check("whole, they take half", Math.abs((F[3] - it.getHealth()) * com.ssbleach.hollow.Might.KUDAKI - 50) < 14, (F[3] - it.getHealth()) * com.ssbleach.hollow.Might.KUDAKI);
            it.setHealth(it.getMaxHealth() * 0.69f);
            SEEN.clear();
        });
        for (int i = 0; i < 40; i++) {
            step(4, () -> {
                SEEN.add(it.state());
                foe.setHealth(1000);
            });
        }
        step(1, () -> {
            check("three break, and Hell takes hold of him", it.pieces() == 6 && SEEN.contains(Kudaki.Move.CHAINED), it.pieces() + " " + SEEN);
            it.setHealth(it.getMaxHealth() * 0.45f);
            SEEN.clear();
        });
        for (int i = 0; i < 150; i++) {
            step(4, () -> {
                SEEN.add(it.state());
                foe.setHealth(1000);
                it.setTarget(foe);
            });
        }
        step(1, () -> {
            check("then he rings, and you jump", SEEN.contains(Kudaki.Move.RINGS), SEEN);
            it.hurt(level.damageSources().genericKill(), 1e6f);
            check("and he can be let go", !it.isAlive() && it.pieces() == 0, it.pieces());
        });
        step(Kudaki.DYING + 40, () -> { });
        step(1, () -> {
            var left = level.getEntitiesOfClass(Conjured.class, it.getBoundingBox().inflate(70));
            check("nothing of his hangs in the air", it.isRemoved() && left.isEmpty(), left.stream().map(c -> c.kind()).toList());
        });
    }

    private static void left() {
        step(2, () -> {
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            PlayerSoulApi.setEssence(sp, 60);
            foe = husk(6, 0);
            check("the faces cost 25", Gathered.call(sp) && Math.abs(PlayerSoulApi.essence(sp) - 35) < 1, PlayerSoulApi.essence(sp));
            PlayerSoulApi.setEssence(sp, 5);
            check("and won't come for less", !Gathered.call(sp), "");
        });
        step(120, () -> { });
        step(1, () -> {
            check("nine of them find somebody", foe.getMaxHealth() - foe.getHealth() > 90 && level.getEntitiesOfClass(Conjured.class, sp.getBoundingBox().inflate(20), c -> c.kind() == Conjured.Kind.ORB).isEmpty(), foe.getMaxHealth() - foe.getHealth());
            foe.discard();
            DevAccess.formsRest(sp);
            DevAccess.resting(sp, Forms.Form.HELL, 6000);
            DevAccess.resting(sp, Forms.Form.GATTAI, 200000);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 900);
            Tenth.more(sp);
            check("the tenth piece: everything's ready", Forms.rest(sp, Forms.Form.HELL) == 0 && PlayerSoulApi.cooldown(sp, SsBleach.id("own_shikai")) == 0, Forms.rest(sp, Forms.Form.HELL));
            check("and what comes once is an hour nearer", Math.abs(Forms.rest(sp, Forms.Form.GATTAI) - 128000) < 40, Forms.rest(sp, Forms.Form.GATTAI));
            DevAccess.formsRest(sp);
        });
    }

    private static void paths() {
        step(3, () -> {
            fresh();
            DevAccess.gather(false);
            DevAccess.scenes(false);
            Forms.settle(sp, Forms.Form.HELL, false);
            Realms.kept(sp).getCompound("ssbleach").remove("path_done");
            Realms.kept(sp).getCompound("ssbleach").remove("path_deed");
            DevAccess.give(sp, Forms.Form.HELL, true);
            DevAccess.pick(sp, Forms.Form.HELL);
            PlayerSoulApi.setEssence(sp, 5000);
            F[4] = Forms.lasts(sp, Forms.Form.HELL);
            F[5] = Forms.rests(sp, Forms.Form.HELL);
            Forms.press(sp);
            check("in the form", Forms.on(sp) == Forms.Form.HELL, Forms.on(sp));
        });
        step(24, () -> { });
        step(2, () -> {
            check("its great attack counts", Forms.press(sp) && Forms.deed(sp, Forms.Form.HELL, 0) == 1, Forms.deed(sp, Forms.Form.HELL, 0));
            for (int i = 0; i < 31; i++) {
                Husk h = husk(3, 1);
                h.hurt(sp.damageSources().playerAttack(sp), 1e6f);
            }
            check("and whoever falls in it", Forms.deed(sp, Forms.Form.HELL, 1) == Forms.wants(Forms.Form.HELL, 1), Forms.deed(sp, Forms.Form.HELL, 1));
            check("one thing done", Realms.done(sp, "path_deed") && !Realms.done(sp, "path_done"), "");
            Forms.felled(sp);
            check("and a boss", Forms.deed(sp, Forms.Form.HELL, 2) == 1 && !Forms.settled(sp, Forms.Form.HELL), "");
            Forms.settle(sp, Forms.Form.HELL, true);
            check("settled, it lasts longer and rests less", Forms.lasts(sp, Forms.Form.HELL) == F[4] * 1.25f && Forms.rests(sp, Forms.Form.HELL) == Math.round(F[5] * 0.75f), Forms.lasts(sp, Forms.Form.HELL) + " " + Forms.rests(sp, Forms.Form.HELL));
            Forms.settle(sp, Forms.Form.HELL, false);
            DevAccess.endForm(sp);
            DevAccess.give(sp, Forms.Form.HELL, false);
            DevAccess.formsRest(sp);
            fresh();
        });
    }
}
