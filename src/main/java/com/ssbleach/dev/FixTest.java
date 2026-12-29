package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.plummet.PlummetProbe;
import com.ssbleach.zanpakuto.Bond;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** What somebody who played it asked to have put right. Left out of the jar. */
final class FixTest {
    private static ItemStack kept = ItemStack.EMPTY;
    private static final SimpleContainer CHEST = new SimpleContainer(27);

    private FixTest() {
    }

    private static int blades() {
        int n = 0;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            n += ZanpakutoItem.ownedBy(sp.getInventory().getItem(i), sp) ? 1 : 0;
        }
        return n;
    }

    /** Ten seconds of everything that happens to a player. */
    private static void live() {
        for (int i = 0; i < 200; i++) {
            sp.tickCount++;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, sp));
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, sp));
            for (int k = 0; k < sp.getInventory().getContainerSize(); k++) {
                sp.getInventory().getItem(k).inventoryTick(sp.level(), sp, k, false);
            }
        }
    }

    private static void die() {
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(sp, sp.damageSources().generic()));
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(sp, false));
    }

    private static Mob put(ServerLevel w, EntityType<? extends Mob> t, double x, double z) {
        Mob m = t.create(w);
        m.moveTo(x, sp.getY(), z, 0, 0);
        m.setPersistenceRequired();
        w.addFreshEntity(m);
        return m;
    }

    static void plan() {
        step(3, () -> {
            fresh();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            sp.getInventory().clearContent();
            DevAccess.own(sp);
            ZanpakutoEvents.recall(sp);
            live();
            check("a blade to begin with", blades() == 1, blades());
            check("it's put away", ZanpakutoEvents.putAway(sp) && blades() == 0, blades());
            live();
            check("and it stays away", blades() == 0, blades());
            die();
            live();
            check("even past a death", blades() == 0, blades());
            check("until it's called", ZanpakutoEvents.recall(sp) && blades() == 1, blades());
            die();
            check("one that was with them comes back with them", blades() == 1, blades());
            sp.getInventory().clearContent();
            die();
            ZanpakutoEvents.recall(sp);
            // into a chest, the way a hand does it
            for (int i = 0; i < 36; i++) {
                if (ZanpakutoItem.ownedBy(sp.getInventory().getItem(i), sp)) {
                    ItemStack s = sp.getInventory().getItem(i);
                    sp.getInventory().setItem(i, ItemStack.EMPTY);
                    sp.getInventory().setItem(9, s);
                }
            }
            ChestMenu m = ChestMenu.threeRows(77, sp.getInventory(), CHEST);
            m.clicked(27, 0, ClickType.QUICK_MOVE, sp);
            check("it goes in a chest", blades() == 0 && ZanpakutoItem.ownedBy(CHEST.getItem(0), sp), blades() + " " + CHEST.getItem(0));
            live();
            die();
            live();
            check("and stays in the chest", blades() == 0 && ZanpakutoItem.ownedBy(CHEST.getItem(0), sp), blades());
            m.clicked(0, 0, ClickType.QUICK_MOVE, sp);
            live();
            check("and it's still theirs when they take it out", blades() == 1 && CHEST.getItem(0).isEmpty(), blades());
            for (int i = 0; i < 36; i++) {
                if (ZanpakutoItem.ownedBy(sp.getInventory().getItem(i), sp)) {
                    kept = sp.getInventory().getItem(i).copy();
                    sp.getInventory().setItem(i, ItemStack.EMPTY);
                }
            }
            check("lost, and he makes it again", ZanpakutoEvents.missing(sp) && ZanpakutoEvents.recall(sp) && blades() == 1, blades());
            sp.getInventory().setItem(20, kept);
            live();
            check("and there's only ever one", blades() == 1, blades());
        });
        step(3, () -> {
            int[] w = PlummetProbe.wander();
            check("nobody walks off the edge of the Plummet, or round a gate", w[0] > 1500 && w[1] == 0 && w[2] == 0, w[0] + " " + w[1] + " " + w[2]);
            ServerLevel l = sp.server.getLevel(Plummet.LEVEL);
            int[] o = PlummetProbe.oldOne(l);
            check("an old Plummet gets its rails", o[0] > 800 && o[1] == o[0] && o[2] == o[0], o[0] + " " + o[1] + " " + o[2]);
            var was = sp.serverLevel();
            Vec3 at = sp.position();
            sp.setServerLevel(l);
            Vec3 a = PlummetProbe.fall(sp, 1), b = PlummetProbe.fall(sp, 7);
            sp.setServerLevel(was);
            sp.setPos(at);
            check("the chains catch anyone who falls while a gate is shut", a.length() < 0.2, a);
            check("and let go once they're all open", b.y < -8, b);
        });
        ServerLevel[] h = new ServerLevel[1];
        Mob[] who = new Mob[8];
        step(120, () -> {
            h[0] = sp.server.getLevel(HuecoMundo.LEVEL);
            for (int x = 4998 >> 4; x <= 5040 >> 4; x++) {
                for (int z = 4998 >> 4; z <= 5040 >> 4; z++) {
                    h[0].setChunkForced(x, z, true);
                }
            }
            for (int x = 5000; x < 5030; x++) {
                for (int z = 5000; z < 5030; z++) {
                    for (int y = 150; y < 158; y++) {
                        h[0].setBlock(new net.minecraft.core.BlockPos(x, y, z), (y == 150 || x == 5000 || z == 5000 || x == 5029 || z == 5029 ? ModBlocks.PALE_SAND.get() : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
                    }
                }
            }
        });
        step(200, () -> {
            who[0] = ModEntities.ADJUCHAS.get().create(h[0]);
            who[1] = ModEntities.LESSER_HOLLOW.get().create(h[0]);
            who[2] = ModEntities.LESSER_HOLLOW.get().create(h[0]);
            for (int i = 0; i < 3; i++) {
                who[i].moveTo(5012 + i * 3, 151, 5014, 0, 0);
                who[i].setPersistenceRequired();
                h[0].addFreshEntity(who[i]);
            }
            who[3] = put(sp.serverLevel(), ModEntities.ADJUCHAS.get(), sp.getX() + 5, sp.getZ() + 5);
            who[4] = put(sp.serverLevel(), ModEntities.LESSER_HOLLOW.get(), sp.getX() + 8, sp.getZ() + 5);
        });
        step(3, () -> {
            check("at home the strong hunt the weak", who[0].getTarget() instanceof Hollow || !who[1].isAlive() || !who[2].isAlive() || who[1].getHealth() < who[1].getMaxHealth() || who[2].getHealth() < who[2].getMaxHealth(), who[1].getHealth() + " " + who[2].getHealth() + " " + who[0].getTarget());
            check("their own kind doesn't", !(who[1].getTarget() instanceof Hollow t && t == who[2]) && who[1].isAlliedTo(who[2]), "");
            check("anywhere else they keep to the same side", who[4].isAlive() && who[4].getHealth() == who[4].getMaxHealth() && who[3].isAlliedTo(who[4]) && !(who[3].getTarget() instanceof Hollow), who[4].getHealth());
            ServerLevel l = sp.serverLevel();
            AABB all = sp.getBoundingBox().inflate(30);
            l.getEntitiesOfClass(ItemEntity.class, all).forEach(e -> e.discard());
            int by = 0, me = 0;
            for (int i = 0; i < 12; i++) {
                Mob m = put(l, ModEntities.LESSER_HOLLOW.get(), sp.getX() + 6, sp.getZ() - 6);
                m.hurt(l.damageSources().mobAttack(who[3]), 9999);
            }
            by = l.getEntitiesOfClass(ItemEntity.class, all).size();
            for (int i = 0; i < 12; i++) {
                Mob m = put(l, ModEntities.LESSER_HOLLOW.get(), sp.getX() + 6, sp.getZ() - 6);
                m.hurt(l.damageSources().playerAttack(sp), 9999);
            }
            me = l.getEntitiesOfClass(ItemEntity.class, all).size() - by;
            check("eaten by another, it leaves nothing", by == 0, by);
            check("killed by a player, it does", me > 0, me);
            Mob e = put(l, ModEntities.ADJUCHAS.get(), sp.getX() + 6, sp.getZ() - 8);
            e.addTag("shadowslave.echo");
            Mob m = put(l, ModEntities.LESSER_HOLLOW.get(), sp.getX() + 6, sp.getZ() - 6);
            check("a player's Echo isn't one of them", !e.isAlliedTo(m) && !m.isAlliedTo(e), "");
            for (Mob x : who) {
                if (x != null) {
                    x.discard();
                }
            }
            fresh();
        });
    }
}
