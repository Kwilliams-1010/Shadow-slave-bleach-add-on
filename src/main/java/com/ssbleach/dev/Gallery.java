package com.ssbleach.dev;

import com.mojang.math.Axis;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.DevAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Everything held, very close. Left out of the jar. */
final class Gallery {
    static void tick(Minecraft mc, int t) {
        if (t % 40 == 5) {
            int k = t / 40;
            if (k > 0 && k <= 5) {
                ScreenShots.shot(mc, "g_" + k);
            }
            if (k == 6) {
                mc.stop();
            }
        }
        if (t % 40 == 7) {
            mc.setScreen(new Page(t / 40 + 1));
        }
    }

    private static List<ItemStack> on(int page) {
        List<ItemStack> out = new ArrayList<>();
        List<ItemStack> all = DevAccess.made(16);
        if (page == 1 || page == 2) {
            for (int i = 0; i < 6; i++) {
                ItemStack s = all.get(i + (page - 1) * 8).copy();
                if (page == 2) {
                    s.getTag().putInt("released", 1 + i % 2);
                }
                out.add(s);
            }
        } else if (page == 3) {
            for (var i : List.of(ModItems.ZANGETSU, ModItems.SENBONZAKURA, ModItems.HYORINMARU, ModItems.RYUJIN_JAKKA, ModItems.KYOKA_SUIGETSU, ModItems.KOTAE)) {
                out.add(new ItemStack(i.get()));
            }
        } else {
            for (var i : page == 4 ? List.of(ModItems.INTACT_MASK, ModItems.MASK_SHARD, ModItems.SOUL_CANDY, ModItems.MENOS_CLOTH, ModItems.GARGANTA_KEY, ModItems.HELL_BUTTERFLY) : List.of(ModItems.HOURGLASS_STEEL, ModItems.WATCH_SILVER, ModItems.FETTER_IRON, ModItems.PLUMB_LINE, ModItems.DAWN_THREAD, ModItems.REMEMBERING_GLASS)) {
                out.add(new ItemStack(i.get()));
            }
        }
        return out;
    }

    private static final class Page extends Screen {
        private final List<ItemStack> all;
        private final boolean swords;

        Page(int page) {
            super(Component.empty());
            all = on(page);
            swords = page <= 3;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF3A404C);
            float big = swords ? 250 : 150;
            for (int i = 0; i < all.size(); i++) {
                g.pose().pushPose();
                g.pose().translate(width * (1 + 2 * (i % 3)) / 6f, height * (1 + 2 * (i / 3)) / 4f, 300);
                g.pose().mulPoseMatrix(new org.joml.Matrix4f().scaling(1, -1, 1));
                g.pose().scale(big, big, big);
                com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
                g.pose().mulPose(Axis.YP.rotationDegrees(180 + (swords ? 18 : 28)));
                g.pose().mulPose(Axis.XP.rotationDegrees(-10));
                minecraft.getItemRenderer().renderStatic(all.get(i), ItemDisplayContext.FIXED, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource(), minecraft.level, 0);
                g.flush();
                g.pose().popPose();
            }
        }
    }
}
