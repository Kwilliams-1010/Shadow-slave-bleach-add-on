package com.ssbleach.client;

import net.minecraft.client.Minecraft;

/** The screens the server or an item can open. */
public final class ClientQuiz {
    private ClientQuiz() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new QuizScreen());
    }

    public static void talk(int who, com.ssbleach.seireitei.Talk.Page page) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TalkScreen t && t.with(who)) {
            t.turn(page);
        } else {
            mc.setScreen(new TalkScreen(who, page));
        }
    }

    public static void openAsauchi() {
        Minecraft.getInstance().setScreen(new AsauchiScreen());
    }
}
