package com.ssbleach.client;

import com.ssbleach.item.ModItems;
import com.ssbleach.net.Net;
import com.ssbleach.zanpakuto.Quiz;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The blade asks, one question at a time. The answers only leave this screen once all six are in. */
public final class QuizScreen extends Screen {
    /** Room for the picture of the blank sword. */
    private static final int SWORD = 38;
    private final byte[] answers = new byte[Quiz.QUESTIONS];
    private final ItemStack blank = new ItemStack(ModItems.ZANPAKUTO.get());
    private int question;
    private int left, top, panelWidth, panelHeight;
    private List<FormattedCharSequence> lines = List.of();
    private boolean finished;

    public QuizScreen() {
        super(Component.translatable("quiz.ssbleach.title"));
    }

    @Override
    protected void init() {
        String key = "quiz.ssbleach.q" + (question + 1);
        panelWidth = Math.min(320, width - 24);
        lines = font.split(Component.translatable(key), panelWidth - 24);
        int textHeight = SWORD + 34 + lines.size() * 11;
        panelHeight = textHeight + Quiz.ANSWERS * 24 + 34;
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - panelHeight) / 2);
        for (int i = 0; i < Quiz.ANSWERS; i++) {
            byte answer = (byte) i;
            addRenderableWidget(Button.builder(Component.translatable(key + ".a" + (i + 1)), b -> choose(answer))
                    .bounds(left + 12, top + textHeight + i * 24, panelWidth - 24, 20).build());
        }
        if (question > 0) {
            addRenderableWidget(Button.builder(Component.translatable("quiz.ssbleach.back"), b -> {
                question--;
                rebuildWidgets();
            }).bounds(left + 12, top + panelHeight - 26, 60, 18).build());
        }
    }

    private void choose(byte answer) {
        answers[question] = answer;
        if (++question < Quiz.QUESTIONS) {
            rebuildWidgets();
            return;
        }
        finished = true;
        Net.sendAnswers(answers);
        onClose();
    }

    @Override
    public void removed() {
        if (!finished && minecraft != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("quiz.ssbleach.later"), false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF8FB8D8);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xF00B0F18);
        g.pose().pushPose();
        g.pose().translate(width / 2f - 16, top + 6, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(blank, 0, 0);
        g.pose().popPose();
        g.drawCenteredString(font, title, width / 2, top + SWORD + 10, 0x9BD3FF);
        int y = top + SWORD + 27;
        for (FormattedCharSequence line : lines) {
            g.drawCenteredString(font, line, width / 2, y, 0xF2F2F2);
            y += 11;
        }
        String at = (question + 1) + " / " + Quiz.QUESTIONS;
        g.drawString(font, at, left + panelWidth - 12 - font.width(at), top + panelHeight - 20, 0x8A94A6);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
