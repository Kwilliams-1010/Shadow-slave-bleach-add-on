package com.ssbleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Lets a test press the keys. Left out of the finished jar. */
public final class MoveHudProbe {
    private MoveHudProbe() {
    }

    public static void hold(boolean down) {
        ClientKin.ART.setDown(down);
    }

    /** As the keyboard would: whatever listens to that key hears it. */
    public static void tap(int glfw) {
        KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(glfw));
    }

    /** As it was for somebody who has played since the beginning. @return whether it was put right, and the key works */
    public static boolean old() {
        Minecraft mc = Minecraft.getInstance();
        ClientKin.ART.setKey(MoveHud.SHIKAI.getKey());
        KeyMapping.resetMapping();
        KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT), true);
        boolean dead = !ClientKin.ART.isDown(), did = MoveHud.mend(mc);
        KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_ALT), true);
        boolean works = ClientKin.ART.isDown();
        KeyMapping.releaseAll();
        return dead && did && works && ClientKin.ART.isDefault() && !MoveHud.mend(mc);
    }

    public static boolean spells() {
        return MoveHud.spells;
    }

    public static void mode(boolean spells) {
        if (MoveHud.spells != spells) {
            MoveHud.turn(Minecraft.getInstance());
        }
    }
}
