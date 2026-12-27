package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Townsfolk;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Every race on a real player, front and back, and the screens. Left out of the jar. */
final class KinShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static int held;
    /** Race, rank, robes on, power on, and whether it was earned. */
    private static final Object[][] LOOKS = {{"hollow1", Kin.HOLLOW, Rank.SLEEPER, true, false}, {"hollow2", Kin.HOLLOW, Rank.AWAKENED, true, false}, {"hollow3", Kin.HOLLOW, Rank.TRANSCENDENT, true, false}, {"unmasked", Kin.UNMASKED, Rank.TRANSCENDENT, true, false}, {"unfolded", Kin.UNMASKED, Rank.TRANSCENDENT, true, true}, {"wakeful", Kin.WAKEFUL, Rank.TRANSCENDENT, true, false}, {"keepsaker", Kin.KEEPSAKER, Rank.TRANSCENDENT, false, false}, {"bearer", Kin.BEARER, Rank.TRANSCENDENT, true, false}, {"bearer_on", Kin.BEARER, Rank.TRANSCENDENT, true, true}, {"broken", Kin.UNMASKED, Rank.TRANSCENDENT, true, false, 1}, {"broken_open", Kin.UNMASKED, Rank.TRANSCENDENT, true, true, 1}, {"bare3", Kin.HOLLOW, Rank.TRANSCENDENT, false, false}};

    private KinShots() {
    }

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                what.accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable t) {
                SsBleach.LOG.error("[real] FAIL the tour itself", t);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "k_" + n);
    }

    static void tick(Minecraft mc, int t) {
        t -= held;
        if (PENDING.get() > 0) {
            held++;
            return;
        }
        int looks = 200, talk = looks + LOOKS.length * 90;
        if (t >= looks && t < talk) {
            look(mc, LOOKS[(t - looks) / 90], (t - looks) % 90);
            return;
        }
        if (t >= talk) {
            later(mc, t - talk);
            return;
        }
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.server.overworld().setDayTime(3000);
                sp.server.overworld().getChunk(900 >> 4, 900 >> 4); // the height is only known once the ground is there
                sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 200, 0);
                sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                PlayerSoulApi.setRank(sp, Rank.SLEEPER);
                sp.setGameMode(GameType.CREATIVE);
                ItemStack b = DevAccess.realBlade(sp);
                sp.getInventory().clearContent();
                sp.setItemInHand(InteractionHand.MAIN_HAND, b);
                say("this player has a blade", !b.isEmpty() && ZanpakutoEvents.carries(sp), b.getHoverName().getString());
                KinProbe.forget(sp);
                Kindred.hint(sp, new byte[] {3, 0, 3, 1, 2, 1});
            });
            case 140 -> {
                say("the choice opens by itself", mc.screen != null && mc.screen.getClass().getSimpleName().equals("KinScreen"), mc.screen);
                shot(mc, "choose");
            }
            case 144 -> {
                if (mc.screen != null) { // the first picture, and then the button twice
                    double w = mc.screen.width;
                    mc.screen.mouseClicked(w / 2 - 62, mc.screen.height / 2.0 - 70, 0);
                    mc.screen.mouseClicked(w / 2, mc.screen.height / 2.0 + 105, 0);
                }
            }
            case 147 -> {
                shot(mc, "sure");
                if (mc.screen != null) {
                    mc.screen.mouseClicked(mc.screen.width / 2.0, mc.screen.height / 2.0 + 105, 0);
                }
            }
            case 165 -> run(mc, sp -> say("and clicking it works", Kindred.of(sp) == Kin.HOLLOW, Kindred.of(sp)));
            default -> { }
        }
    }

    private static void look(Minecraft mc, Object[] v, int t) {
        String n = (String) v[0];
        switch (t) {
            case 0 -> run(mc, sp -> {
                mc.execute(() -> {
                    mc.setScreen(null);
                    mc.options.hideGui = true;
                    mc.options.fov().set(36);
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                });
                PlayerSoulApi.setRank(sp, (Rank) v[2]);
                if (v.length > 5) {
                    KinProbe.earn(sp, Kin.HOLLOW);
                } else {
                    KinProbe.become(sp, (Kin) v[1]);
                }
                KinProbe.rested(sp);
                boolean robes = (boolean) v[3];
                sp.setItemSlot(EquipmentSlot.CHEST, robes ? new ItemStack(ModItems.ROBE.get()) : ItemStack.EMPTY);
                sp.setItemSlot(EquipmentSlot.LEGS, robes ? new ItemStack(ModItems.HAKAMA.get()) : ItemStack.EMPTY);
                sp.setItemSlot(EquipmentSlot.FEET, robes ? new ItemStack(ModItems.SANDALS.get()) : ItemStack.EMPTY);
                if (v[1] == Kin.KEEPSAKER) {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLOCK));
                    Kindred.power(sp);
                } else if (!com.ssbleach.zanpakuto.ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.realBlade(sp));
                }
                if ((boolean) v[4]) {
                    KinProbe.maskRested(sp);
                    sp.setShiftKeyDown(v[1] == Kin.BEARER);
                    say(n + " power", Kindred.power(sp), "");
                    sp.setShiftKeyDown(false);
                }
                sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), 200, 0);
            });
            case 45 -> shot(mc, n);
            case 46 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 60 -> shot(mc, n + "_back");
            case 61 -> {
                mc.options.hideGui = false;
                mc.options.fov().set(70);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                if (v[1] == Kin.WAKEFUL) {
                    mc.options.keyUse.setDown(true);
                }
            }
            case 84 -> {
                shot(mc, n + "_hand");
                mc.options.keyUse.setDown(false);
            }
            default -> { }
        }
    }

    private static void later(Minecraft mc, int t) {
        switch (t) {
            case 0 -> run(mc, sp -> {
                mc.execute(() -> mc.options.fov().set(70));
                KinProbe.become(sp, Kin.HOLLOW);
                KinProbe.did(sp, Kin.HOLLOW, 0, 12);
                Kindred.open(sp);
            });
            case 20 -> shot(mc, "sheet");
            case 21 -> run(mc, sp -> {
                mc.execute(() -> mc.setScreen(null));
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.realBlade(sp));
                sp.getInventory().setItem(1, new ItemStack(ModItems.UNWRITTEN_NAME.get()));
                com.ssbleach.realm.Realms.rememberHome(sp);
                sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "ssbleach seireitei");
            });
            case 160 -> run(mc, sp -> {
                mc.execute(() -> mc.setScreen(null));
                for (String f : new String[] {"kin_captain_hollow", "kin_gatekeeper_hollow"}) {
                    com.ssbleach.realm.Realms.kept(sp).getCompound("ssbleach").remove(f);
                }
                com.ssbleach.realm.Realms.mark(sp, "met_captain");
                Townsfolk c = sp.serverLevel().getEntitiesOfClass(Townsfolk.class, sp.getBoundingBox().inflate(200, 60, 200), f -> f.role() == Role.GATEKEEPER || f.role() == Role.GUARD).stream().min(java.util.Comparator.comparing(f -> f.distanceToSqr(sp))).orElse(null);
                say("there's a guard to talk to", c != null, c);
                if (c != null) {
                    sp.connection.teleport(c.getX(), c.getY(), c.getZ() + 2, 180, 0);
                    c.interact(sp, InteractionHand.MAIN_HAND);
                }
            });
            case 210 -> {
                mc.options.hideGui = false;
                shot(mc, "noticed");
            }
            case 215 -> mc.setScreen(null);
            case 235 -> shot(mc, "hotbar");
            case 245 -> mc.stop();
            default -> { }
        }
    }
}
