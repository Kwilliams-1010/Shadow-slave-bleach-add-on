package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.invasion.InvasionProbe;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The sky, opening. Left out of the jar. */
final class InvasionTest {
    private InvasionTest() {
    }

    private static int count(net.minecraft.world.item.Item i) {
        return sp.getInventory().countItem(i);
    }

    private static void night(long n, int hour) {
        level.setDayTime(n * 24000 + hour);
    }

    static void plan() {
        step(1, () -> {
            InvasionProbe.stop();
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            sp.getInventory().clearContent();
            Ladder.grant(sp, 0);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            InvasionProbe.tag(sp).getAllKeys().stream().toList().forEach(InvasionProbe.tag(sp)::remove);
            var kept = Realms.kept(sp).getCompound("ssbleach");
            kept.remove("invasion");
            kept.remove("invasions");
            check("two kinds to begin with, and four in the end", InvasionProbe.seen(1).size() == 2 && InvasionProbe.seen(2).size() == 3 && InvasionProbe.seen(3).size() == 4, InvasionProbe.seen(3));
            // when it happens by itself
            night(20, 14000);
            check("a lucky night is quiet", !InvasionProbe.roll(sp, 0.9f) && InvasionProbe.tag(sp).getInt("quiet") == 1, "");
            check("and nobody rolls twice in one", !InvasionProbe.roll(sp, 0), "");
            night(21, 14000);
            check("an unlucky one isn't", InvasionProbe.roll(sp, 0.12f) && InvasionProbe.tag(sp).contains("due"), InvasionProbe.tag(sp));
            Realms.mark(sp, "named");
            sp.getInventory().add(new ItemStack(ModItems.SKY_PIN.get()));
            InvasionProbe.tag(sp).putLong("due", 0);
            InvasionProbe.look(sp);
            check("a pin keeps it shut", !InvasionProbe.on(), "");
            sp.getInventory().clearContent();
            night(21, 3000);
            InvasionProbe.look(sp);
            check("so does the day", !InvasionProbe.on(), "");
            night(21, 14500);
            InvasionProbe.look(sp);
            check("without one, after dark, it opens", InvasionProbe.on() && InvasionProbe.wave() == 0 && !InvasionProbe.tag(sp).contains("due"), InvasionProbe.tag(sp));
            check("one at a time", InvasionProbe.start(sp, 0, 1, 20) != null, "");
            InvasionProbe.stop();
            check("and it shuts", !InvasionProbe.on(), "");
            for (int n = 22; n <= 24; n++) {
                night(n, 14000);
                check("night " + (n - 21) + " after is quiet", !InvasionProbe.roll(sp, 0), "");
            }
            night(25, 14000);
            check("and then it can come again", InvasionProbe.roll(sp, 0), "");
            InvasionProbe.tag(sp).remove("due");
            level.setDayTime(6000);
            // where it can't
            sp.setPos(sp.getX(), 60, sp.getZ());
            check("not down a mine", InvasionProbe.start(sp, 0, 1, 20) != null && !InvasionProbe.on(), "");
            fresh();
        });
        for (int kind = 0; kind < InvasionProbe.kinds(); kind++) {
            int k = kind, tier = k + 1;
            String n = InvasionProbe.name(k);
            int[] had = new int[3], most = new int[1];
            boolean[] led = new boolean[2];
            step(3, () -> {
                fresh();
                sp.getInventory().clearContent();
                had[0] = InvasionProbe.tag(sp).getInt("won");
                String wrong = InvasionProbe.start(sp, k, tier, 40);
                check(n + " begins", wrong == null && InvasionProbe.on() && InvasionProbe.wave() == 0 && InvasionProbe.foes().isEmpty(), wrong);
                InvasionProbe.hurry();
            });
            for (int w = 1; w <= 5; w++) {
                int wave = w;
                step(4, () -> {
                    if (!InvasionProbe.on()) {
                        return;
                    }
                    var foes = InvasionProbe.foes();
                    most[0] = Math.max(most[0], foes.size());
                    if (InvasionProbe.wave() != wave || foes.isEmpty()) {
                        check(n + " wave " + wave, false, InvasionProbe.wave() + " " + foes.size());
                    }
                    Mob lead = foes.stream().filter(Mob::hasCustomName).findFirst().orElse(null);
                    if (lead != null) {
                        led[0] = true;
                        led[1] = InvasionProbe.wave() == InvasionProbe.waves();
                    }
                    foes.forEach(net.minecraft.world.entity.Entity::discard);
                });
                step(3, InvasionProbe::hurry);
            }
            step(1, () -> {
                check(n + " is over, and its leader came last", !InvasionProbe.on() && led[0] && led[1], led[0] + " " + led[1] + " " + InvasionProbe.wave());
                check(n + " never crowds the place", most[0] >= 5 && most[0] <= 20, most[0]);
                check(n + " pays", count(ModItems.RIFT_SPLINTER.get()) >= 1 + tier / 2 && count(ModItems.MASK_SHARD.get()) == 5 + 4 * tier && InvasionProbe.tag(sp).getInt("won") == had[0] + 1, count(ModItems.RIFT_SPLINTER.get()));
            });
        }
        step(300, () -> { // the last wave, left alone for a bit
            fresh();
            check("it's remembered", Realms.done(sp, "invasion") && !Realms.done(sp, "invasions"), "");
            InvasionProbe.tag(sp).putInt("won", 4);
            InvasionProbe.start(sp, 0, 1, 1);
        });
        for (int w = 0; w < 3; w++) {
            step(4, () -> {
                InvasionProbe.foes().forEach(net.minecraft.world.entity.Entity::discard);
            });
            step(4, InvasionProbe::hurry);
        }
        int[] was = new int[1];
        step(260, () -> was[0] = InvasionProbe.foes().size());
        step(1, () -> {
            check("while it lives, a leader calls more", InvasionProbe.wave() == 4 && InvasionProbe.foes().size() > was[0], was[0] + " -> " + InvasionProbe.foes().size());
            check("they come down unhurt", InvasionProbe.foes().stream().allMatch(e -> e.getHealth() >= e.getMaxHealth() - 0.01f), InvasionProbe.foes().stream().map(e -> e.getHealth() + "/" + e.getMaxHealth()).toList());
            InvasionProbe.alone();
        });
        step(2, () -> {
            check("with nobody there, it's lost, and nothing stays", !InvasionProbe.on() && level.getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, sp.getBoundingBox().inflate(70)).isEmpty() && InvasionProbe.tag(sp).getInt("won") == 4, "");
            fresh();
            sp.getInventory().clearContent();
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOLLOW_BAIT.get(), 2));
            sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND);
            check("bait opens it by day, and is used up", InvasionProbe.on() && sp.getMainHandItem().getCount() == 1, sp.getMainHandItem());
            sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND);
            check("but not twice", sp.getMainHandItem().getCount() == 1, sp.getMainHandItem());
            InvasionProbe.stop();
            sp.getInventory().clearContent();
            fresh();
            Ladder.grant(sp, 7);
        });
    }
}
