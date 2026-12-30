package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import com.ssbleach.squad.Comrade;
import com.ssbleach.squad.Squad;
import com.ssbleach.squad.SquadProbe;
import com.ssbleach.squad.Squads;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Squads and their missions. Left out of the jar. */
final class SquadTest {
    private static final float[] F = new float[8];
    private static final Set<Integer> WAVES = new HashSet<>();
    private static Comrade who;
    private static boolean led;

    private SquadTest() {
    }

    private static int count(Item i) {
        return sp.getInventory().countItem(i);
    }

    private static Hollow hollow(EntityType<? extends Hollow> t, double off) {
        Hollow h = t.create(level);
        h.setNoAi(true);
        h.moveTo(sp.getX() + off, sp.getY(), sp.getZ(), 0, 0);
        level.addFreshEntity(h);
        return h;
    }

    private static void slay(Mob m) {
        for (int i = 0; i < 40 && m.isAlive(); i++) {
            m.invulnerableTime = 0;
            m.hurt(sp.damageSources().playerAttack(sp), 100000);
        }
    }

    private static float hit(Squad q, int honour) {
        SquadProbe.leave(sp);
        SquadProbe.tag(sp).putInt("honour", honour);
        if (q != null) {
            SquadProbe.join(sp, q);
        }
        Hollow h = hollow(ModEntities.MENOS_GRANDE.get(), 3);
        float was = h.getHealth();
        h.hurt(sp.damageSources().mobAttack(sp), 10);
        float d = was - h.getHealth();
        h.discard();
        return d;
    }

    static void plan() {
        step(2, () -> {
            fresh();
            if (!level.players().contains(sp)) {
                level.players().add(sp);
            }
            sp.setGameMode(GameType.SURVIVAL);
            sp.getInventory().clearContent();
            Realms.kept(sp).remove("ssbleach_squad");
            check("no squad to begin with", Squads.of(sp) == null && !SquadProbe.call(sp), "");
            var p = Squads.greet(sp);
            check("the registrar offers all six", p.options().size() == 6, p.options());
            check("a mission needs a squad", Squads.picked(sp, "take:0") == null, "");
            p = Squads.picked(sp, "about:whetstone");
            check("asking about one gives a way in", p != null && p.options().get(0).id().equals("join:whetstone"), p);
            Squads.picked(sp, "join:whetstone");
            check("joining works, once, with a badge", Squads.of(sp) == Squad.WHETSTONE && Squads.picked(sp, "join:gate") == null && Squads.of(sp) == Squad.WHETSTONE && count(ModItems.SQUAD_BADGE.get()) == 1 && Realms.done(sp, "squad"), Squads.of(sp));
            var o = SquadProbe.offers(sp);
            check("four different missions on the board", o.size() == 4 && o.stream().map(m -> m.getString("type")).distinct().count() == 4, o);
            check("and the same ones if asked again", SquadProbe.offers(sp).equals(o), "");
            SquadProbe.tag(sp).putLong("day", -5);
            check("and new ones tomorrow", SquadProbe.offers(sp) != null && SquadProbe.tag(sp).getLong("day") >= 0, "");
            check("nothing for picks that aren't there", Squads.picked(sp, "take:9") == null && Squads.picked(sp, "look:") == null && Squads.picked(sp, "take:x") == null && Squads.picked(sp, "junk") == null && Squads.picked(sp, "exam") == null && !SquadProbe.active(sp), "");
        });
        step(2, () -> { // the gifts
            float none = hit(null, 0), low = hit(Squad.WHETSTONE, 0), high = hit(Squad.WHETSTONE, 450);
            check("the fourth squad hits Hollows harder, more so with a seat", low > none * 1.015 && high > low * 1.05, none + " " + low + " " + high);
            for (int s = 0; s < 2; s++) {
                SquadProbe.leave(sp);
                SquadProbe.tag(sp).putInt("honour", 450);
                SquadProbe.join(sp, s == 0 ? Squad.FIRE : Squad.GATE);
                sp.setHealth(sp.getMaxHealth());
                sp.invulnerableTime = 0;
                Hollow h = hollow(ModEntities.LESSER_HOLLOW.get(), 2);
                sp.hurt(sp.damageSources().mobAttack(h), 8);
                F[s] = sp.getMaxHealth() - sp.getHealth();
                h.discard();
            }
            check("the first squad is hurt less by them", F[1] < F[0] || F[0] == 0, F[0] + " " + F[1]);
            SquadProbe.leave(sp);
            SquadProbe.tag(sp).putInt("honour", 450);
            SquadProbe.join(sp, Squad.LANTERN);
            sp.setHealth(sp.getMaxHealth() - 8);
            float was = sp.getHealth();
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            check("the second squad heals", sp.getHealth() > was + 1, was + " " + sp.getHealth());
            SquadProbe.leave(sp);
            SquadProbe.join(sp, Squad.FIRE);
            PlayerSoulApi.setEssence(sp, 10);
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            check("the sixth squad gets essence back", PlayerSoulApi.essence(sp) > 11, PlayerSoulApi.essence(sp));
            SquadProbe.leave(sp);
            sp.getInventory().clearContent();
        });
        step(2, () -> { // the seats
            Realms.kept(sp).remove("ssbleach_squad");
            SquadProbe.join(sp, Squad.LEDGER);
            CompoundTag m = SquadProbe.make("hunt", 1, sp);
            m.putString("what", "lesser_hollow");
            m.putInt("need", 3);
            SquadProbe.set(sp, m);
            slay(hollow(ModEntities.WINGED_HOLLOW.get(), 2));
            check("the wrong kind doesn't count", SquadProbe.current(sp).getInt("have") == 0, SquadProbe.current(sp));
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            check("a hunt keeps count", SquadProbe.current(sp).getInt("have") == 2, SquadProbe.current(sp));
            check("only one mission at a time", Squads.picked(sp, "take:0") == null, "");
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            check("and pays at the end", !SquadProbe.active(sp) && Squads.honour(sp) == 12 && count(ModItems.REISHI_DUST.get()) >= 6 && count(ModItems.MASK_SHARD.get()) >= 5 && Realms.done(sp, "mission"), Squads.honour(sp) + " " + count(ModItems.MASK_SHARD.get()) + " " + count(ModItems.REISHI_DUST.get()));
            sp.getInventory().clearContent();
            SquadProbe.honour(sp, 28);
            check("40 honour is the first seat, with a gift", Squads.seat(sp) == 1 && count(ModItems.SOUL_CANDY.get()) == 4 && SquadProbe.mates(sp) == 1, Squads.seat(sp));
            SquadProbe.honour(sp, 420);
            check("a lot at once goes up several", Squads.seat(sp) == 4 && count(ModItems.INTACT_MASK.get()) == 2 && count(ModItems.HOURGLASS_STEEL.get()) == 4, Squads.seat(sp));
            SquadProbe.honour(sp, 5000);
            check("but nobody's captain without the exam", Squads.seat(sp) == 4 && Squads.greet(sp).options().stream().anyMatch(o -> o.id().equals("exam")), Squads.seat(sp));
            Squads.picked(sp, "exam");
            check("which is held in the town, not here", SquadProbe.active(sp) && !SquadProbe.fighting(sp), "");
            SquadProbe.drop(sp);
            SquadProbe.leave(sp);
            check("leaving costs half", Squads.of(sp) == null && Squads.honour(sp) == 2730 && Squads.seat(sp) == 0, Squads.honour(sp));
            sp.getInventory().clearContent();
            SquadProbe.join(sp, Squad.ROAD);
            check("a new squad knows what they did before, without the gifts again", Squads.seat(sp) == 4 && count(ModItems.HOURGLASS_STEEL.get()) == 0, Squads.seat(sp));
        });
        step(40, () -> { // the squad comes
            fresh();
            check("they come when called", SquadProbe.call(sp), "");
            check("but not twice in a row", !SquadProbe.call(sp), "");
            var l = level.getEntitiesOfClass(Comrade.class, sp.getBoundingBox().inflate(10));
            check("as many as the seat says", l.size() == 3 && l.stream().allMatch(c -> c.of(sp)), l.size());
            check("nobody can hurt their own", l.stream().noneMatch(c -> c.hurt(sp.damageSources().playerAttack(sp), 5)), "");
            Hollow h = ModEntities.LESSER_HOLLOW.get().create(level);
            h.moveTo(sp.getX() + 6, sp.getY(), sp.getZ(), 0, 0);
            h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900);
            h.setHealth(900);
            level.addFreshEntity(h);
            SelfTestHold.h = h;
        });
        step(2, () -> {
            check("and they fight", SelfTestHold.h.getHealth() < 899, SelfTestHold.h.getHealth());
            SelfTestHold.h.discard();
            sp.moveTo(sp.getX() - 15, sp.getY(), sp.getZ());
        });
        step(50, () -> level.getEntitiesOfClass(Comrade.class, sp.getBoundingBox().inflate(60)).forEach(c -> c.setTarget(null)));
        step(2, () -> {
            var l = level.getEntitiesOfClass(Comrade.class, sp.getBoundingBox().inflate(60));
            check("and keep up", l.size() == 3 && l.stream().allMatch(c -> c.distanceTo(sp) < 9), l.stream().map(c -> c.distanceTo(sp)).toList());
            l.forEach(c -> c.discard());
        });
        board();
        for (String kind : new String[]{"tears", "patrol", "twins", "outpost", "line", "chained"}) {
            field(kind, kind.equals("twins") ? 1 : 3);
        }
        for (String kind : new String[]{"marked", "rescue"}) {
            for (int tier : new int[]{1, 4}) {
                mission(kind, tier);
            }
        }
        lost();
        step(2, () -> {
            Realms.kept(sp).remove("ssbleach_squad");
            level.players().remove(sp);
            sp.getInventory().clearContent();
            fresh();
        });
    }

    private static final class SelfTestHold {
        static Hollow h;
    }

    private static void go(String kind, int tier) {
        step(90, () -> {
            fresh();
            sp.getInventory().clearContent();
            CompoundTag m = SquadProbe.make(kind, tier, sp);
            m.putBoolean("desert", false);
            SquadProbe.set(sp, m);
            F[4] = Squads.honour(sp);
            WAVES.clear();
            who = null;
            led = false;
        });
        step(30, () -> {
            CompoundTag m = SquadProbe.current(sp);
            double d = Math.hypot(m.getInt("x") - sp.getX(), m.getInt("z") - sp.getZ());
            check(kind + " " + tier + ": a place is found, some way off", m.contains("x") && d > 45 && d < 140 && !SquadProbe.fighting(sp), m);
            sp.moveTo(m.getInt("x") + 4, m.getInt("y") + 1, m.getInt("z") + 4);
        });
        step(1, () -> check(kind + " " + tier + ": it starts when they get there, with a bar", SquadProbe.fighting(sp) && SquadProbe.bar(sp) == 1, SquadProbe.wave(sp)));
    }

    private static void mission(String kind, int tier) {
        go(kind, tier);
        for (int i = 0; i < 420; i++) {
            int k = i;
            step(1, () -> {
                sp.setHealth(sp.getMaxHealth());
                if (!SquadProbe.fighting(sp)) {
                    return;
                }
                who = SquadProbe.person(sp) == null ? who : SquadProbe.person(sp);
                WAVES.add(SquadProbe.wave(sp));
                led |= SquadProbe.foes(sp).stream().anyMatch(net.minecraft.world.entity.Entity::hasCustomName);
                F[5] = Math.max(F[5], SquadProbe.foes(sp).size());
                if (k % 25 == 24) {
                    SquadProbe.foes(sp).forEach(SquadTest::slay);
                }
            });
        }
        step(2, () -> {
            int want = Math.round((kind.equals("marked") ? 18 : 20) * (1 + 0.15f * (tier - 1)));
            check(kind + " " + tier + ": every wave came", WAVES.contains(kind.equals("marked") ? 1 : 3), WAVES + ", most at once " + F[5]);
            check(kind + " " + tier + (kind.equals("marked") ? ": it had a name" : ": somebody was there, and went home"), kind.equals("marked") ? led : who != null && who.isRemoved(), who);
            check(kind + " " + tier + ": it's paid", !SquadProbe.active(sp) && Squads.honour(sp) - F[4] == want, Squads.honour(sp) - F[4]);
            F[5] = 0;
        });
    }

    /** One at a time, and never the same again right away; and the two kinds that don't need a place. */
    private static void board() {
        step(2, () -> {
            fresh();
            var t = SquadProbe.tag(sp);
            String was = SquadProbe.offers(sp).get(0).getString("type");
            Squads.picked(sp, "take:0");
            SquadProbe.drop(sp);
            check("one that's taken leaves a gap", SquadProbe.offers(sp).stream().filter(CompoundTag::isEmpty).count() == 1 && t.getString("last").equals(was), SquadProbe.offers(sp));
            check("and she says when there'll be another", Squads.greet(sp).text().toString().contains("status.soon"), "");
            t.putLong("turn", t.getLong("turn") - 1);
            var o = SquadProbe.offers(sp);
            check("which is filled a while later, with something else", o.stream().noneMatch(CompoundTag::isEmpty) && o.stream().map(m -> m.getString("type")).distinct().count() == 4 && !o.get(0).getString("type").equals(was), was + " " + o);

            sp.getInventory().clearContent();
            check("a seat's part of their name", (Squads.seat(sp) == 0) != sp.getDisplayName().getString().contains(" · "), sp.getDisplayName().getString());
            CompoundTag m = SquadProbe.make("supplies", 2, sp);
            m.putString("what", "mask_shard");
            SquadProbe.set(sp, m);
            float had = Squads.honour(sp);
            Squads.picked(sp, "hand");
            check("nothing for nothing", SquadProbe.active(sp), m);
            sp.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.MASK_SHARD.get(), m.getInt("need") + 5));
            check("she'll take it when they have it", Squads.greet(sp).options().get(0).id().equals("hand"), Squads.greet(sp).options());
            Squads.picked(sp, "hand");
            check("and pays for it", !SquadProbe.active(sp) && Squads.honour(sp) > had, Squads.honour(sp) - had);

            m = SquadProbe.make("clock", 1, sp);
            m.putString("what", "lesser_hollow");
            m.putInt("need", 3);
            SquadProbe.set(sp, m);
            check("the clock waits for the first", !SquadProbe.current(sp).contains("until"), "");
            slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            check("and then it runs", SquadProbe.current(sp).contains("until") && SquadProbe.current(sp).getInt("have") == 1, SquadProbe.current(sp));
            SquadProbe.current(sp).putLong("until", 1);
        });
        step(45, () -> { });
        step(2, () -> {
            check("too late means from the beginning", SquadProbe.active(sp) && SquadProbe.current(sp).getInt("have") == 0 && !SquadProbe.current(sp).contains("until"), SquadProbe.current(sp));
            for (int i = 0; i < 3; i++) {
                slay(hollow(ModEntities.LESSER_HOLLOW.get(), 2));
            }
            check("in time, it pays", !SquadProbe.active(sp), SquadProbe.current(sp));
        });
    }

    private static final java.util.List<Vec3> PLACES = new java.util.ArrayList<>();
    private static int most;

    /** From place to place until it's done. */
    private static void field(String kind, int tier) {
        step(20, () -> {
            fresh();
            CompoundTag m = SquadProbe.make(kind, tier, sp);
            m.putBoolean("desert", false);
            SquadProbe.set(sp, m);
            F[4] = Squads.honour(sp);
            PLACES.clear();
            most = 0;
            who = null;
        });
        for (int i = 0; i < 900; i++) {
            int k = i;
            step(1, () -> {
                sp.setHealth(sp.getMaxHealth());
                if (!SquadProbe.active(sp)) {
                    return;
                }
                CompoundTag m = SquadProbe.current(sp);
                if (SquadProbe.fighting(sp)) {
                    who = SquadProbe.person(sp) == null ? who : SquadProbe.person(sp);
                    if (k % 20 == 19) {
                        most = Math.max(most, SquadProbe.leaders(sp));
                        SquadProbe.foes(sp).forEach(SquadTest::slay);
                    }
                } else if (m.contains("x") && k % 10 == 0) {
                    Vec3 p = new Vec3(m.getInt("x"), m.getInt("y"), m.getInt("z"));
                    if (PLACES.isEmpty() || PLACES.get(PLACES.size() - 1).distanceTo(p) > 1) {
                        PLACES.add(p);
                    }
                    sp.moveTo(p.x + 3, p.y + 1, p.z + 3);
                }
            });
        }
        step(2, () -> {
            int want = kind.equals("tears") ? 3 : kind.equals("patrol") ? 4 : 1;
            double near = 999;
            for (int i = 1; i < PLACES.size(); i++) {
                near = Math.min(near, PLACES.get(i).distanceTo(PLACES.get(i - 1)));
            }
            check(kind + ": every place, a walk apart", PLACES.size() == want && near > 40, PLACES.size() + ", nearest " + near);
            check(kind + ": paid once, at the end", !SquadProbe.active(sp) && !SquadProbe.fighting(sp) && Squads.honour(sp) > F[4], Squads.honour(sp) - F[4]);
            if (kind.equals("twins")) {
                check("there were two of them", most == 2, most);
            }
            if (kind.equals("outpost")) {
                check("the sergeant went home", who != null && who.isRemoved(), who);
            }
            SquadProbe.drop(sp);
        });
    }

    /** What happens when it goes wrong. */
    private static void lost() {
        go("rescue", 1);
        step(5, () -> SquadProbe.person(sp).hurt(sp.damageSources().generic(), 100000));
        step(2, () -> check("losing them isn't the end of it", !SquadProbe.fighting(sp) && SquadProbe.active(sp) && !SquadProbe.current(sp).contains("x"), SquadProbe.current(sp)));
        step(640, () -> fresh());
        step(2, () -> check("they can be looked for again", SquadProbe.current(sp).contains("x"), SquadProbe.current(sp)));
        step(20, () -> {
            CompoundTag m = SquadProbe.current(sp);
            sp.moveTo(m.getInt("x") + 4, m.getInt("y") + 1, m.getInt("z") + 4);
        });
        step(15, () -> {
            check("and it starts again", SquadProbe.fighting(sp), "");
            sp.moveTo(sp.getX(), sp.getY() + 150, sp.getZ());
        });
        step(2, () -> {
            check("walking off ends it, and takes everything away", !SquadProbe.fighting(sp) && SquadProbe.active(sp) && level.getEntitiesOfClass(Comrade.class, new net.minecraft.world.phys.AABB(-100, 0, -100, 100, 300, 100)).isEmpty(), "");
            SquadProbe.drop(sp);
            check("and a mission can be given up", !SquadProbe.active(sp), "");
        });
    }

    /** Bosses don't fall for ever. */
    static void fallen() {
        for (String who : com.ssbleach.zanpakuto.Scenes.bosses()) {
            Mob[] m = new Mob[1];
            step(25, () -> {
                fresh();
                m[0] = (Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(com.ssbleach.SsBleach.id(who)).create(level);
                m[0].moveTo(20.5, 200, 0.5, 0, 0);
                level.addFreshEntity(m[0]);
            });
            step(6, () -> m[0].setPos(20.5, level.getMinBuildHeight() - 70, 0.5));
            step(2, () -> {
                check(who + " climbs back into the world", m[0].isAlive() && m[0].getY() > 150, m[0].position());
                m[0].discard();
                m[0] = (Mob) m[0].getType().create(level);
                m[0].moveTo(20.5, level.getMinBuildHeight() - 70, 0.5, 0, 0);
                level.addFreshEntity(m[0]);
            });
            step(6, () -> { });
            step(2, () -> check(who + " that never stood anywhere is gone", m[0].isRemoved(), m[0].position()));
        }
    }
}
