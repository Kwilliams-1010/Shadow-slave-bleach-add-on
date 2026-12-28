package com.ssbleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.ssbleach.SsBleach;
import com.ssbleach.item.RememberingGlass;
import com.ssbleach.net.Net;
import com.ssbleach.rematch.Lessons;
import com.ssbleach.rematch.Rematches;
import com.ssbleach.rematch.Twists;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** The Remembering Glass: who's in it on the left, them in the middle, and how you'd like to remember them on the right. */
public final class GlassScreen extends Screen {
    private static final int WIDE = 404, HIGH = 218, LIST = 112, FACE = 104, EACH = 2 + Rematches.LEVELS;
    private static final String K = "rematch.ssbleach.";
    private static int boss, level = 1;
    private final int[] v;
    private final LivingEntity[] who = new LivingEntity[RememberingGlass.ALL.size()];
    private int left, top;

    private GlassScreen(int[] v) {
        super(Component.translatable("item.ssbleach.remembering_glass"));
        this.v = v;
        if (open(boss) == 0) {
            for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
                if (open(k) > 0) {
                    boss = k;
                    break;
                }
            }
        }
        level = Mth.clamp(open(boss), 1, Rematches.LEVELS);
    }

    public static void open(int[] v) {
        if (v.length == RememberingGlass.ALL.size() * EACH) {
            Minecraft.getInstance().setScreen(new GlassScreen(v));
        }
    }

    static void pick(int k, int t) {
        boss = k;
        level = t;
    }

    private int best(int k) {
        return v[k * EACH];
    }

    private int open(int k) {
        return v[k * EACH + 1];
    }

    private int time(int k, int t) {
        return v[k * EACH + 1 + t];
    }

    private static String id(int k) {
        return RememberingGlass.ALL.get(k)[1];
    }

    private static Component name(int k) {
        return Component.translatable("entity.ssbleach." + id(k));
    }

    @Override
    protected void init() {
        for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
            if (open(k) > 0) {
                Fine.skin(SsBleach.id("textures/entity/" + id(k) + ".png")); // they take a moment to read
            }
        }
        left = (width - WIDE) / 2;
        top = Math.max(4, (height - HIGH) / 2);
        for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
            int n = k;
            addRenderableWidget(new Row(left + 8, top + 26 + k * 29, LIST - 8, 27, () -> open(n) > 0, () -> {
                boss = n;
                level = Mth.clamp(open(n), 1, Rematches.LEVELS);
            }, (g, b, on) -> {
                boolean can = open(n) > 0;
                g.drawString(font, font.plainSubstrByWidth(can ? name(n).getString().split(",")[0] : "?", LIST - 20), b.getX() + 6, b.getY() + 5, !can ? 0x5E6472 : boss == n ? 0xFFFFFF : 0xC9CCD8);
                for (int t = 1; t <= Rematches.LEVELS; t++) {
                    int x = b.getX() + 6 + (t - 1) * 10, y = b.getY() + 17;
                    g.fill(x, y, x + 8, y + 4, t <= best(n) ? 0xFF000000 | Rematches.color(t) : 0xFF30343F);
                }
            }, () -> boss == n));
        }
        int x = left + LIST + FACE + 8, w = WIDE - LIST - FACE - 16;
        for (int t = 1; t <= Rematches.LEVELS; t++) {
            int n = t;
            addRenderableWidget(new Row(x, top + 26 + (t - 1) * 16, w, 15, () -> n <= open(boss), () -> level = n, (g, b, on) -> {
                boolean can = n <= open(boss);
                g.drawString(font, Component.translatable(can ? K + "level." + n : K + "shut"), b.getX() + 6, b.getY() + 4, !can ? 0x5E6472 : Rematches.color(n));
                if (time(boss, n) > 0) {
                    String c = Rematches.clock(time(boss, n));
                    g.drawString(font, c, b.getX() + b.getWidth() - 5 - font.width(c), b.getY() + 4, 0xA8B2C4);
                }
            }, () -> level == n));
        }
        addRenderableWidget(new Row(x, top + HIGH - 26, w, 18, () -> level <= open(boss), () -> {
            Net.again(boss, level);
            onClose();
        }, (g, b, on) -> {
            Component c = Component.translatable(K + "fight", (int) Rematches.cost(level));
            g.drawString(font, c, b.getX() + (b.getWidth() - font.width(c)) / 2, b.getY() + 5, 0xF2D68A);
        }, () -> false));
    }

    private LivingEntity face(int k) {
        if (who[k] == null && minecraft.level != null) {
            var type = ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(id(k)));
            who[k] = type != null && type.create(minecraft.level) instanceof LivingEntity e ? e : null;
            if (who[k] instanceof com.ssbleach.hollow.GrandFisher f) { // out of the sand, to be looked at
                var tag = new net.minecraft.nbt.CompoundTag();
                f.addAdditionalSaveData(tag);
                tag.putBoolean("buried", false);
                f.readAdditionalSaveData(tag);
            }
        }
        return who[k];
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int right = left + WIDE, bottom = top + HIGH;
        RenderSystem.enableBlend();
        g.fillGradient(left - 1, top - 1, right + 1, bottom + 1, 0xFFA9BCD8, 0xFF58688A);
        g.fillGradient(left, top, right, bottom, 0xF8161A26, 0xF80B0D15);
        g.drawString(font, title, left + 10, top + 9, 0xBFD4FF);
        int fx = left + LIST + 4, fr = fx + FACE - 4;
        g.fillGradient(fx, top + 26, fr, bottom - 8, 0xFF2C3650, 0xFF10131D);
        LivingEntity e = open(boss) > 0 ? face(boss) : null;
        if (e != null) {
            g.enableScissor(fx, top + 26, fr, bottom - 8);
            int size = (int) ((boss == 4 ? 0.72f : 1) * Math.min(136 / Math.max(1, e.getBbHeight()), 92 / Math.max(1, e.getBbWidth())));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, (fx + fr) / 2, bottom - 20, size, (fx + fr) / 2f - mx, top + 90 - my, e);
            g.disableScissor();
        }
        int x = left + LIST + FACE + 8, w = WIDE - LIST - FACE - 16, y = top + 26 + Rematches.LEVELS * 16 + 4;
        if (open(boss) > 0) {
            y = write(g, level == 1 ? Component.translatable(K + "same") : Component.translatable(K + "facts", Math.round(Rematches.more(level) * 100 - 100), Math.round(Rematches.harder(level) * 100 - 100)), x, y, w, 0xC9CCD8);
            if (level >= Twists.FIRST) {
                y = write(g, twist(0), x, y, w, 0xFFB08A);
            }
            if (level >= Twists.SECOND) {
                y = write(g, twist(1), x, y, w, 0xFFB08A);
            }
            if (level >= 3) {
                y = write(g, Component.translatable(K + "sharp"), x, y, w, 0xFFB08A);
            }
            int step = level >= Lessons.SECOND ? 2 : level >= Lessons.FIRST ? 1 : 0;
            if (step > 0 && (level == Lessons.FIRST || level == Lessons.SECOND)) {
                write(g, Component.translatable(K + "keep", Component.translatable(K + "lesson." + id(boss) + "." + step)), x, y, w, best(boss) >= level ? 0x9FE0B0 : 0xD79CFF);
            }
        }
        super.render(g, mx, my, partial);
    }

    private static Component twist(int n) {
        return Component.translatable(K + "twist", Component.translatable(K + "twist." + id(boss) + "." + n));
    }

    private int write(GuiGraphics g, Component c, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(c, w)) {
            g.drawString(font, line, x, y, color);
            y += 9;
        }
        return y + 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private interface Face {
        void draw(GuiGraphics g, AbstractButton b, boolean on);
    }

    private static final class Row extends AbstractButton {
        private final BooleanSupplier can, chosen;
        private final Runnable then;
        private final Face face;

        Row(int x, int y, int w, int h, BooleanSupplier can, Runnable then, Face face, BooleanSupplier chosen) {
            super(x, y, w, h, Component.empty());
            this.can = can;
            this.then = then;
            this.face = face;
            this.chosen = chosen;
        }

        @Override
        public void onPress() {
            if (can.getAsBoolean()) {
                then.run();
            }
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = isHoveredOrFocused() && can.getAsBoolean();
            g.fill(getX(), getY(), getX() + width, getY() + height, chosen.getAsBoolean() ? 0x58BFD4FF : on ? 0x38FFFFFF : 0x18FFFFFF);
            if (chosen.getAsBoolean()) {
                g.fill(getX(), getY(), getX() + 2, getY() + height, 0xFFBFD4FF);
            }
            face.draw(g, this, on);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
