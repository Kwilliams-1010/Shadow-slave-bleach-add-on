package com.ssbleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ssbleach.net.Net;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

/** What this player's game knows about everybody's kin, and the key for the power. */
public final class ClientKin {
    static final KeyMapping KEY = new KeyMapping("key.ssbleach.kin_power", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.ssbleach");
    static final KeyMapping ART = new KeyMapping("key.ssbleach.art", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.ssbleach");
    static final KeyMapping ACE = new KeyMapping("key.ssbleach.ace", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, "key.categories.ssbleach");
    static final KeyMapping SHEET = new KeyMapping("key.ssbleach.kin_sheet", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.ssbleach");
    /** Kin, how they look now, and what their blade makes of them: element, style and three colours. */
    private static final Map<UUID, int[]> SEEN = new HashMap<>();
    private static final int[] NOBODY = {0, 0, 0, 0, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF};

    private ClientKin() {
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
        e.register(SHEET);
        e.register(ART);
        e.register(ACE);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent t) -> {
            Minecraft mc = Minecraft.getInstance();
            if (t.phase != TickEvent.Phase.END || mc.player == null) {
                if (mc.level == null) {
                    com.ssbleach.zanpakuto.Bond.forget();
                    SEEN.clear();
                }
                return;
            }
            if (mc.player.tickCount % 10 == 0) {
                for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                    if (com.ssbleach.zanpakuto.ZanpakutoItem.ownedBy(mc.player.getInventory().getItem(i), mc.player)) {
                        com.ssbleach.zanpakuto.Bond.seen(mc.player.getInventory().getItem(i));
                    }
                }
            }
            while (KEY.consumeClick()) {
                Net.usePower();
            }
            while (ART.consumeClick()) {
                Net.useArt(mc.player.isShiftKeyDown());
            }
            while (ACE.consumeClick()) {
                Net.useAce();
            }
            while (SHEET.consumeClick()) {
                mc.player.connection.sendCommand("ssbleach race");
            }
        });
    }

    public static void show(UUID who, int kin, int look, int[] p) {
        if (p.length == 5) {
            SEEN.put(who, new int[] {kin, look, p[0], p[1], p[2], p[3], p[4]});
        }
    }

    public static int[] of(UUID who) {
        return SEEN.getOrDefault(who, NOBODY);
    }

    public static void open(int is, int hint, boolean may, int[] deeds, int way, boolean own) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new KinScreen(is, hint, may, deeds, way, own));
        }
    }
}
