package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.Might;
import com.ssbleach.item.ModItems;
import com.ssbleach.item.RememberingGlass;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.rematch.RematchProbe;
import com.ssbleach.rematch.Rematches;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Moves;
import com.ssbleach.zanpakuto.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Somebody they've beaten, again. Left out of the jar. */
final class RematchTest {
    private RematchTest() {
    }

    private static int count(net.minecraft.world.item.Item i) {
        return sp.getInventory().countItem(i);
    }

    private static Hollow found(int k) {
        return level.getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(80), m -> m.isAlive() && net.minecraft.world.entity.EntityType.getKey(m.getType()).getPath().equals(RememberingGlass.ALL.get(k)[1])).stream().findFirst().orElse(null);
    }

    static void plan() {
        step(1, () -> {
            fresh();
            sp.setGameMode(GameType.SURVIVAL);
            sp.getInventory().clearContent();
            sp.getCooldowns().removeCooldown(ModItems.REMEMBERING_GLASS.get());
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            var t = RematchProbe.tag(sp);
            java.util.List.copyOf(t.getAllKeys()).forEach(t::remove);
            var kept = Realms.kept(sp).getCompound("ssbleach");
            for (String[] a : RememberingGlass.ALL) {
                kept.remove(a[0]);
            }
            kept.remove("rematch");
            check("nobody's in it at first", Rematches.open(sp, 0) == 0 && java.util.Arrays.stream(Rematches.look(sp)).allMatch(i -> i == 0), "");
            Rematches.glass(sp, false);
            Rematches.glass(sp, false);
            check("the first of them leaves the glass, once", count(ModItems.REMEMBERING_GLASS.get()) == 1, count(ModItems.REMEMBERING_GLASS.get()));
            Realms.mark(sp, "fisher");
            check("then the first level is open", Rematches.open(sp, 0) == 1 && Rematches.open(sp, 1) == 0, "");
            PlayerSoulApi.setEssence(sp, 500);
            for (var q : net.minecraft.core.BlockPos.betweenClosed(sp.blockPosition().offset(-12, 0, -12), sp.blockPosition().offset(12, 8, 12))) {
                level.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            Rematches.choose(sp, 0, 2);
            Rematches.choose(sp, 1, 1);
            Rematches.choose(sp, 9, 1);
            Rematches.choose(sp, 0, 0);
            check("and nothing past it, whatever a screen says", found(0) == null && found(1) == null, "");
            sp.setYRot(-90);
            Rematches.choose(sp, 0, 1);
            check("choose one, and it comes", found(0) != null && Rematches.level(found(0)) == 1 && PlayerSoulApi.essence(sp) <= 461, PlayerSoulApi.essence(sp) + " " + RememberingGlass.refuses(sp, 40) + " " + sp.isAlive() + " " + Rematches.open(sp, 0));
            Rematches.choose(sp, 0, 1);
            check("the glass has to rest", sp.getCooldowns().isOnCooldown(ModItems.REMEMBERING_GLASS.get()), "");
            sp.getCooldowns().removeCooldown(ModItems.REMEMBERING_GLASS.get());
            if (found(0) != null) {
                found(0).discard();
            }
        });
        for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
            int b = k;
            step(1, () -> {
                fresh();
                sp.setYRot(-90);
                String n = RememberingGlass.ALL.get(b)[1];
                RematchProbe.start(sp, b, 1);
                Hollow one = found(b);
                double hits = one.getAttributeValue(Attributes.ATTACK_DAMAGE);
                float felt = Might.felt(one, sp.damageSources().playerAttack(sp), 1);
                one.discard();
                RematchProbe.start(sp, b, 5);
                Hollow five = found(b);
                check(n + " is worse at the fifth", five != null && Math.abs(five.getAttributeValue(Attributes.ATTACK_DAMAGE) / hits - 1.72) < 0.02 && Math.abs(Might.felt(five, sp.damageSources().playerAttack(sp), 1) / felt - 1 / 2.2) < 0.02, five == null ? "none" : five.getAttributeValue(Attributes.ATTACK_DAMAGE) + " " + hits);
                check(n + " says which one it is", five.bossBar() != null && five.bossBar().getName().getString().endsWith("V") && five.bossBar().getName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().equals("entity.ssbleach." + n), five.bossBar().getName().getString());
                var nbt = new net.minecraft.nbt.CompoundTag();
                five.saveWithoutId(nbt);
                Hollow again = (Hollow) five.getType().create(level);
                again.load(nbt);
                check(n + " is still that after a rest", Rematches.level(again) == 5 && RematchProbe.falls(again) == 3, Rematches.level(again));
                five.discard();
            });
        }
        step(1, () -> {
            fresh();
            sp.getInventory().clearContent();
            RematchProbe.won(sp, 0, 1, 2400);
            int first = count(ModItems.MASK_SHARD.get());
            RematchProbe.won(sp, 0, 1, 3000);
            check("the first time pays double", first == 10 && count(ModItems.MASK_SHARD.get()) == 15, first + " " + count(ModItems.MASK_SHARD.get()));
            check("the quickest is kept", RematchProbe.tag(sp).getInt("time_0_1") == 2400 && Rematches.clock(2400).equals("2:00"), RematchProbe.tag(sp));
            RematchProbe.won(sp, 0, 4, 100);
            check("helping with a harder one doesn't skip any", Rematches.best(sp, 0) == 1 && RematchProbe.tag(sp).getInt("time_0_4") == 0, Rematches.best(sp, 0));
            RematchProbe.won(sp, 0, 2, 100);
            check("the next opens the next", Rematches.best(sp, 0) == 2 && Rematches.open(sp, 0) == 3 && Realms.done(sp, "rematch"), "");
            // what's kept
            double hits = sp.getAttributeValue(Attributes.ATTACK_DAMAGE), armor = sp.getAttributeValue(Attributes.ARMOR), speed = sp.getAttributeValue(Attributes.MOVEMENT_SPEED);
            for (int b = 0; b < RememberingGlass.ALL.size(); b++) {
                Realms.mark(sp, RememberingGlass.ALL.get(b)[0]);
                RematchProbe.tag(sp).putInt("best_" + b, 2);
                RematchProbe.won(sp, b, 3, 100);
            }
            check("at the third, something stays", Math.abs(sp.getAttributeValue(Attributes.ATTACK_DAMAGE) / hits - 1.04) < 0.001 && sp.getAttributeValue(Attributes.ARMOR) == armor + 2 && sp.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, sp.getAttributeValue(Attributes.ATTACK_DAMAGE) + " " + hits);
            check("and all of them is a quest", Realms.done(sp, "rematch_all") && !Realms.done(sp, "rematch_worst"), "");
            for (int b = 0; b < RememberingGlass.ALL.size(); b++) {
                RematchProbe.won(sp, b, 4, 100);
                RematchProbe.won(sp, b, 5, 100);
            }
            RematchProbe.apply(sp);
            RematchProbe.apply(sp);
            check("at the fifth it's twice that, and only once", Math.abs(sp.getAttributeValue(Attributes.ATTACK_DAMAGE) / hits - 1.08) < 0.001 && sp.getAttributeValue(Attributes.ARMOR) == armor + 4 && Realms.done(sp, "rematch_worst") && Rematches.open(sp, 3) == 5, sp.getAttributeValue(Attributes.ARMOR));
            // moves: sooner, and cheaper
            Ladder.grant(sp, 7);
            DevAccess.scenes(false);
            DevAccess.release(sp, 0);
            DevAccess.restMoves(sp);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.STONE, Style.FANG, 0));
            PlayerSoulApi.setEssence(sp, 300);
            boolean went = Moves.use(sp, 1);
            int rest = PlayerSoulApi.cooldown(sp, Moves.set(0).get(1).where());
            float spent = 300 - PlayerSoulApi.essence(sp);
            check("sword moves are sooner and cheaper", went && rest == 68 && spent > 4 && spent < 4.5, rest + " " + spent);
            RematchProbe.tag(sp).getAllKeys().stream().toList().forEach(RematchProbe.tag(sp)::remove);
            RematchProbe.apply(sp);
            check("without them, nothing's left of it", Math.abs(sp.getAttributeValue(Attributes.ARMOR) - armor) < 0.001, sp.getAttributeValue(Attributes.ARMOR));
            sp.getInventory().clearContent();
            fresh();
        });
    }
}
