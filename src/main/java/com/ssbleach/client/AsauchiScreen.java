package com.ssbleach.client;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.ssbleach.item.Asauchi;
import com.ssbleach.net.Net;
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
    private static final int GAP = 8;
    private int picked = -1;

    AsauchiScreen() {
        super(Component.translatable("item.ssbleach.asauchi.choose"));
    }

    private boolean already() {
        return minecraft.player != null && Asauchi.PATHS.get(picked).aspect().equals(ShadowSlaveApi.aspect(minecraft.player));
    }

    private static Component name(ResourceLocation aspect) {
        return Component.translatable("aspect." + aspect.getNamespace() + "." + aspect.getPath());
    }

    @Override
    protected void init() {
        int n = Asauchi.PATHS.size(), wide = Math.min(128, (width - 24 - GAP * (n - 1)) / n), high = 76, left = (width - n * wide - (n - 1) * GAP) / 2;
        for (int i = 0; i < n; i++) {
            addRenderableWidget(new Card(left + i * (wide + GAP), 26, wide, high, i));
        }
        int y = 26 + 76 + 74;
        Button yes = addRenderableWidget(Button.builder(Component.translatable("item.ssbleach.asauchi.take"), b -> {
            onClose();
            Net.chooseAsauchi(picked);
        }).bounds(width / 2 - 124, y, 120, 20).build());
        yes.active = picked >= 0 && !already();
        addRenderableWidget(Button.builder(Component.translatable("item.ssbleach.asauchi.leave"), b -> onClose()).bounds(width / 2 + 4, y, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 10, 0xF2D68A);
        super.render(g, mx, my, partial);
        ResourceLocation now = minecraft.player == null ? null : ShadowSlaveApi.aspect(minecraft.player);
        int shown = picked;
        for (int i = 0; i < children().size(); i++) {
            if (children().get(i) instanceof Card c && c.isHoveredOrFocused() && (c.isHovered() || picked < 0)) {
                shown = c.path;
            }
        }
        if (shown >= 0) {
            int ty = 26 + 76 + 9;
            for (FormattedCharSequence line : font.split(Component.translatable("item.ssbleach.asauchi.path." + Asauchi.PATHS.get(shown).aspect().getPath()), Math.min(width - 40, 330))) {
                g.drawCenteredString(font, line, width / 2, ty, 0xE2E4EE);
                ty += 11;
            }
        }
        Component warning = picked < 0 ? Component.translatable("item.ssbleach.asauchi.pick") : already() ? Component.translatable("item.ssbleach.asauchi.same") : now == null ? Component.translatable("item.ssbleach.asauchi.ask.none") : Component.translatable("item.ssbleach.asauchi.ask.lose", name(now));
        int y = 26 + 76 + 48;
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
            blade = new ItemStack(ForgeRegistries.ITEMS.getValue(Asauchi.PATHS.get(path).blade()));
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
            g.pose().pushPose();
            g.pose().translate(x + width / 2f - 24, y + 6, 0);
            g.pose().scale(3, 3, 1);
            g.renderItem(blade, 0, 0);
            g.pose().popPose();
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 60, 0xFF000000 | color);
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
