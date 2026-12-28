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

    public static boolean spells() {
        return MoveHud.spells;
    }

    public static void mode(boolean spells) {
        if (MoveHud.spells != spells) {
            MoveHud.turn(Minecraft.getInstance());
        }
    }
}
