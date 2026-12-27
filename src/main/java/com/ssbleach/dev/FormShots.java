package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.world.level.levelgen.Heightmap;

/** One player for each element: as a Hollow, an Unmasked, a Maskbearer and a Reaper, with every weapon. Left out of the jar. */
final class FormShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static int at, waited;

    private FormShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "f_" + n));
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void camera(int after, CameraType c, int fov, boolean gui) {
        client(after, mc -> {
            mc.options.setCameraType(c);
            mc.options.fov().set(fov);
            mc.options.hideGui = !gui;
        });
    }

    private static void turn(ServerPlayer sp, float yaw) {
        sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), yaw, 0);
    }

    private static void plan() {
        server(40, sp -> {
            sp.server.overworld().getChunk(900 >> 4, 900 >> 4);
            sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 200, 0);
            sp.server.overworld().setDayTime(3000);
            sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            sp.setGameMode(GameType.CREATIVE);
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            sp.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ROBE.get()));
            sp.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
            sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
        });
        client(60, mc -> mc.setScreen(null));
        if (Boolean.getBoolean("ssbleach.quick")) {
            quick();
            return;
        }
        for (Element e : Element.values()) {
            int i = e.ordinal();
            String n = e.name().toLowerCase(Locale.ROOT);
            Style s = Style.values()[i % 4];
            server(1, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, e, s, i / 4));
                DevAccess.release(sp, 0);
                KinProbe.become(sp, Kin.HOLLOW);
                turn(sp, 200);
            });
            camera(1, CameraType.THIRD_PERSON_FRONT, 48, false);
            shot(16, n + "_hollow");
            server(1, sp -> {
                KinProbe.become(sp, Kin.UNMASKED);
                KinProbe.rested(sp);
                Kindred.power(sp);
            });
            shot(16, n + "_unfolded");
            camera(1, CameraType.THIRD_PERSON_BACK, 48, false);
            shot(10, n + "_unfolded_back");
            camera(1, CameraType.THIRD_PERSON_FRONT, 48, false);
            server(1, sp -> {
                KinProbe.earn(sp, Kin.REAPER);
                KinProbe.maskRested(sp);
                sp.setShiftKeyDown(true);
                Kindred.power(sp);
                sp.setShiftKeyDown(false);
                DevAccess.release(sp, 1);
            });
            shot(16, n + "_bearer");
            server(1, sp -> {
                KinProbe.become(sp, Kin.REAPER);
                DevAccess.release(sp, 2);
                Kindred.changed(sp);
                turn(sp, 230);
            });
            shot(24, n + "_bankai");
            camera(1, CameraType.THIRD_PERSON_BACK, 60, false);
            shot(10, n + "_bankai_back");
            camera(1, CameraType.FIRST_PERSON, 70, true);
            server(1, sp -> {
                ItemStack b = sp.getMainHandItem().copy();
                for (int k = 0; k < 8; k++) { // all the others along the bar
                    ItemStack o = b;
                    o = k == 0 ? b : DevAccess.bladeOf(sp, Element.values()[(i + k) % 8], Style.values()[(i + k) % 4], k / 4);
                    o.getOrCreateTag().putInt("released", k == 0 ? 2 : 1 + k % 2);
                    sp.getInventory().setItem(k, o);
                }
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, e, s, i / 4));
                DevAccess.release(sp, 1);
            });
            shot(16, n + "_hand");
        }
        // the ones with forms of their own
        for (Object[] v : new Object[][] {{"vigil", Kin.WAKEFUL, Element.MOON, Style.FANG}, {"heart", Kin.KEEPSAKER, Element.FLAME, Style.WARD}}) {
            server(1, sp -> {
                ItemStack b = DevAccess.bladeOf(sp, (Element) v[2], (Style) v[3], 0);
                DevAccess.release(sp, 0);
                KinProbe.become(sp, (Kin) v[1]);
                sp.setItemInHand(InteractionHand.MAIN_HAND, v[1] == Kin.KEEPSAKER ? new ItemStack(Items.CLOCK) : b);
                KinProbe.rested(sp);
                KinProbe.formRested(sp);
                if (v[1] == Kin.KEEPSAKER) {
                    Kindred.power(sp);
                }
                sp.setShiftKeyDown(true);
                say(v[0] + " starts", Kindred.power(sp) && Kindred.formed(sp), Kindred.of(sp));
                sp.setShiftKeyDown(false);
                turn(sp, 200);
            });
            camera(1, CameraType.THIRD_PERSON_FRONT, 48, false);
            shot(30, (String) v[0]);
            camera(1, CameraType.THIRD_PERSON_BACK, 48, false);
            shot(10, v[0] + "_back");
        }
        quick();
    }

    private static void quick() {
        server(1, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.ICE, Style.FANG, 0));
            KinProbe.become(sp, Kin.WAKEFUL);
            DevAccess.release(sp, 2);
        });
        camera(1, CameraType.THIRD_PERSON_FRONT, 48, false);
        shot(40, "bow_bankai");
        server(1, sp -> {
            KinProbe.become(sp, Kin.HOLLOW);
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            DevAccess.release(sp, 1);
        });
        shot(40, "small_claws");
        server(1, sp -> {
            say("claws grow in Shikai", DevAccess.form(sp.getMainHandItem()) == 2 && DevAccess.released(sp.getMainHandItem()) == 1, sp.getMainHandItem().getTag());
            turn(sp, 110);
        });
        camera(1, CameraType.THIRD_PERSON_FRONT, 30, false);
        shot(20, "claws_close");
        server(1, sp -> DevAccess.release(sp, 2));
        shot(20, "claws_bankai");
        camera(1, CameraType.THIRD_PERSON_FRONT, 48, false);
        server(1, sp -> {
            KinProbe.earn(sp, Kin.REAPER);
            DevAccess.release(sp, 0);
        });
        shot(40, "hip");
        for (Kin k : new Kin[] {Kin.REAPER, Kin.HOLLOW, Kin.WAKEFUL, Kin.KEEPSAKER}) {
            server(1, sp -> {
                PlayerSoulApi.setRank(sp, Rank.ASCENDED);
                KinProbe.become(sp, k);
                Kindred.open(sp);
            });
            shot(15, "sheet_" + k.id());
        }
        client(10, Minecraft::stop);
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty()) {
            plan();
        }
        var server = mc.getSingleplayerServer();
        if (PENDING.get() > 0 || at >= STEPS.size()) {
            return;
        }
        Object[] s = STEPS.get(at);
        if (waited++ < (int) s[0]) {
            return;
        }
        waited = 0;
        at++;
        if (s[1] == null) {
            ((Consumer<Minecraft>) s[2]).accept(mc);
            return;
        }
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                ((Consumer<ServerPlayer>) s[1]).accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable x) {
                SsBleach.LOG.error("[real] FAIL the tour itself, step " + at, x);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }
}
