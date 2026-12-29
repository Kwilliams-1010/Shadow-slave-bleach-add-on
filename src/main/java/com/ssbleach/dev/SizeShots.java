package com.ssbleach.dev;

import com.mojang.authlib.GameProfile;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Design;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

/** Everybody in a row, seen from the side, each with another weapon. Left out of the jar. */
final class SizeShots {
    private static final List<RemotePlayer> ROW = new ArrayList<>();
    private static final List<List<ItemStack>> PAGES = new ArrayList<>();

    private SizeShots() {
    }

    private static ItemStack like(int kind, int out) {
        for (ItemStack s : DevAccess.made(600)) {
            var z = DevAccess.of(s);
            if (z.style() == Style.values()[kind / 2] && Design.of(z).arm() == kind % 2) {
                s.getTag().putInt("released", out);
                return s;
            }
        }
        throw new IllegalStateException();
    }

    static void tick(Minecraft mc, int t) {
        if (t == 1) {
            for (int out = 1; out <= 2; out++) {
                for (int p = 0; p < 4; p++) {
                    List<ItemStack> l = new ArrayList<>();
                    for (int i = 0; i < 4; i++) {
                        l.add(like(p * 4 + i, out));
                    }
                    PAGES.add(l);
                }
            }
            PAGES.add(new ArrayList<>(DevAccess.made(4)));
            PAGES.add(List.of(new ItemStack(ModItems.ZANGETSU.get()), new ItemStack(ModItems.SENBONZAKURA.get()), new ItemStack(ModItems.HYORINMARU.get()), new ItemStack(ModItems.RYUJIN_JAKKA.get())));
            for (int kind : new int[] {14, 5, 0, 4, 13}) {
                PAGES.add(java.util.stream.IntStream.range(0, 4).mapToObj(i -> like(kind, 1)).toList());
            }
            SceneShots.server(mc, sp -> {
                com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
                com.shadowslavemod.api.soul.PlayerSoulApi.setAspect(sp, null);
                var home = sp.server.overworld();
                home.setDayTime(3000);
                sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                home.setWeatherParameters(6000, 0, false, false);
                sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                home.getChunk(56, 56);
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(800, -64, 800, 1000, 320, 1000)).forEach(net.minecraft.world.entity.Entity::discard);
                sp.teleportTo(home, 900.5, home.getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 0, 8);
            });
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(60);
        }
        if (t == 60) {
            mc.setScreen(null);
            SceneShots.server(mc, sp -> sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard));
            mc.options.hideGui = true;
            for (int i = 0; i < 4; i++) {
                RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "p" + i));
                double x = 900.5 + 4.6 - i * 3.0;
                p.setPos(x, mc.player.getY(), 906.4);
                p.xo = p.xOld = x;
                p.yo = p.yOld = p.getY();
                p.zo = p.zOld = p.getZ();
                p.setYRot(-60);
                p.yRotO = -60;
                p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = -60;
                mc.level.addPlayer(-900 - i, p);
                p.setId(-900 - i);
                ROW.add(p);
            }
        }
        int last = 70 + (PAGES.size() + 8) * 30;
        if (t >= last && t < last + 4 * 34) { // and very close
            int n = (t - last) / 34, q = (t - last) % 34;
            if (q == 0) {
                mc.options.hideGui = true;
                mc.options.fov().set(38);
                SceneShots.server(mc, sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
                RemotePlayer p = ROW.get(0);
                p.setPos(899.9, mc.player.getY(), 903.6);
                p.xo = p.xOld = 899.9;
                p.yo = p.yOld = p.getY();
                p.zo = p.zOld = 903.6;
                p.setItemInHand(InteractionHand.MAIN_HAND, like(new int[] {5, 14, 1, 15}[n], 1));
            }
            if (q == 30) {
                ScreenShots.shot(mc, "z_near_" + n);
            }
            return;
        }
        int k = (t - 70) / 30, r = (t - 70) % 30;
        if (t >= 70 && k < PAGES.size()) {
            if (r == 0) {
                for (int i = 0; i < 4; i++) {
                    ROW.get(i).setItemInHand(InteractionHand.MAIN_HAND, PAGES.get(k).get(i));
                }
            }
            if (k >= 10) { // the same swing, four moments of it
                float[] at = {0.20f, 0.36f, 0.50f, 0.66f};
                for (int i = 0; i < 4; i++) {
                    ROW.get(i).attackAnim = ROW.get(i).oAttackAnim = at[i];
                    ROW.get(i).swingingArm = InteractionHand.MAIN_HAND;
                }
            } else {
                ROW.forEach(p -> p.attackAnim = p.oAttackAnim = 0);
            }
            if (r == 26) {
                ScreenShots.shot(mc, "z_" + (char) ('a' + k));
            }
        } else if (t >= 70 && k < PAGES.size() + 8) { // through your own eyes
            int[] which = {5, 1, 14, 15, 5, 0, 14, 5};
            int n = k - PAGES.size();
            mc.options.hideGui = false;
            if (r == 0) {
                ROW.forEach(p -> p.setPos(0, -200, 0));
                SceneShots.server(mc, sp -> {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.BLOOD, Style.values()[which[n] / 2], which[n] % 2));
                    DevAccess.release(sp, n == 5 ? 0 : n == 4 ? 2 : 1);
                });
            }
            if (n >= 6 && r == 20) {
                mc.player.attackAnim = 0;
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
            if (r == 23 && n >= 6 || r == 24 && n >= 6 || r == 22 && n >= 6) {
                ScreenShots.shot(mc, "z_eye_swing_" + n + (r == 23 ? "" : "_" + r));
            }
            if (r == 22) {
                ScreenShots.shot(mc, "z_eye_" + n);
            }
        } else if (t >= 70) {
            mc.stop();
        }
    }
}
