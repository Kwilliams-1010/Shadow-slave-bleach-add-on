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
        wide();
    }

    private static void wide() {
        com.ssbleach.hollow.WildHollow[] w = new com.ssbleach.hollow.WildHollow[4];
        com.ssbleach.hollow.VastoLorde[] lord = new com.ssbleach.hollow.VastoLorde[1];
        java.util.Set<String> did = new java.util.HashSet<>();
        step(1, () -> {
            fresh();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            var h = sp.server.getLevel(HuecoMundo.LEVEL);
            var src = h.getChunkSource().getGenerator().getBiomeSource();
            var lands = new java.util.TreeMap<String, Integer>();
            for (int x = -5000; x <= 5000; x += 250) {
                for (int z = -5000; z <= 5000; z += 250) {
                    lands.merge(src.getNoiseBiome(x >> 2, 20, z >> 2, h.getChunkSource().randomState().sampler()).unwrapKey().get().location().getPath(), 1, Integer::sum);
                }
            }
            check("three lands in Hueco Mundo, and mostly desert", lands.size() == 3 && lands.get("white_desert") > 700 && lands.get("crystal_valley") > 100 && lands.get("menos_wood") > 100, lands);
            for (var t : List.of(ModEntities.PROWLER, ModEntities.CRUSHER, ModEntities.COILER, ModEntities.SKITTER, ModEntities.VASTO_LORDE)) {
                String n = t.getId().getPath();
                Mob m = t.get().create(sp.serverLevel());
                check(n + " is whole", m != null && m.getMaxHealth() > 20 && !m.getName().getString().contains("ssbleach") && !sp.server.getLootData().getLootTable(m.getLootTable()).equals(net.minecraft.world.level.storage.loot.LootTable.EMPTY), m == null ? null : m.getName().getString());
                for (int i = 0; i < (n.equals("vasto_lorde") ? 1 : 3); i++) {
                    String f = "/assets/ssbleach/meshes/" + n + (i == 0 ? "" : "_" + i) + ".bin", g = "/assets/ssbleach/textures/entity/" + n + (i == 0 ? "" : "_" + i) + ".png";
                    check("its face number " + i, FixTest.class.getResource(f) != null && FixTest.class.getResource(g) != null, f);
                }
            }
            // a squad's coat
            com.ssbleach.squad.SquadProbe.leave(sp);
            sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(2), "bleach squad @s fire");
            sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(2), "bleach seat @s captain");
            ItemStack coat = new ItemStack(com.ssbleach.item.ModItems.CAPTAINS_HAORI.get());
            boolean plain = com.ssbleach.item.Shihakusho.squad(coat) == null && coat.isDamageableItem();
            for (int i = 0; i < 41; i++) {
                sp.tickCount++;
                ((com.ssbleach.item.Shihakusho) coat.getItem()).onArmorTick(coat, sp.level(), sp);
            }
            check("a captain's coat takes their squad's colors", plain && com.ssbleach.item.Shihakusho.squad(coat) == com.ssbleach.squad.Squad.FIRE && coat.getItem().getArmorTexture(coat, sp, net.minecraft.world.entity.EquipmentSlot.CHEST, null).endsWith("haori_fire.png"), coat.getHoverName().getString());
            coat.hurtAndBreak(5000, sp, x -> { });
            check("and doesn't wear out", coat.getCount() == 1 && !coat.isDamageableItem(), coat);
            // two swords
            var pair = DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.MOON, com.ssbleach.zanpakuto.Style.ECHO, 0);
            boolean asleep = com.ssbleach.zanpakuto.Heft.of(pair).pair();
            pair.getTag().putInt("released", 1);
            check("one zanpakuto is two swords, once it's awake", !asleep && com.ssbleach.zanpakuto.Heft.of(pair).pair(), "");
            // a crystal, and what's in the way of somebody walking into it
            var at = sp.blockPosition().offset(12, 0, 12);
            var l = sp.serverLevel();
            for (int k = 0; k < com.ssbleach.wide.GreatCrystal.KINDS; k++) {
                var c = ModBlocks.GREAT_CRYSTAL.get().defaultBlockState().setValue(com.ssbleach.wide.GreatCrystal.KIND, k).setValue(com.ssbleach.wide.GreatCrystal.TURN, k);
                l.setBlock(at, c, 3);
                c.getBlock().setPlacedBy(l, at, c, sp, ItemStack.EMPTY);
                int cores = 0;
                for (var p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 8, 3))) {
                    cores += l.getBlockState(p).is(ModBlocks.CRYSTAL_CORE.get()) ? 1 : 0;
                }
                l.destroyBlock(at, false);
                int left = 0;
                for (var p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 8, 3))) {
                    left += l.getBlockState(p).is(ModBlocks.CRYSTAL_CORE.get()) ? 1 : 0;
                }
                check("a great crystal comes down whole", cores >= 5 && left == 0, cores + " " + left);
            }
        });
        for (int k = 0; k < 4; k++) {
            int n = k;
            step(1, () -> {
                fresh();
                var t = List.of(ModEntities.PROWLER, ModEntities.CRUSHER, ModEntities.COILER, ModEntities.SKITTER).get(n).get();
                sp.serverLevel().setBlock(sp.blockPosition().offset(7, -1, 0), ModBlocks.PALE_SAND.get().defaultBlockState(), 2);
                for (var p : net.minecraft.core.BlockPos.betweenClosed(sp.blockPosition().offset(-3, -1, -3), sp.blockPosition().offset(9, -1, 3))) {
                    sp.serverLevel().setBlock(p, ModBlocks.PALE_SAND.get().defaultBlockState(), 2);
                }
                w[n] = (com.ssbleach.hollow.WildHollow) put(sp.serverLevel(), t, sp.getX() + (n == 1 ? 3 : 7), sp.getZ());
                hurt[0] = 0;
                victim = put(sp.serverLevel(), EntityType.IRON_GOLEM, sp.getX(), sp.getZ() + 0.1);
                victim.setNoAi(true);
                victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(5000);
                victim.setHealth(5000);
                sp.setPos(sp.getX(), sp.getY(), sp.getZ() + 30);
            });
            for (int i = 0; i < 60; i++) {
                step(2, () -> {
                    if (w[n].getTarget() != victim) {
                        w[n].setTarget(victim);
                    }
                    if (w[n].state() != com.ssbleach.hollow.WildHollow.Move.HUNT) {
                        did.add(n + " " + w[n].state());
                    }
                });
            }
            step(1, () -> check(w[n].kind() + " does what it does, and it hurts", did.contains(n + " READY") && did.contains(n + " REST") && victim.getHealth() < 4999, did + " " + victim.getHealth()));
        }
        step(1, () -> {
            fresh();
            lord[0] = (com.ssbleach.hollow.VastoLorde) put(sp.serverLevel(), ModEntities.VASTO_LORDE.get(), sp.getX() + 9, sp.getZ());
            PlayerSoulApi.setRank(sp, Rank.AWAKENED);
            check("it doesn't look twice at somebody who's beneath it", !lord[0].canAttack(sp), "");
            lord[0].setLastHurtByMob(sp);
            check("unless they start it", lord[0].canAttack(sp), "");
            lord[0].setLastHurtByMob(null);
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            check("or they're worth it", lord[0].canAttack(sp), "");
            check("there's never two of them", !com.ssbleach.hollow.VastoLorde.maySpawn(ModEntities.VASTO_LORDE.get(), sp.serverLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL, sp.blockPosition(), sp.getRandom()), "");
            victim = put(sp.serverLevel(), EntityType.IRON_GOLEM, sp.getX(), sp.getZ() + 0.1);
            victim.setNoAi(true);
            victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(9000);
            victim.setHealth(9000);
            sp.setPos(sp.getX(), sp.getY(), sp.getZ() + 40);
            did.clear();
        });
        for (int i = 0; i < 300; i++) {
            int now = i;
            step(2, () -> {
                if (lord[0].getTarget() != victim) {
                    lord[0].setTarget(victim);
                }
                if (now == 150) {
                    lord[0].setHealth(300);
                    lord[0].teleportTo(victim.getX() + 14, victim.getY(), victim.getZ());
                }
                did.add("" + lord[0].state());
            });
        }
        step(3, () -> {
            check("the Vasto Lorde uses everything it has", did.size() == 6 && victim.getHealth() < 8900, did + " " + victim.getHealth());
            fresh();
        });
    }

    private static final float[] hurt = new float[1];
    private static Mob victim;
}
