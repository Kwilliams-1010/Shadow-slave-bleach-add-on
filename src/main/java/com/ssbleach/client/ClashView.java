package com.ssbleach.client;

import com.ssbleach.net.Net;
import com.ssbleach.zanpakuto.Clash;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Two Bankai against each other. The sky, the ground and the air are split between them, and the line moves. */
public final class ClashView {
    private static Net.Clashing now;
    private static UUID one, two;
    private static long from;
    private static boolean broke;

    private ClashView() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener(ClashView::tick);
    }

    public static void begin(Net.Clashing c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Entity a = mc.level.getEntity(c.a()), b = mc.level.getEntity(c.b());
        if (a == null || b == null) {
            return;
        }
        now = c;
        one = a.getUUID();
        two = b.getUUID();
        from = mc.level.getGameTime();
        broke = false;
        Domain.ready(c.worldA());
        Domain.ready(c.worldB());
        Flourish.shake(1.4f);
        if (a == mc.player || b == mc.player) {
            boolean first = a == mc.player;
            SceneView.clash(c, first ? c.b() : c.a());
        }
    }

    public static void over(int who) {
        if (now != null && now.a() == who) {
            now = null;
            SceneView.unclash();
        }
    }

    static Net.Clashing now() {
        return now;
    }

    static float at() {
        Minecraft mc = Minecraft.getInstance();
        return now == null || mc.level == null ? 1 : Mth.clamp((mc.level.getGameTime() - from + mc.getFrameTime()) / now.length(), 0, 1);
    }

    static float push() {
        return Clash.push(at(), now.wins(), now.edge());
    }

    /** Where the two worlds meet. When one of them goes, the line goes on past them. */
    private static Vec3 meets() {
        float t = at(), p = push();
        double far = 0.5 + 0.44 * p + (t > Clash.BREAK ? p * 7 * (t - Clash.BREAK) / (1 - Clash.BREAK) : 0);
        return now.atA().add(now.atB().subtract(now.atA()).scale(far));
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || now == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || at() >= 1) {
            now = null;
            return;
        }
        if (mc.player != null && mc.player.position().distanceToSqr(now.atA()) < 40 * 40) {
            float t = at();
            if (t < Clash.BREAK && (mc.level.getGameTime() - from) % 12 == 6) {
                Flourish.shake(0.35f + 0.5f * t);
            } else if (t >= Clash.BREAK && !broke) {
                broke = true;
                Flourish.shake(1.6f);
            }
        }
    }

    // ---- for client/Domain.java

    /** Is theirs still open, whatever they look like? It's kept up until it breaks. */
    static boolean holds(UUID who) {
        return now != null && at() < Clash.BREAK && (who.equals(one) || who.equals(two));
    }

    /** Somebody who isn't a player has a world as well, for as long as this lasts. */
    static void lend(Level w, Vec3 eye) {
        if (now == null) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            Entity e = w.getEntity(i == 0 ? now.a() : now.b());
            UUID id = i == 0 ? one : two;
            if (e instanceof Player) {
                Domain.known(id, i == 0 ? now.worldA() : now.worldB());
            } else if (at() < Clash.BREAK || now.wins() == (i == 0 ? 1 : -1)) {
                Domain.lend(id, i == 0 ? now.worldA() : now.worldB(), i == 0 ? now.atA() : now.atB(), e == null ? 0 : e.getYRot(), eye);
            }
        }
    }

    /** Whose side of the line somebody is on, or null when there isn't one. */
    static UUID here(Vec3 eye) {
        if (now == null) {
            return null;
        }
        Vec3 way = now.atB().subtract(now.atA());
        return eye.subtract(meets()).dot(way) < 0 ? one : two;
    }

    /** For one of the two: which way is out of their part, and how far from the camera it ends. */
    static float[] line(UUID who, Vec3 eye, float partial) {
        if (now == null || who == null || !who.equals(one) && !who.equals(two)) {
            return null;
        }
        Vec3 way = now.atB().subtract(now.atA()).multiply(1, 0, 1).normalize();
        if (who.equals(two)) {
            way = way.scale(-1);
        }
        return new float[] {(float) way.x, (float) way.z, (float) meets().subtract(eye).multiply(1, 0, 1).dot(way)};
    }

    // ---- the camera, for the two of them

    /** Side on, low, a little nearer to whoever is losing. */
    static Vec3[] look(boolean side) {
        Vec3 way = now.atB().subtract(now.atA()), mid = now.atA().add(way.scale(0.5)), across = new Vec3(-way.z, 0, way.x).normalize().scale(side ? 1 : -1);
        float t = at(), in = SceneView.ease(0, 0.3f, t), k = SceneView.ease(Clash.BREAK, 1, t);
        double far = way.length() * 0.52 + Mth.lerp(in, 3.2f, 1.6f) + 3.4 * k;
        Vec3 to = mid.lerp(meets(), t < Clash.BREAK ? 0.45 : 0.3 * (1 - k)).add(0, Mth.lerp(k, 1.7f, 2.2f), 0);
        Vec3 off = across.yRot((float) Math.toRadians(Mth.lerp(t, -16, 12))).scale(far).add(0, Mth.lerp(in, 2.6f, 0.9f) + 1.6 * k, 0);
        return new Vec3[] {mid.add(off), to};
    }

    static float fov() {
        float t = at();
        return Mth.lerp(SceneView.ease(Clash.BREAK - 0.12f, Clash.BREAK, t), 74, 62) + 26 * SceneView.ease(Clash.BREAK, Clash.BREAK + 0.05f, t);
    }

    // ---- what's written over it

    static void write(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        float t = at(), in = SceneView.ease(0.02f, 0.10f, t), out = 1 - SceneView.ease(0.93f, 0.99f, t);
        int bar = Math.round(h * 0.115f * SceneView.ease(0, 0.06f, t) * (1 - SceneView.ease(0.96f, 1, t)));
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        float flash = t < Clash.BREAK ? 0 : 1 - SceneView.ease(Clash.BREAK, Clash.BREAK + 0.10f, t);
        flash = Math.max(flash * 0.8f, 0.7f * (1 - SceneView.ease(0, 0.05f, t))) * mc.options.screenEffectScale().get().floatValue();
        if (flash > 0.01f) {
            g.fill(0, 0, w, h, (int) (255 * flash) << 24 | 0xFFFFFF);
        }
        int[] order = first() ? new int[] {0, 1} : new int[] {1, 0}; // whoever is on the left of the picture
        float p = first() ? push() : -push();
        for (int i = 0; i < 2; i++) {
            boolean a = order[i] == 0, lost = t >= Clash.BREAK && now.wins() != (a ? 1 : -1);
            Component name = a ? now.nameA() : now.nameB();
            String bankai = (a ? now.bankaiA() : now.bankaiB()).getString();
            int rgb = SceneView.pale(a ? now.colorA() : now.colorB());
            float x = w * (i == 0 ? 0.24f : 0.76f), slide = (1 - in) * w * (i == 0 ? -0.3f : 0.3f), y = h * 0.20f, k = in * out * (lost ? 0.35f : 1);
            Component c = SceneView.brush(bankai);
            float size = Math.min(2.2f, w * 0.40f / Math.max(1, f.width(c)));
            SceneView.line(g, f, c, x + slide, y, size, rgb, k);
            SceneView.line(g, f, name, x + slide, y - 13, Math.min(1.1f, w * 0.40f / Math.max(1, f.width(name))), 0xFFFFFF, k);
            int power = a ? now.powerA() : now.powerB();
            SceneView.line(g, f, Component.translatable("clash.ssbleach.power", Math.round(power * SceneView.ease(0.08f, 0.40f, t))), x + slide, y + size * 13 + 4, 1.3f, rgb, k);
        }
        // the bar: what's whose
        int wide = Math.round(w * 0.31f), y = h - bar - 24, x = w / 2, cut = x + Math.round(wide * p);
        int alpha = (int) (235 * in * out), l = now(order[0]), r = now(order[1]);
        g.fill(x - wide - 2, y - 2, x + wide + 2, y + 8, (int) (170 * in * out) << 24);
        g.fill(x - wide, y, cut, y + 6, alpha << 24 | l);
        g.fill(cut, y, x + wide, y + 6, alpha << 24 | r);
        g.fillGradient(x - wide, y, x + wide, y + 3, (int) (90 * in * out) << 24 | 0xFFFFFF, 0xFFFFFF);
        g.fill(cut - 1, y - 4, cut + 1, y + 10, alpha << 24 | 0xFFFFFF);
        if (t < 0.36f) {
            float k = SceneView.ease(0.05f, 0.11f, t) * (1 - SceneView.ease(0.28f, 0.36f, t));
            SceneView.line(g, f, SceneView.brush(Component.translatable("clash.ssbleach.title").getString()), w / 2f, h * 0.44f, 3.6f * (1.4f - 0.4f * SceneView.ease(0.05f, 0.12f, t)), 0xFFFFFF, k);
        } else if (t >= Clash.BREAK) {
            boolean mine = mc.player != null && (now.wins() == 1 ? now.a() : now.b()) == mc.player.getId();
            Component c = SceneView.brush(Component.translatable(now.wins() == 0 ? "clash.ssbleach.title.even" : mine ? "clash.ssbleach.title.won" : "clash.ssbleach.title.lost").getString());
            float k = SceneView.ease(Clash.BREAK + 0.02f, Clash.BREAK + 0.08f, t);
            SceneView.line(g, f, c, w / 2f, h * 0.44f, 3.4f * (1.3f - 0.3f * k), now.wins() == 0 ? 0xFFFFFF : SceneView.pale(now.wins() == 1 ? now.colorA() : now.colorB()), k * out);
        }
    }

    private static int now(int which) {
        return which == 0 ? now.colorA() : now.colorB();
    }

    private static boolean left = true;

    private static boolean first() {
        return left;
    }

    /** @param side which way the camera looks from: that decides who's on the left */
    static void sided(boolean side) {
        left = side;
    }
}
