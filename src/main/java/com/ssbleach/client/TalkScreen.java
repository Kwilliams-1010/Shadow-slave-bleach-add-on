package com.ssbleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.ssbleach.net.Net;
import com.ssbleach.seireitei.Talk;
import java.util.List;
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

/** A conversation: who you're talking to on the left, what they say, and what you can answer. */
public final class TalkScreen extends Screen {
    private static final int WIDE = 330, FACE = 78, PAD = 10, ROW = 15, SHOWN = 7;
    private final int who;
    private Talk.Page page;
    private List<FormattedCharSequence> lines = List.of();
    private int left, top, high, scroll, age;

    TalkScreen(int who, Talk.Page page) {
        super(name(who));
        this.who = who;
        this.page = page;
    }

    private static LivingEntity speaker(int id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(id) instanceof LivingEntity e ? e : null;
    }

    private static Component name(int id) {
        LivingEntity e = speaker(id);
        return e == null ? Component.empty() : e.getName();
    }

    boolean with(int id) {
        return who == id;
    }

    void turn(Talk.Page next) {
        page = next;
        scroll = 0;
        age = 0;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int wide = Math.min(WIDE, width - 16);
        lines = font.split(page.text(), wide - FACE - PAD * 2);
        int rows = Math.min(SHOWN, page.options().size() + 1);
        int text = Math.max(FACE - 8, 18 + lines.size() * 10);
        high = Math.min(height - 12, PAD + text + 6 + rows * ROW + PAD);
        left = (width - wide) / 2;
        top = Math.max(6, height - high - 34);
        int y = top + high - PAD - rows * ROW, n = page.options().size() + 1;
        scroll = Mth.clamp(scroll, 0, Math.max(0, n - SHOWN));
        for (int i = scroll; i < Math.min(n, scroll + SHOWN); i++) {
            boolean bye = i == n - 1;
            Component label = bye ? Component.translatable("talk.ssbleach.bye") : page.options().get(i).label();
            String id = bye ? null : page.options().get(i).id();
            addRenderableWidget(new Row(left + PAD, y, wide - PAD * 2, label, id));
            y += ROW;
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double by) {
        if (page.options().size() + 1 > SHOWN) {
            scroll -= (int) Math.signum(by);
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void tick() {
        age++;
        LivingEntity e = speaker(who);
        if (e == null || minecraft.player == null || e.distanceToSqr(minecraft.player) > 80) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int wide = Math.min(WIDE, width - 16), right = left + wide, bottom = top + high;
        RenderSystem.enableBlend();
        g.fillGradient(left - 1, top - 1, right + 1, bottom + 1, 0xFFB9A56C, 0xFF7C6A3C);
        g.fillGradient(left, top, right, bottom, 0xF51A1C26, 0xF50D0E15);
        g.fillGradient(left + 6, top + 6, left + FACE - 2, top + FACE - 2, 0xFF3A4254, 0xFF1C202C);
        LivingEntity e = speaker(who);
        if (e != null) {
            g.enableScissor(left + 6, top + 6, left + FACE - 2, top + FACE - 2);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + FACE / 2 + 2, top + 128, 62, left + FACE / 2f - mx * 0.5f - (left + FACE / 2f) * 0.5f, top + 30 - my * 0.5f - (top + 30) * 0.5f, e);
            g.disableScissor();
        }
        int x = left + FACE + PAD - 2, y = top + PAD;
        g.drawString(font, title, x, y, 0xF2D68A);
        y += 15;
        int seen = age * 3 + (int) (partial * 3); // the words arrive as if spoken
        for (FormattedCharSequence line : lines) {
            if (seen <= 0) {
                break;
            }
            int most = seen;
            FormattedCharSequence shown = sink -> { // drawn twice, once for the shadow, so it counts afresh each time
                int[] n = {0};
                return line.accept((i, style, c) -> n[0]++ >= most || sink.accept(i, style, c));
            };
            g.drawString(font, shown, x, y, 0xE6E6EC);
            seen -= Math.max(1, font.width(line) / 5);
            y += 10;
        }
        super.render(g, mx, my, partial);
        int n = page.options().size() + 1;
        if (n > SHOWN) {
            int track = SHOWN * ROW - 4, bar = track * SHOWN / n, at = top + high - PAD - SHOWN * ROW + (track - bar) * scroll / (n - SHOWN);
            g.fill(right - 6, at, right - 4, at + bar, 0x90F2D68A);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class Row extends AbstractButton {
        private final String id;

        Row(int x, int y, int w, Component label, String id) {
            super(x, y, w, ROW - 1, label);
            this.id = id;
        }

        @Override
        public void onPress() {
            if (id == null) {
                onClose();
            } else {
                Net.answer(who, id);
            }
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = isHoveredOrFocused();
            g.fill(getX(), getY(), getX() + width, getY() + height, on ? 0x50F2D68A : 0x28FFFFFF);
            String text = font.plainSubstrByWidth(getMessage().getString(), width - 16);
            g.drawString(font, "›", getX() + 5, getY() + 3, on ? 0xF2D68A : 0x8A8FA0);
            g.drawString(font, text, getX() + 13, getY() + 3, on ? 0xFFFFFF : 0xC9CCD8);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
