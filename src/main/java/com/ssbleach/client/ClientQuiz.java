package com.ssbleach.client;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.ssbleach.item.Asauchi;
import com.ssbleach.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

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

    private static Component name(ResourceLocation aspect) {
        return Component.translatable("aspect." + aspect.getNamespace() + "." + aspect.getPath());
    }

    /** One path so far, so one question. With more of them this becomes a list. */
    public static void openAsauchi() {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation now = mc.player == null ? null : ShadowSlaveApi.aspect(mc.player);
        Component warning = now == null ? Component.translatable("item.ssbleach.asauchi.ask.none") : Component.translatable("item.ssbleach.asauchi.ask.lose", name(now));
        mc.setScreen(new ConfirmScreen(yes -> {
            mc.setScreen(null);
            if (yes) {
                Net.chooseAsauchi(0);
            }
        }, Component.translatable("item.ssbleach.asauchi.ask", name(Asauchi.PATHS.get(0).aspect())), warning));
    }
}
