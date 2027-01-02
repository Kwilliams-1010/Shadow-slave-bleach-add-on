package com.ssbleach.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ssbleach.SsBleach;
import com.ssbleach.net.Net;
import com.ssbleach.zanpakuto.Moves;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * The keys a zanpakutō listens to, and the list of what they do. One key is held for both swords and spells, and another says which of the two it means.
 * With a sword, the numbers pick a move while it's held.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT)
public final class MoveHud {
    static final KeyMapping SHIKAI = key("shikai", GLFW.GLFW_KEY_GRAVE_ACCENT), BANKAI = key("bankai", GLFW.GLFW_KEY_Y), SWITCH = key("switch", GLFW.GLFW_KEY_J), AWAY = key("away", GLFW.GLFW_KEY_APOSTROPHE);
    /** For anybody who'd rather have a key for each. Nothing until they choose. */
    static final KeyMapping[] OWN = {key("move_1", GLFW.GLFW_KEY_UNKNOWN), key("move_2", GLFW.GLFW_KEY_UNKNOWN), key("move_3", GLFW.GLFW_KEY_UNKNOWN), key("move_4", GLFW.GLFW_KEY_UNKNOWN), key("move_5", GLFW.GLFW_KEY_UNKNOWN)};
    private static final int WIDE = 136, ROW = 13;
    /** Spells, and not the sword. */
    static boolean spells;
    private static long[] v = new long[0];
    private static boolean held;
    private static int switched = -1000;

    private MoveHud() {
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.ssbleach." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.ssbleach");
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(SHIKAI);
        e.register(BANKAI);
        e.register(SWITCH);
        e.register(AWAY);
        for (KeyMapping k : OWN) {
            e.register(k);
        }
    }

    public static void look(long[] now) {
        v = now;
    }

    private static boolean ready(Minecraft mc) {
        return mc.player != null && mc.screen == null && mc.player.isAlive() && !SceneView.running();
    }

    private static boolean sword(Minecraft mc) {
        return ZanpakutoItem.ownedBy(mc.player.getMainHandItem(), mc.player);
    }

    /** Before the game looks at its own keys, or the numbers would change what's in their hand. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            v = new long[0];
            return;
        }
        if (e.phase != TickEvent.Phase.START || !ready(mc)) {
            return;
        }
        if (!mended) {
            mended = true;
            if (mend(mc)) {
                mc.player.displayClientMessage(Component.translatable("move.ssbleach.mended", ClientKin.ART.getTranslatedKeyMessage(), SWITCH.getTranslatedKeyMessage()), false);
            }
        }
        while (SWITCH.consumeClick()) {
            turn(mc);
        }
        boolean down = ClientKin.ART.isDown();
        if (!spells && down) {
            if (!held && !sword(mc)) {
                mc.player.displayClientMessage(Component.translatable("move.ssbleach.no_sword", SWITCH.getTranslatedKeyMessage()), true);
            }
            if (sword(mc)) {
                for (int i = 0; i < OWN.length; i++) {
                    while (mc.options.keyHotbarSlots[i].consumeClick()) {
                        Net.press(i);
                    }
                }
            }
        }
        held = down;
        for (int i = 0; i < OWN.length; i++) {
            while (OWN[i].consumeClick()) {
                Net.press(i);
            }
        }
        while (SHIKAI.consumeClick()) {
            Net.press(Moves.KEY_SHIKAI);
        }
        while (AWAY.consumeClick()) {
            Net.press(Moves.KEY_AWAY);
        }
        while (BANKAI.consumeClick()) {
            Net.press(Moves.KEY_BANKAI);
        }
    }

    private static boolean mended;

    /**
     * The key that's held used to be the one that's Shikai's now, and the game keeps what it once wrote down. For anybody who played back then, the new key
     * did nothing and the old one did two things at once. If both are still on one key, this one goes to where it belongs.
     */
    static boolean mend(Minecraft mc) {
        if (ClientKin.ART.isUnbound() || !ClientKin.ART.getKey().equals(SHIKAI.getKey()) || ClientKin.ART.getKeyModifier() != SHIKAI.getKeyModifier()) {
            return false;
        }
        (ClientKin.ART.isDefault() ? SHIKAI : ClientKin.ART).setToDefault();
        KeyMapping.resetMapping();
        mc.options.save();
        return true;
    }

    static void turn(Minecraft mc) {
        spells = !spells;
        switched = mc.player.tickCount;
        mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.3f, spells ? 1.5f : 1.1f);
        mc.player.displayClientMessage(Component.translatable(spells ? "move.ssbleach.mode.spells" : "move.ssbleach.mode.sword", ClientKin.ART.getTranslatedKeyMessage()), true);
    }

    // ---- what's seen

    @Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class MoveSetup { // Forge names its handlers by the last part alone, and SpellHud has a Setup
        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent e) {
            e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "moves", (gui, g, partial, w, h) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && !mc.options.hideGui && !mc.player.isSpectator() && !SceneView.running() && !mc.options.renderDebug && !(spells && SpellHud.speaking()) && (sword(mc) || spells && SpellHud.any() || mc.player.tickCount - switched < 50 && mc.player.tickCount >= switched)) {
                    draw(mc, g, partial, w, h);
                }
            });
        }
    }

    private static Component name(KeyMapping k) {
        return k.isUnbound() ? Component.literal("-") : k.getTranslatedKeyMessage();
    }

    /** Cut to fit, with dots if anything had to go. */
    static String fit(Font f, String s, int wide) {
        return f.width(s) <= wide ? s : f.plainSubstrByWidth(s, wide - f.width("..")) + "..";
    }

    private static java.lang.reflect.Method bottom;
    private static boolean looked;

    /** How far down Shadow Slave's own list goes. It's further with an Aspect. */
    private static int bottom() {
        try {
            if (!looked) {
                looked = true;
                bottom = Class.forName("com.shadowslavemod.client.SoulHudOverlay").getMethod("bottom");
            }
            return bottom == null ? 0 : (int) bottom.invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            bottom = null;
            return 0;
        }
    }

    /** And how far across it goes: an ability's name can be long, and so can a key's. */
    private static int side(Font f, Minecraft mc) {
        int far = 0;
        try {
            var mine = com.shadowslavemod.api.soul.PlayerSoulApi.aspect(mc.player);
            for (int i = 0; mine != null && i < 5; i++) {
                String k = com.shadowslavemod.aspect.Aspects.abilityKey(mine, i);
                if (k != null) {
                    Component c = Component.literal("[").append(com.shadowslavemod.client.KeyBindings.forSlot(i).getTranslatedKeyMessage()).append("] ").append(Component.translatable(k));
                    far = Math.max(far, 12 + f.width(c) + f.width(Component.translatable("hud.shadowslave.ability.ready")));
                }
            }
        } catch (LinkageError e) {
            return 0;
        }
        return far;
    }

    private static void draw(Minecraft mc, GuiGraphics g, float partial, int w, int h) {
        Font f = mc.font;
        ItemStack s = mc.player.getMainHandItem();
        Zanpakuto z = sword(mc) ? ZanpakutoItem.of(s) : null;
        int x = 4, wide = WIDE;
        boolean list = !spells && z != null && v.length > 7;
        int state = list ? (int) Mth.clamp(v[0], 0, 2) : 0;
        List<Moves.Move> set = Moves.set(state);
        int rows = list ? Math.min(set.size(), v.length - 7) : 0, said = spells ? SpellHud.rows() + 1 : 0;
        int y = Math.max(59, bottom() + 7), tall = 11 + (rows + said + (list ? 1 : 0)) * ROW; // under what Shadow Slave says about the core and the Aspect, and clear of its quests on the right
        if (y > 59 && y + tall > (w / 2 < 232 ? h - 94 : h - 4)) { // no room under it in a small window: beside it, then
            x = Math.max(142, side(f, mc) + 6);
            y = 59;
            wide = Math.max(100, Math.min(WIDE, w - 158 - x)); // as far as its quests, on the right
        }
        float now = mc.level.getGameTime() + partial;
        int color = z == null ? 0x9FC4FF : FastColor.ARGB32.lerp(0.5f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF;
        float strong = held && !spells ? 1 : 0.72f;
        g.fillGradient(x, y - 3, x + wide, y + 10, (int) (0x90 * strong) << 24 | 0x060810, (int) (0x90 * strong) << 24 | 0x060810);
        // which of the three it's in, and how long that lasts
        Component title = Component.translatable(!list ? spells ? "move.ssbleach.spells" : "move.ssbleach.sword" : v[1] == 1 ? "move.ssbleach.state.3" : "move.ssbleach.state." + state);
        g.drawString(f, title, x + 4, y, 0xFF000000 | color);
        String side = list && v[5] > now ? (int) ((v[5] - now + 19) / 20) + "s" : "[" + name(SWITCH).getString() + "] " + Component.translatable(spells ? "move.ssbleach.sword" : "move.ssbleach.spells").getString();
        side = fit(f, side, wide - 12 - f.width(title));
        g.drawString(f, side, x + wide - 4 - f.width(side), y, 0xFFA8B2C4);
        if (spells) {
            SpellHud.list(g, f, x, y + 11, wide, ROW, strong);
        }
        for (int i = 0; i < rows; i++) {
            int top = y + 11 + i * ROW;
            boolean open = (v[2] >> i & 1) == 1;
            float left = Math.max(0, v[7 + i] - now);
            boolean can = open && left <= 0;
            g.fill(x, top, x + wide, top + ROW - 1, (int) (0x78 * strong) << 24 | 0x060810);
            if (left > 0 && open) { // it fills up again
                float full = Math.max(left, Moves.rest(set.get(i), v[1] == 1));
                g.fill(x, top, x + Math.round(wide * (1 - left / full)), top + ROW - 1, 0x50000000 | color);
            } else if (can) {
                g.fill(x, top, x + 2, top + ROW - 1, 0xFF000000 | color);
            }
            String num = OWN[i].isUnbound() ? String.valueOf(i + 1) : name(OWN[i]).getString();
            g.drawString(f, num, x + 6, top + 2, can ? held ? 0xFFFFFFFF : 0xFF000000 | color : 0xFF6A7280);
            String end = !open ? "" : left > 0 ? left > 200 ? (int) (left / 20) + "" : String.format(java.util.Locale.ROOT, "%.1f", left / 20) : "";
            int room = wide - 14 - f.width(num) - (end.isEmpty() ? 0 : f.width(end) + 6);
            String what = open ? Component.translatable(Moves.key(s, z, state, i, v[1] == 1)).getString() : Component.translatable("move.ssbleach.locked").getString();
            g.drawString(f, fit(f, what, room), x + 10 + f.width(num), top + 2, can ? 0xFFF4F0E4 : 0xFF7C8492);
            if (!end.isEmpty()) {
                g.drawString(f, end, x + wide - 4 - f.width(end), top + 2, 0xFFC8D0E0);
            }
        }
        if (list) { // and how to get to the others
            int top = y + 11 + rows * ROW;
            g.fill(x, top, x + wide, top + ROW - 1, (int) (0x90 * strong) << 24 | 0x060810);
            String a = "[" + name(SHIKAI).getString() + "] " + Component.translatable(state == Moves.SHIKAI ? "move.ssbleach.seal" : "move.ssbleach.state.1").getString();
            float rest = Math.max(0, v[4] - now);
            String b = "[" + name(BANKAI).getString() + "] " + (rest > 0 ? (int) ((rest + 19) / 20) + "s" : Component.translatable("move.ssbleach.state.2").getString());
            if (state == Moves.BANKAI) {
                String c = "[" + name(ClientKin.ART).getString() + "] + 1-5";
                g.drawString(f, fit(f, c, wide - 8), x + 4, top + 2, 0xFFA8B2C4);
            } else {
                g.drawString(f, a, x + 4, top + 2, 0xFFD8DEEA);
                g.drawString(f, b, x + wide - 4 - f.width(b), top + 2, v[6] == 1 && rest <= 0 ? 0xFFFFD98A : 0xFF6A7280);
            }
        }
    }
}
