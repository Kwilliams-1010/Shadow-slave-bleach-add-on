package com.ssbleach.client;

import com.ssbleach.SsBleach;
import com.ssbleach.magic.Spell;
import com.ssbleach.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hold the key and the words come, one after another; let go and it happens. Scroll while it's held to choose another. */
@Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT)
public final class SpellHud {
    private static int[] casts = new int[0], rests = new int[0];
    private static long heard;
    private static Spell picked;
    private static boolean held, saying;
    private static int since;

    private SpellHud() {
    }

    public static void know(int[] c, int[] r) {
        casts = c;
        rests = r;
        heard = ticks();
    }

    /** They were hit, and lost their place. */
    public static void hush() {
        saying = false;
    }

    private static long ticks() {
        var l = Minecraft.getInstance().level;
        return l == null ? 0 : l.getGameTime();
    }

    private static List<Spell> known() {
        List<Spell> out = new ArrayList<>();
        for (Spell s : Spell.values()) {
            if (s.ordinal() < casts.length && casts[s.ordinal()] >= 0) {
                out.add(s);
            }
        }
        return out;
    }

    private static int rest(Spell s) {
        return s.ordinal() < rests.length ? (int) Math.max(0, rests[s.ordinal()] - (ticks() - heard)) : 0;
    }

    private static void begin(Minecraft mc) {
        saying = rest(picked) <= 0;
        since = mc.player.tickCount;
        if (saying) {
            Net.say(picked.ordinal());
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) {
            if (mc.player == null) {
                held = saying = false;
                casts = new int[0];
            }
            return;
        }
        boolean down = MoveHud.spells && ClientKin.ART.isDown() && mc.screen == null && mc.isWindowActive() && mc.player.isAlive() && !SceneView.running();
        if (down && !held) {
            List<Spell> k = known();
            if (k.isEmpty()) {
                mc.player.displayClientMessage(Component.translatable("spell.ssbleach.none"), true);
            } else {
                if (picked == null || !k.contains(picked)) {
                    picked = k.get(0);
                }
                begin(mc);
            }
        } else if (!down && held && saying) { // looking away isn't the same as letting go
            Net.said(mc.screen == null && mc.isWindowActive() && mc.player.isAlive());
            saying = false;
        }
        held = down;
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        List<Spell> k = known();
        if (held && picked != null && k.size() > 0 && e.getScrollDelta() != 0) {
            e.setCanceled(true);
            turn(mc, e.getScrollDelta() > 0 ? -1 : 1);
        }
    }

    static void choose(Spell s) {
        picked = s;
    }

    static void turn(Minecraft mc, int by) {
        List<Spell> k = known();
        if (saying) {
            Net.said(false);
        }
        picked = k.get(Math.floorMod(k.indexOf(picked) + by, k.size()));
        mc.player.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.6f);
        begin(mc);
    }

    // ---- what's seen

    /** How many are listed at once. */
    private static final int LISTED = 5;

    /** Then the words are on the screen, and the list only gets in the way of whoever they're for. */
    static boolean speaking() {
        return held && picked != null;
    }

    static boolean any() {
        return !known().isEmpty();
    }

    static int rows() {
        return Math.min(LISTED, known().size());
    }

    /** Beside the sword's moves, in the same place: everything they know, and how to say it. */
    static void list(GuiGraphics g, Font f, int x, int y, int wide, int row, float strong) {
        List<Spell> all = known();
        int n = rows(), at = Math.max(0, all.indexOf(picked)), first = Mth.clamp(at - n / 2, 0, all.size() - n);
        for (int i = 0; i < n; i++) {
            Spell s = all.get(first + i);
            int top = y + i * row, left = rest(s);
            boolean on = first + i == at;
            int color = net.minecraft.util.FastColor.ARGB32.lerp(0.5f, 0xFF000000 | s.color, 0xFFFFFFFF);
            g.fill(x, top, x + wide, top + row - 1, (int) ((on ? 0xB0 : 0x78) * strong) << 24 | 0x060810);
            if (on) {
                g.fill(x, top, x + 2, top + row - 1, color);
            }
            String end = left > 0 ? (left + 19) / 20 + "s" : "";
            g.drawString(f, MoveHud.fit(f, Component.translatable(s.key()).getString(), wide - 14 - f.width(end)), x + 6, top + 2, left > 0 ? 0xFF7C8492 : on ? 0xFFFFFFFF : color);
            g.drawString(f, end, x + wide - 4 - f.width(end), top + 2, 0xFFC8D0E0);
        }
        int top = y + n * row;
        g.fill(x, top, x + wide, top + row - 1, (int) (0x90 * strong) << 24 | 0x060810);
        g.drawString(f, MoveHud.fit(f, Component.translatable(n == 0 ? "move.ssbleach.spells.none" : "move.ssbleach.spells.how", ClientKin.ART.getTranslatedKeyMessage()).getString(), wide - 8), x + 4, top + 2, 0xFFA8B2C4);
    }

    @Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent e) {
            e.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "spell", (gui, g, partial, w, h) -> {
                Minecraft mc = Minecraft.getInstance();
                if (held && picked != null && mc.player != null && !mc.options.hideGui) {
                    draw(mc, g, partial, w, h);
                }
            });
        }
    }

    /** The bars across the top come first. */
    private static int bars(Minecraft mc) {
        java.util.Map<?, ?> all = net.minecraftforge.fml.util.ObfuscationReflectionHelper.getPrivateValue(net.minecraft.client.gui.components.BossHealthOverlay.class, mc.gui.getBossOverlay(), "f_93699_");
        return all == null ? 0 : Math.min(4, all.size());
    }

    private static int fade(int color, float a) {
        return Mth.clamp((int) (a * 255), 4, 255) << 24 | color & 0xFFFFFF;
    }

    private static void middle(GuiGraphics g, Font f, Component c, int x, int y, int color) {
        g.drawString(f, c, x - f.width(c) / 2, y, color);
    }

    private static void draw(Minecraft mc, GuiGraphics g, float partial, int w, int h) {
        Font f = mc.font;
        Spell s = picked;
        int c = casts[s.ordinal()], level = Spell.level(c), x = w / 2, y = 7 + 19 * bars(mc);
        List<Spell> all = known();
        float said = saying ? Mth.clamp((mc.player.tickCount - since + partial) / s.chant(level), 0, 1) : 0;
        boolean ready = saying && (said >= 1 || level == Spell.BY_HEART);
        int wide = 232, tall = all.size() > 1 ? 65 : 54;
        g.fillGradient(x - wide / 2, y - 5, x + wide / 2, y + tall, 0xA0060810, 0x40060810);
        int light = net.minecraft.util.FastColor.ARGB32.lerp(0.35f, 0xFF000000 | s.color, 0xFFFFFFFF);
        middle(g, f, s.whole().withStyle(c2 -> c2.withColor(light & 0xFFFFFF)), x, y, 0xFFFFFFFF);
        if (all.size() > 1) { // the one before and the one after
            int i = all.indexOf(s);
            Component a = Component.literal("\u2039 ").append(Component.translatable(all.get(Math.floorMod(i - 1, all.size())).key())), b = Component.translatable(all.get((i + 1) % all.size()).key()).append(" \u203a");
            g.drawString(f, a, x - wide / 2 + 4, y + 54, 0x90C8D0E0);
            g.drawString(f, b, x + wide / 2 - 4 - f.width(b), y + 54, 0x90C8D0E0);
        }
        if (!saying) {
            int left = rest(s);
            middle(g, f, left > 0 ? Component.translatable("spell.ssbleach.resting", Component.translatable(s.key()), (left + 19) / 20) : Component.translatable("spell.ssbleach.silent"), x, y + 18, 0xFFB0B8C8);
            return;
        }
        for (int n = 0; n < Spell.LINES; n++) { // the words, as they're said
            String line = Component.translatable(s.key() + ".say." + n).getString();
            float far = Mth.clamp(said * Spell.LINES - n, 0, 1);
            if (level == Spell.BY_HEART) {
                far = 1;
            }
            String done = line.substring(0, Math.round(line.length() * far));
            int at = x - f.width(line) / 2;
            g.drawString(f, line, at, y + 13 + n * 11, 0x38FFFFFF, false);
            if (!done.isEmpty()) {
                g.drawString(f, done, at, y + 13 + n * 11, fade(ready ? light : 0xF4F0E4, 1));
            }
        }
        int bar = 160, top = y + 48;
        g.fill(x - bar / 2 - 1, top - 1, x + bar / 2 + 1, top + 3, 0xC0000000);
        g.fill(x - bar / 2, top, x - bar / 2 + Math.round(bar * (level == Spell.BY_HEART ? 1 : said)), top + 2, 0xFF000000 | s.color);
        if (ready) {
            float p = 0.5f + 0.5f * Mth.sin((mc.player.tickCount + partial) * 0.35f);
            g.fill(x - bar / 2, top, x + bar / 2, top + 2, fade(0xFFFFFF, 0.25f + 0.5f * p));
        }
    }
}
