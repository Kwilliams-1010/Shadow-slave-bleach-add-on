package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.quest.QuestLog;
import com.shadowslavemod.soul.Rank;
import com.shadowslavemod.soul.SoulDataHelper;
import com.ssbleach.SsBleach;
import com.ssbleach.client.TalkScreen;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.seireitei.Townsfolk;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Walks a real player through the Seireitei with a camera, and checks what only a real player can. Left out of the jar. */
final class TownShots {
    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> what.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void see(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        run(mc, sp -> {
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            sp.teleportTo(sp.serverLevel(), x + 0.5, y, z + 0.5, yaw, pitch);
        });
    }

    private static void time(Minecraft mc, int t) {
        run(mc, sp -> sp.server.overworld().setDayTime(t));
    }

    private static void press(Minecraft mc, int row) {
        if (mc.screen != null) {
            var all = mc.screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast).toList();
            if (row < all.size()) {
                all.get(row).onPress();
            }
        }
    }

    private static void talk(Minecraft mc, Role role) {
        run(mc, sp -> {
            Townsfolk who = sp.serverLevel().getEntitiesOfClass(Townsfolk.class, sp.getBoundingBox().inflate(9), e -> e.role() == role).stream().findFirst().orElse(null);
            say("someone answers as " + role, who != null, who);
            if (who != null) {
                who.interact(sp, InteractionHand.MAIN_HAND);
            }
        });
    }

    private static boolean quest(ServerPlayer sp, String name, boolean done) {
        QuestLog log = SoulDataHelper.get(sp).orElseThrow().getQuests();
        return done ? log.isDone(SsBleach.id(name)) : log.isActive(SsBleach.id(name));
    }

    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "t_" + n);
    }

    static void tick(Minecraft mc, int t) {
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.removeAllEffects();
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                for (String k : new String[]{"ssbleach", "ssbleach_patrol", "shadowslave_lore_seen", "shadowslave_lore_read"}) {
                    Realms.kept(sp).remove(k);
                }
                SoulDataHelper.get(sp).orElseThrow().getQuests().clear();
                if (sp.level().dimension() != Level.OVERWORLD) {
                    Realms.goHome(sp);
                }
                PlayerSoulApi.setRank(sp, Rank.AWAKENED);
                sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "ssbleach quiz reset @s");
                sp.getInventory().clearContent();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HELL_BUTTERFLY.get()));
                sp.server.overworld().setDayTime(1500);
                com.shadowslavemod.quest.Quests.onMilestone(sp);
            });
            case 41 -> mc.options.renderDistance().set(10);
            case 130 -> run(mc, sp -> {
                say("the first quest starts by itself", quest(sp, "five_masks", false), "");
                for (int i = 0; i < 5; i++) {
                    var h = com.ssbleach.hollow.ModEntities.LESSER_HOLLOW.get().create(sp.serverLevel());
                    h.setNoAi(true);
                    h.setPos(sp.getX() + 2, sp.getY(), sp.getZ());
                    sp.serverLevel().addFreshEntity(h);
                    h.hurt(sp.damageSources().playerAttack(sp), 100000);
                }
            });
            case 160 -> run(mc, sp -> say("five masks finish it, and the next begins", quest(sp, "five_masks", true) && quest(sp, "the_butterfly", false), sp.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
            case 170 -> {
                mc.setScreen(null);
                run(mc, sp -> sp.getCooldowns().removeCooldown(ModItems.HELL_BUTTERFLY.get()));
            }
            case 175 -> mc.options.keyUse.setDown(true);
            case 202 -> shot(mc, "butterfly");
            case 235 -> {
                mc.options.keyUse.setDown(false);
                run(mc, sp -> {
                    say("the butterfly leads to the Seireitei", sp.level().dimension() == Seireitei.LEVEL, sp.level().dimension().location() + " " + sp.position());
                    say("its quest is done", quest(sp, "the_butterfly", true) && quest(sp, "a_name", false), "");
                });
            }
            case 390 -> {
                say("the quiz opens here too", mc.screen instanceof com.ssbleach.client.QuizScreen, mc.screen);
                for (int i = 0; i < 6 && mc.screen != null; i++) {
                    press(mc, i % 3);
                }
            }
            case 410 -> run(mc, sp -> {
                say("answering gives a blade and moves the quest on", com.ssbleach.zanpakuto.ZanpakutoEvents.carries(sp) && quest(sp, "the_captain", false), "");
                sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                sp.serverLevel().getAllEntities().forEach(e -> { });
                long n = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(200), e -> e instanceof Townsfolk).size();
                say("people are home", n >= 1, n + " so far");
            });
            case 411 -> {
                mc.options.hideGui = true;
                mc.options.fov().set(75);
            }
            case 700 -> shot(mc, "arrive");
            case 701 -> see(mc, 0, 92, 60, 180, 24);
            case 860 -> shot(mc, "above");
            case 861 -> see(mc, 0, 68, 2, 180, 4);
            case 960 -> shot(mc, "hall");
            case 961 -> see(mc, 0, 68, -38, 180, 4);
            case 1010 -> shot(mc, "captain");
            case 1011 -> see(mc, -11, 65, 27, 90, 4);
            case 1070 -> shot(mc, "smithy");
            case 1071 -> see(mc, -21, 64, 27, 90, 6);
            case 1110 -> shot(mc, "smith");
            case 1111 -> see(mc, 14, 64.5, 27, -90, 4);
            case 1170 -> shot(mc, "shop");
            case 1171 -> see(mc, -28, 64.4, -13, 90, 4);
            case 1230 -> shot(mc, "archive");
            case 1231 -> see(mc, 34, 64.5, -14, -90, 6);
            case 1290 -> shot(mc, "yard");
            case 1291 -> see(mc, -24, 70, 38, 50, 22);
            case 1370 -> shot(mc, "garden");
            case 1371 -> see(mc, -20, 68, -36, 125, -10);
            case 1440 -> shot(mc, "pagoda");
            case 1441 -> see(mc, 46, 66, -32, 180, -4);
            case 1500 -> shot(mc, "sealed");
            case 1501 -> {
                time(mc, 13400);
                see(mc, 3, 65, 40, 170, 2);
            }
            case 1600 -> shot(mc, "dusk");
            case 1601 -> see(mc, 0, 96, 84, 180, 28);
            case 1700 -> shot(mc, "night_above");
            // Talking
            case 1701 -> {
                time(mc, 2000);
                mc.options.hideGui = false;
                see(mc, 0, 67, -44, 180, 0);
            }
            case 1750 -> talk(mc, Role.CAPTAIN);
            case 1820 -> {
                say("the talk screen opens", mc.screen instanceof TalkScreen, mc.screen);
                shot(mc, "talk_captain");
                press(mc, 1); // a patrol
            }
            case 1860 -> shot(mc, "talk_patrol");
            case 1861 -> {
                mc.setScreen(null);
                run(mc, sp -> {
                    say("meeting her moves the quest on", quest(sp, "the_captain", true) && quest(sp, "around_town", false), "");
                    sp.getInventory().add(new ItemStack(ModItems.MASK_SHARD.get(), 64));
                    sp.getInventory().add(new ItemStack(ModItems.REISHI_DUST.get(), 64));
                    sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                });
                see(mc, -23, 64, 28, 90, 0);
            }
            case 1900 -> talk(mc, Role.SMITH);
            case 1960 -> {
                shot(mc, "talk_smith");
                press(mc, 0); // temper
            }
            case 1985 -> run(mc, sp -> {
                var z = com.ssbleach.zanpakuto.ZanpakutoEvents.carried(sp);
                say("tempering works and is paid for", z != null && z.temper() == 1 && sp.getInventory().countItem(ModItems.MASK_SHARD.get()) == 62 && sp.getInventory().countItem(ModItems.REISHI_DUST.get()) == 52, z + " " + sp.getInventory().countItem(ModItems.MASK_SHARD.get()) + " " + sp.getInventory().countItem(ModItems.REISHI_DUST.get()));
            });
            case 1990 -> press(mc, 1); // a new design
            case 2010 -> run(mc, sp -> say("so does a new design", com.ssbleach.zanpakuto.ZanpakutoEvents.carried(sp).look() == 1 && sp.getInventory().countItem(ModItems.REISHI_DUST.get()) == 44, sp.getInventory().countItem(ModItems.REISHI_DUST.get())));
            case 2011 -> {
                mc.setScreen(null);
                see(mc, 20, 64, 27, -90, 0);
            }
            case 2050 -> talk(mc, Role.TRADER);
            case 2080 -> press(mc, 0);
            case 2110 -> {
                say("the shop opens", mc.screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen, mc.screen);
                shot(mc, "shop_screen");
            }
            case 2111 -> {
                mc.player.closeContainer();
                see(mc, -35, 64, -13, 90, 0);
            }
            case 2150 -> talk(mc, Role.ARCHIVIST);
            case 2210 -> {
                shot(mc, "talk_archivist");
                press(mc, 0);
            }
            case 2230 -> {
                mc.setScreen(null);
                run(mc, sp -> say("she lends a book, and everyone is met", sp.getInventory().countItem(net.minecraft.world.item.Items.WRITTEN_BOOK) == 1 && quest(sp, "around_town", true) && quest(sp, "into_the_white", false), sp.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
            }
            case 2235 -> run(mc, sp -> {
                var at = new net.minecraft.core.BlockPos(0, 63, 40);
                boolean broke = sp.gameMode.destroyBlock(at);
                say("nobody can break the town", !broke && !sp.level().getBlockState(at).isAir(), sp.level().getBlockState(at));
                say("the key works from here", HuecoMundo.cross(sp) && sp.level().dimension() == HuecoMundo.LEVEL && quest(sp, "into_the_white", true) || HuecoMundo.refuses(sp) == null, sp.level().dimension().location());
            });
            case 2300 -> run(mc, sp -> {
                say("that quest is done too", quest(sp, "into_the_white", true) && quest(sp, "thin_them_out", false), "");
                say("the way back goes to the Overworld", Seireitei.cross(sp) && Seireitei.cross(sp) && sp.level().dimension() == Level.OVERWORLD, sp.level().dimension().location() + " " + sp.position());
            });
            case 2340 -> mc.stop();
            default -> { }
        }
        if ((t < 230 || t > 412 && t < 1701) && mc.screen != null) {
            mc.setScreen(null);
        }
    }

    private TownShots() {
    }
}
