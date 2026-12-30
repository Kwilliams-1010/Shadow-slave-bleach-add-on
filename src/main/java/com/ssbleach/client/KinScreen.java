package com.ssbleach.client;

import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kin;
import com.ssbleach.net.Net;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Five pictures in a row. Pick one, read about it, and then make up your mind. Afterwards it shows what you are and your three deeds. */
public final class KinScreen extends Screen {
    private static final int CARD = 40, GAP = 10, WIDE = 328;
    private final int is, hint, way;
    private final boolean may, own;
    private final int[] deeds;
    private int at, left, top, wide, high;
    private boolean sure;

    KinScreen(int is, int hint, boolean may, int[] deeds, int way, boolean own) {
        super(Component.translatable(may ? "kin.ssbleach.title" : "kin.ssbleach.sheet"));
        this.is = is;
        this.hint = hint;
        this.may = may;
        this.deeds = deeds;
        this.way = way;
        this.own = own;
        at = is > 0 ? place(is) : hint > 0 ? hint : 1;
    }

    private Kin shown() {
        return kin(Math.max(1, Math.min(Kin.OPEN, at)));
    }

    /** A Maskbearer stands where the Reaper would. */
    private Kin kin(int place) {
        return place == Kin.REAPER.ordinal() && is == Kin.BEARER.ordinal() ? Kin.BEARER : Kin.values()[place];
    }

    private static int place(int kin) {
        return kin == Kin.BEARER.ordinal() ? Kin.REAPER.ordinal() : kin;
    }

    @Override
    protected void init() {
        wide = Math.min(width - 12, WIDE);
        high = Math.min(height - 8, 238);
        left = (width - wide) / 2;
        top = (height - high) / 2;
        int y = top + high - 25;
        if (may && at != place(is)) {
            addRenderableWidget(Button.builder(sure ? Component.translatable("kin.ssbleach.sure") : Component.translatable("kin.ssbleach.pick", Component.translatable(shown().key())), b -> {
                if (!sure) {
                    sure = true;
                    rebuildWidgets();
                    return;
                }
                Net.chooseKin(at);
                onClose();
            }).bounds(left + wide / 2 - 100, y, 200, 20).build());
        } else if (way > 0 && at == place(is)) { // the way on
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left + 12, y, 80, 20).build());
            Component on = Component.translatable(sure ? "kin.ssbleach.sure" : way == com.ssbleach.kin.Inside.LATER ? "within.ssbleach.button.later" : shown().key().replace("kin.", "within.") + ".button");
            Button b2 = Button.builder(on, b -> {
                if (!sure) {
                    sure = true;
                    rebuildWidgets();
                    return;
                }
                Net.goWithin();
                onClose();
            }).bounds(left + 98, y, wide - 110, 20).build();
            b2.active = way == com.ssbleach.kin.Inside.OPEN;
            addRenderableWidget(b2);
        } else {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left + wide / 2 - 60, y, 120, 20).build());
        }
    }

    private int cardX(int i) {
        return left + (wide - (5 * CARD + 4 * GAP)) / 2 + i * (CARD + GAP);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (int i = 0; i < 5; i++) {
            if (x >= cardX(i) && x < cardX(i) + CARD && y >= top + 20 && y < top + 20 + CARD) {
                at = i + 1;
                sure = false;
                rebuildWidgets();
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private int text(GuiGraphics g, Component c, int y, int color) {
        List<FormattedCharSequence> l = font.split(c, wide - 24);
        for (FormattedCharSequence s : l) {
            g.drawString(font, s, left + 12, y, color);
            y += 10;
        }
        return y;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        Kin k = shown();
        g.fill(left - 1, top - 1, left + wide + 1, top + high + 1, 0xFF000000 | k.color);
        g.fill(left, top, left + wide, top + high, 0xF40B0F18);
        g.drawCenteredString(font, title, width / 2, top + 7, 0xF2F2F2);
        for (int i = 0; i < 5; i++) {
            Kin c = kin(i + 1);
            int x = cardX(i), y = top + 20;
            boolean on = i + 1 == at, over = mx >= x && mx < x + CARD && my >= y && my < y + CARD;
            g.fill(x - 1, y - 1, x + CARD + 1, y + CARD + 1, on ? 0xFF000000 | c.color : over ? 0xFF8A94A6 : 0xFF2A3242);
            g.fill(x, y, x + CARD, y + CARD, on ? 0xFF1C2536 : 0xFF121824);
            g.blit(SsBleach.id("textures/gui/kin_" + c.id() + ".png"), x + 2, y + 2, CARD - 4, CARD - 4, 0, 0, 256, 256, 256, 256);
            if (i + 1 == place(is) || is == 0 && i + 1 == hint) { // what you are, or what the blade thinks you are
                g.fill(x, y + CARD - 10, x + CARD, y + CARD, 0xD0000000);
                g.drawCenteredString(font, Component.translatable(is > 0 ? "kin.ssbleach.you" : "kin.ssbleach.hint"), x + CARD / 2, y + CARD - 9, c.color);
            }
        }
        int y = top + 24 + CARD;
        g.drawString(font, k.title(), left + 12, y, 0xFFFFFF);
        y = text(g, Component.translatable(k.key() + (own && at == place(is) ? ".own" : ".desc")), y + 12, 0xD8DCE4) + 3;
        y = text(g, Component.translatable(k.key() + ".always"), y, 0x9FD8A8) + 2;
        y = text(g, Component.translatable(k.key() + ".power", ClientKin.KEY.getTranslatedKeyMessage()), y, 0xFFD890) + 3;
        y = text(g, Component.translatable("ace.ssbleach.sheet", ClientKin.ACE.getTranslatedKeyMessage(), Component.translatable("ace.ssbleach." + k.id())), y, 0xE0B8FF) + 3;
        int evolved = minecraft.player == null ? 0 : ClientKin.of(minecraft.player.getUUID())[1] / com.ssbleach.kin.Kindred.EVOLVED;
        if (at == place(is) && evolved > 0) {
            Component line = Component.translatable("evolve.ssbleach.sheet", com.ssbleach.kin.Evolution.name(evolved), evolved, com.ssbleach.kin.Evolution.LAST);
            g.drawString(font, line, left + wide - 12 - font.width(line), top + 24 + CARD, 0xB79CFF);
        }
        if (at == place(is)) {
            for (int n = 0; n < 3; n++) {
                boolean done = deeds[n] >= k.needs(n);
                y = text(g, Component.translatable("kin.ssbleach.progress", Component.translatable(k.key() + ".deed." + (n + 1)), deeds[n], k.needs(n)), y, done ? 0xFFD27A : 0x9AA4B4);
            }
            if (k == Kin.BEARER && deeds.length > 5) { // how used to it they are
                text(g, com.ssbleach.kin.Mastery.line(deeds[3], deeds[4], deeds[5]), y + 2, 0xFFBE5C);
            }
        }
        super.render(g, mx, my, partial);
    }

    @Override
    public void removed() {
        if (may && is == 0 && !sure && minecraft != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("kin.ssbleach.later"), false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
