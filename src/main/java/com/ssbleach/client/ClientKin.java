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
    /** Held: what it means is up to MoveHud. */
    static final KeyMapping ART = new KeyMapping("key.ssbleach.art", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.ssbleach");
    static final KeyMapping ACE = new KeyMapping("key.ssbleach.ace", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, "key.categories.ssbleach");
    /** What's past a Bankai. */
    static final KeyMapping FORM = new KeyMapping("key.ssbleach.form", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.ssbleach");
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
        e.register(FORM);
        MoveHud.keys(e);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent t) -> {
            Minecraft mc = Minecraft.getInstance();
            if (t.phase != TickEvent.Phase.END || mc.player == null) {
                if (mc.level == null) {
                    com.ssbleach.zanpakuto.Bond.forget();
                    SEEN.clear();
                    CHANGING.clear();
                }
                return;
            }
            if (!mc.isPaused()) {
                ash(mc);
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
            while (FORM.consumeClick()) {
                Net.press(com.ssbleach.zanpakuto.Forms.KEY);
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
            int[] is = {kin, look, p[0], p[1], p[2], p[3], p[4]}, was = SEEN.put(who, is);
            Minecraft mc = Minecraft.getInstance();
            if (was != null && mc.level != null && (masked(was) != masked(is) || masked(is) && (was[1] / com.ssbleach.kin.Kindred.PART & 7) != (look / com.ssbleach.kin.Kindred.PART & 7))) {
                CHANGING.put(who, new Change(was, mc.level.getGameTime(), masked(is) ? FORMS : ROTS));
            }
            if (was != null && mc.level != null && look / com.ssbleach.kin.Kindred.EVOLVED > was[1] / com.ssbleach.kin.Kindred.EVOLVED) {
                CHANGING.put(who, new Change(was, mc.level.getGameTime() + 20, FORMS)); // once the light has gone in
            }
            String form = Shed.form(is);
            if (was != null && mc.level != null && !java.util.Objects.equals(Shed.form(was), form)) { // over them, or off them again
                CHANGING.put(who, new Change(was, mc.level.getGameTime(), form != null ? java.util.Objects.requireNonNull(com.ssbleach.zanpakuto.Forms.named(form)).gathers() : ROTS));
            }
        }
    }

    /** How many ticks a mask takes to come, and to go. */
    static final int FORMS = 24, ROTS = 32;
    private static final Map<UUID, Change> CHANGING = new HashMap<>();

    /** A mask on its way on or off. @param was how they looked before */
    record Change(int[] was, long since, int takes) {
        float far(float partial) {
            Minecraft mc = Minecraft.getInstance();
            return mc.level == null ? 1 : Math.max(0, Math.min(1, (mc.level.getGameTime() - since + partial) / takes));
        }
    }

    private static boolean masked(int[] k) {
        return k[0] == com.ssbleach.kin.Kin.BEARER.ordinal() && (k[1] & 15) == 1 || (k[1] & com.ssbleach.kin.Kindred.FACE) != 0;
    }

    static Change changing(UUID who) {
        return CHANGING.get(who);
    }

    /** Ash off everybody whose mask is changing. */
    private static void ash(Minecraft mc) {
        CHANGING.entrySet().removeIf(e -> e.getValue().far(0) >= 1);
        CHANGING.forEach((id, c) -> {
            if (!masked(of(id)) && !masked(c.was())) {
                return;
            }
            var who = mc.level.getPlayerByUUID(id);
            if (who == null || who == mc.player && mc.options.getCameraType().isFirstPerson()) {
                return;
            }
            var look = net.minecraft.world.phys.Vec3.directionFromRotation(who.getXRot(), who.yHeadRot);
            var r = who.getRandom();
            for (int i = 0; i < 3; i++) {
                var at = who.getEyePosition().add(look.scale(0.32)).add((r.nextDouble() - 0.5) * 0.45, (r.nextDouble() - 0.55) * 0.5, (r.nextDouble() - 0.5) * 0.45);
                float d = r.nextInt(3) == 0 ? 0.75f : 0.10f;
                mc.level.addParticle(i == 0 ? net.minecraft.core.particles.ParticleTypes.ASH : new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(d, d * 0.93f, d * 0.8f), 0.35f), at.x, at.y, at.z, 0, -0.02, 0);
            }
        });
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
