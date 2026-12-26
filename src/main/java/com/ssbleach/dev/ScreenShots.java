package com.ssbleach.dev;

import com.ssbleach.SsBleach;
import com.ssbleach.client.QuizScreen;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.DevAccess;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Pictures of the add-on's screens, for checking them by eye. Left out of the finished jar. */
public final class ScreenShots {
    private static int ticks;

    public static void attach() {
        MinecraftForge.EVENT_BUS.addListener(ScreenShots::tick);
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.getOverlay() != null || ticks == 0 && mc.screen == null) {
            return;
        }
        switch (++ticks) {
            case 40 -> mc.setScreen(new QuizScreen());
            case 60 -> shot(mc, "quiz1");
            case 61 -> ((AbstractButton) mc.screen.children().get(0)).onPress();
            case 80 -> shot(mc, "quiz2");
            case 81 -> mc.setScreen(new Blades());
            case 100 -> shot(mc, "blades");
            case 101 -> com.shadowslavemod.client.GuideScreen.open();
            case 120 -> shot(mc, "guide");
            case 121 -> openHandbook();
            case 140 -> shot(mc, "handbook");
            case 141 -> mc.stop();
            default -> { }
        }
    }

    /** Picks our book the way GuideScreen's own constructor does: by its place on the shelf. */
    private static void openHandbook() {
        try {
            java.lang.reflect.Method books = com.shadowslavemod.client.GuideScreen.class.getDeclaredMethod("books");
            books.setAccessible(true);
            List<?> all = (List<?>) books.invoke(null);
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).toString().contains("Shinigami")) {
                    SsBleach.LOG.info("[screens] handbook is book {} of {}", i + 1, all.size());
                    Minecraft.getInstance().setScreen(new com.shadowslavemod.client.GuideScreen(i));
                }
            }
        } catch (ReflectiveOperationException e) {
            SsBleach.LOG.error("[screens] no handbook", e);
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> SsBleach.LOG.info("[screens] {}", c.getString()));
    }

    private static final class Blades extends Screen {
        private Blades() {
            super(Component.literal("blades"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF30343C);
            g.pose().pushPose();
            g.pose().scale(2, 2, 1);
            List<ItemStack> all = DevAccess.stacks();
            for (int i = 0; i < all.size(); i++) {
                g.renderItem(all.get(i), 4 + i % 8 * 18, 4 + i / 8 * 18);
            }
            g.renderItem(new ItemStack(ModItems.ZANGETSU.get()), 4 + 8 * 18, 4);
            g.pose().popPose();
            g.renderComponentTooltip(font, all.get(9).getTooltipLines(null, TooltipFlag.NORMAL), 6, height - 100);
        }
    }

    private ScreenShots() {
    }
}
