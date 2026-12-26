package com.ssbleach.client;

import net.minecraft.client.Minecraft;

public final class ClientQuiz {
    private ClientQuiz() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new QuizScreen());
    }
}
