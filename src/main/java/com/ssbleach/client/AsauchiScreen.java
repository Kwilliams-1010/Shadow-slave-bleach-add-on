package com.ssbleach.client;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.item.Asauchi;
import com.ssbleach.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Choosing who the nameless blade makes you. Nothing happens until you've picked one and said yes. */
final class AsauchiScreen extends Screen {
    private static final int GAP = 4, TOP = 32, TEXT = 104;
    private int picked = -1;

    AsauchiScreen() {
        super(Component.translatable("item.ssbleach.asauchi.choose"));
    }

    private boolean already() {
        return minecraft.player != null && Asauchi.PATHS.get(picked).aspect().equals(ShadowSlaveApi.aspect(minecraft.player));
    }

    private String own() {
        return Asauchi.PATHS.get(picked).blade() == null ? ".own" : "";
    }

    private static Component name(ResourceLocation aspect) {
        return Component.translatable("aspect." + aspect.getNamespace() + "." + aspect.getPath());
    }

    private static int rows() {
        int most = 1;
        for (int c = 0; c < 7; c++) {
            most = Math.max(most, column(c).size());
        }
        return most;
    }

    /** As tall as they can be with everything still on the screen. */
    private int high() {
        return Math.max(20, Math.min(46, (height - TOP - TEXT) / rows() - GAP));
    }

    private int below() {
        return TOP + rows() * (high() + GAP) + 4;
    }

    /** One column to a rank, lowest on the left. */
    private static List<Integer> column(int c) {
        List<Integer> in = new ArrayList<>();
        for (int i = 0; i < Asauchi.PATHS.size(); i++) {
            if (Asauchi.PATHS.get(i).rank().ordinal() - Rank.SLEEPER.ordinal() == c) {
                in.add(i);
            }
        }
        return in;
    }

    private boolean tooWeak(int path) {
        return minecraft.player == null || !ShadowSlaveApi.rank(minecraft.player).atLeast(Asauchi.PATHS.get(path).needs());
    }

    private int wide() {
        return Math.min(88, (width - 12 - GAP * 6) / 7);
    }

    private int left(int c) {
        return (width - 7 * wide() - 6 * GAP) / 2 + c * (wide() + GAP);
    }

    @Override
    protected void init() {
        for (int c = 0; c < 7; c++) {
            List<Integer> in = column(c);
            for (int i = 0; i < in.size(); i++) {
                addRenderableWidget(new Card(left(c), TOP + i * (high() + GAP), wide(), high(), in.get(i)));
            }
        }
        int y = Math.min(height - 22, below() + 78);
        Button yes = addRenderableWidget(Button.builder(Component.translatable("item.ssbleach.asauchi.take"), b -> {
            onClose();
            Net.chooseAsauchi(picked);
        }).bounds(width / 2 - 124, y, 120, 20).build());
        yes.active = picked >= 0 && !already() && !tooWeak(picked);
        addRenderableWidget(Button.builder(Component.translatable("item.ssbleach.asauchi.leave"), b -> onClose()).bounds(width / 2 + 4, y, 120, 20).build());
    }

    /** Written as large as the space allows, and no larger than usual. */
    private void fit(GuiGraphics g, Component text, int x, int y, int room, int color) {
        float k = Math.min(1, room / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - k), 0);
        g.pose().scale(k, k, 1);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 7, 0xF2D68A);
        for (int c = 0; c < 7; c++) {
            fit(g, Component.translatable("aspect_rank.shadowslave." + Rank.values()[Rank.SLEEPER.ordinal() + c].id()), left(c) + wide() / 2, TOP - 12, wide(), 0xB9A56C);
        }
        super.render(g, mx, my, partial);
        ResourceLocation now = minecraft.player == null ? null : ShadowSlaveApi.aspect(minecraft.player);
        int shown = picked;
        for (int i = 0; i < children().size(); i++) {
            if (children().get(i) instanceof Card c && c.isHoveredOrFocused() && (c.isHovered() || picked < 0)) {
                shown = c.path;
            }
        }
        if (shown >= 0) {
            g.drawCenteredString(font, name(Asauchi.PATHS.get(shown).aspect()), width / 2, below(), 0xFF000000 | Asauchi.PATHS.get(shown).color());
            int ty = below() + 12;
            for (FormattedCharSequence line : font.split(Component.translatable("item.ssbleach.asauchi.path." + Asauchi.PATHS.get(shown).aspect().getPath()), Math.min(width - 40, 330))) {
                g.drawCenteredString(font, line, width / 2, ty, 0xE2E4EE);
                ty += 11;
            }
        }
        Component warning = picked < 0 ? Component.translatable("item.ssbleach.asauchi.pick") : already() ? Component.translatable("item.ssbleach.asauchi.same") : tooWeak(picked) ? Component.translatable("item.ssbleach.asauchi.weak", Component.translatable("aspect_rank.shadowslave." + Asauchi.PATHS.get(picked).rank().id()), Component.translatable(Asauchi.PATHS.get(picked).needs().translationKey()))
                : now == null ? Component.translatable("item.ssbleach.asauchi.ask.none" + own()) : Component.translatable("item.ssbleach.asauchi.ask.lose" + own(), name(now));
        int y = below() + 46;
        for (FormattedCharSequence line : font.split(warning, Math.min(width - 20, 400))) {
            g.drawCenteredString(font, line, width / 2, y, picked < 0 ? 0xA0A6B8 : 0xFFB070);
            y += 10;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class Card extends AbstractButton {
        private final int path;
        private final ItemStack blade;
        private final int color;

        Card(int x, int y, int w, int h, int path) {
            super(x, y, w, h, name(Asauchi.PATHS.get(path).aspect()));
            this.path = path;
            blade = Asauchi.PATHS.get(path).blade() == null ? null : new ItemStack(ForgeRegistries.ITEMS.getValue(Asauchi.PATHS.get(path).blade()));
            color = Asauchi.PATHS.get(path).color();
        }

        @Override
        public void onPress() {
            picked = path;
            rebuildWidgets();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = picked == path, near = isHoveredOrFocused();
            int edge = on ? 0xFF000000 | color : near ? 0xFFB9A56C : 0xFF4A4F60, x = getX(), y = getY();
            g.fill(x - 1, y - 1, x + width + 1, y + height + 1, edge);
            g.fillGradient(x, y, x + width, y + height, on ? 0xFF000000 | mix(color, 0.30f) : 0xFF1C1F2A, 0xFF0D0E15);
            float dim = tooWeak(path) ? 0.35f : 1;
            g.setColor(dim, dim, dim, 1);
            int side = Math.min(28, height - 13); // the picture gets what the name leaves
            if (blade != null) {
                g.pose().pushPose();
                g.pose().translate(x + (width - side) / 2f, y + Math.max(1, (height - 14 - side) / 2f), 0);
                g.pose().scale(side / 16f, side / 16f, 1);
                g.renderItem(blade, 0, 0);
                g.pose().popPose();
            } else {
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(com.ssbleach.SsBleach.id("textures/gui/office_" + Asauchi.PATHS.get(path).aspect().getPath() + ".png"), x + (width - side) / 2, y + Math.max(1, (height - 14 - side) / 2), side, side, 0, 0, 128, 128, 128, 128);
            }
            g.setColor(1, 1, 1, 1);
            fit(g, getMessage(), x + width / 2, y + height - 10, width - 4, dim < 1 ? 0xFF6A7080 : 0xFF000000 | color);
        }

        private static int mix(int rgb, float k) {
            return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
