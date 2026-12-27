package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.net.Net;
import com.ssbleach.zanpakuto.Rarity;
import com.ssbleach.zanpakuto.Scenes;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** The owner's side of a scene: where the camera goes, and what is written across it. For everyone, how the blade is held up. */
public final class SceneView {
    private record Scene(int who, int length, Rarity rarity, int color, float yaw, String name, String meaning, String phrase, long from) {
        /** 0 to 1. */
        float at() {
            Minecraft mc = Minecraft.getInstance();
            return mc.level == null ? 1 : Mth.clamp((mc.level.getGameTime() - from + mc.getFrameTime()) / length, 0, 1);
        }
    }

    private static final Map<Integer, Scene> SEEN = new HashMap<>();
    private static Scene mine;
    private static Marker eye;
    private static CameraType before;
    private static Vec3 stood;
    private static boolean let, flashed, side;
    private static float fov, reach;

    private SceneView() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener(SceneView::frame);
        MinecraftForge.EVENT_BUS.addListener(SceneView::tick);
        MinecraftForge.EVENT_BUS.addListener(SceneView::write);
        MinecraftForge.EVENT_BUS.addListener((RenderHandEvent e) -> e.setCanceled(mine != null || e.isCanceled()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderNameTagEvent e) -> {
            if (mine != null) {
                e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (mine != null) {
                e.setFOV(fov);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (mine != null) {
                e.setCanceled(true);
                e.setSwingHand(false);
            }
        });
    }

    public static boolean running() {
        return mine != null;
    }

    public static void begin(int who, int length, int rarity, int element, int color, float yaw, String name, String meaning, String phrase) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Scene s = new Scene(who, length, Rarity.values()[Math.floorMod(rarity, Rarity.values().length)], color, yaw, name, meaning, phrase, mc.level.getGameTime());
        SEEN.put(who, s);
        if (who == mc.player.getId()) {
            stop();
            mine = s;
            let = flashed = false;
            stood = mc.player.position();
            reach = 9;
            side = room(mc, spot(yaw, 38, 3, 1)) >= room(mc, spot(yaw, -38, 3, 1));
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            eye = new Marker(EntityType.MARKER, mc.level);
            look(mc);
            mc.setCameraEntity(eye);
        }
    }

    public static void over(int who) {
        SEEN.remove(who);
        if (mine != null && mine.who == who) {
            stop();
        }
    }

    /** Whatever ended it, their own eyes are given back. */
    private static void stop() {
        if (mine == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mine = null;
        eye = null;
        if (before != null) {
            mc.options.setCameraType(before);
        }
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SEEN.clear();
        } else if (!SEEN.isEmpty()) {
            SEEN.values().removeIf(s -> s.at() >= 1);
        }
        if (mine == null) {
            return;
        }
        // the server says when it's over; if it never does, a moment later it's over anyway
        boolean late = mc.level == null || mc.level.getGameTime() - mine.from > mine.length + 30;
        if (mc.player == null || mc.level == null || !mc.player.isAlive() || late || eye == null || eye.level() != mc.level) {
            stop();
            return;
        }
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(stood);
        mc.player.setYRot(mine.yaw);
        mc.player.setYBodyRot(mine.yaw);
        mc.player.setYHeadRot(mine.yaw);
        mc.player.setXRot(0);
        boolean down = mc.options.keyShift.isDown() || mc.options.keyJump.isDown();
        if (!down) {
            let = true; // whoever asked for Bankai was sneaking: they have to let go first
        } else if (let && mine.at() > 0.06f) {
            let = false;
            Net.skipScene();
        }
        if (!flashed && mine.at() >= Scenes.PEAK) {
            flashed = true;
            Flourish.shake(1.5f);
        }
    }

    private static void frame(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START && mine != null && eye != null && Minecraft.getInstance().level != null) {
            look(Minecraft.getInstance());
        }
    }

    // ---- the camera

    private static float ease(float a, float b, float t) {
        t = Mth.clamp((t - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Out from where they stand, turned from where they face, and up. */
    private static Vec3 spot(float yaw, double degrees, double far, double up) {
        double a = Math.toRadians(yaw + degrees);
        return new Vec3(-Math.sin(a) * far, up, Math.cos(a) * far);
    }

    private static double room(Minecraft mc, Vec3 way) {
        Vec3 from = mc.player.position().add(0, 1.4, 0);
        HitResult hit = mc.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? way.length() : hit.getLocation().distanceTo(from);
    }

    private static void look(Minecraft mc) {
        Scene s = mine;
        float t = s.at(), flip = side ? 1 : -1;
        Vec3 off, to;
        if (t < 0.26f) { // close, from the front: the hand and the blade
            float k = ease(0, 0.26f, t);
            off = spot(s.yaw, flip * Mth.lerp(k, 46, 30), Mth.lerp(k, 2.7f, 2.0f), Mth.lerp(k, 0.75f, 1.25f));
            to = new Vec3(0, Mth.lerp(k, 1.15f, 1.5f), 0);
            fov = Mth.lerp(k, 58, 50);
        } else if (t < Scenes.PEAK) { // round them, rising, while it gathers
            float k = (t - 0.26f) / (Scenes.PEAK - 0.26f);
            off = spot(s.yaw, flip * Mth.lerp(k, 118, 322), Mth.lerp(k, 5.2f, 7.4f), Mth.lerp(k, 2.0f, 4.6f));
            to = new Vec3(0, Mth.lerp(k, 1.4f, 1.8f), 0);
            fov = Mth.lerp(k, 66, 74);
        } else if (s.rarity != Rarity.AGELESS || t < 0.83f) { // low, in front, thrown back as it opens
            float k = ease(Scenes.PEAK - 0.12f, 1, t);
            off = spot(s.yaw, flip * Mth.lerp(k, -14, -24), Mth.lerp(k, 3.6f, 7.0f), Mth.lerp(k, 1.0f, 2.1f));
            to = new Vec3(0, Mth.lerp(k, 1.35f, 1.15f), 0);
            fov = Mth.lerp(k, 84, 70);
        } else { // and from above, to see what it wrote on the ground
            float k = ease(0.80f, 1, t);
            off = spot(s.yaw, 180 + flip * Mth.lerp(k, 24, 0), Mth.lerp(k, 5.6f, 8.6f), Mth.lerp(k, 11.5f, 8.2f));
            to = new Vec3(0, 0.2, 0).add(spot(s.yaw, 180, 1.6, 0));
            fov = 70;
        }
        // never through a wall: it comes in as far as it must at once, and goes back out gently
        Vec3 aim = stood.add(to), want = stood.add(off), line = want.subtract(aim);
        double full = line.length();
        HitResult hit = mc.level.clip(new ClipContext(aim, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        float free = (float) (hit.getType() == HitResult.Type.MISS ? full : Math.max(0.9, hit.getLocation().distanceTo(aim) - 0.35));
        reach = free < reach ? free : Math.min(free, reach + 0.25f);
        Vec3 at = aim.add(line.scale(Math.min(full, reach) / full)), d = aim.subtract(at);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        eye.setPos(at);
        eye.xo = eye.xOld = at.x;
        eye.yo = eye.yOld = at.y;
        eye.zo = eye.zOld = at.z;
        eye.setYRot(yaw);
        eye.setXRot(pitch);
        eye.yRotO = yaw;
        eye.xRotO = pitch;
    }

    // ---- what is written on it

    private static void write(RenderGuiEvent.Pre e) {
        if (mine == null) {
            return;
        }
        e.setCanceled(true); // hearts and hotbar can wait
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), bar = Math.round(h * 0.115f * ease(0, 0.06f, mine.at()) * (1 - ease(0.96f, 1, mine.at())));
        float t = mine.at(), peak = Scenes.PEAK;
        Font f = mc.font;
        int rgb = mine.color;
        // the colour of the blade creeps in from above and below, then the flash
        int tone = (int) (70 * ease(0.2f, peak, t) * (1 - ease(peak, 1, t) * 0.5f));
        g.fillGradient(0, 0, w, h / 2, tone << 24 | rgb, rgb & 0xFFFFFF);
        g.fillGradient(0, h / 2, w, h, rgb & 0xFFFFFF, tone << 24 | rgb);
        float flash = t < peak ? ease(peak - 0.02f, peak, t) : 1 - ease(peak, peak + 0.07f, t);
        flash *= 0.5f * mc.options.screenEffectScale().get().floatValue();
        if (flash > 0.01f) {
            g.fill(0, 0, w, h, (int) (255 * flash) << 24 | 0xFFFFFF);
        }
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        if (t < 0.03f || t > 0.97f) { // out of black, and back into it
            g.fill(0, 0, w, h, (int) (255 * (t < 0.03f ? 1 - t / 0.03f : (t - 0.97f) / 0.03f)) << 24);
        }
        // what they say to it, a letter at a time
        int cut = mine.phrase.lastIndexOf(", ");
        String said = cut > 0 ? mine.phrase.substring(0, cut) + "..." : mine.phrase;
        if (t > 0.07f && t < peak - 0.03f) {
            int n = Mth.clamp((int) ((t - 0.07f) / 0.24f * said.length()), 0, said.length());
            line(g, f, Component.literal(said.substring(0, n)).withStyle(s -> s.withItalic(true)), w / 2f, h - bar - 26, 1.5f, 0xFFFFFF, 1 - ease(peak - 0.08f, peak - 0.03f, t));
        }
        // and what it's called
        if (t >= peak) {
            float in = ease(peak, peak + 0.07f, t), out = 1 - ease(0.93f, 0.98f, t), y = h * 0.70f;
            String name = mine.name.toUpperCase(java.util.Locale.ROOT);
            float size = Math.min(3.3f, w * 0.7f / Math.max(1, f.width(name))) * (1.35f - 0.35f * in);
            int shade = (int) (150 * in * out), top = (int) (y - size * 4 - 22);
            g.fillGradient(0, top, w, (int) y, 0, shade << 24);
            g.fill(0, (int) y, w, h - bar, shade << 24);
            int wide = (int) (w * 0.36f * ease(peak + 0.02f, peak + 0.14f, t));
            g.fillGradient(w / 2 - wide, (int) (y + size * 5.2f), w / 2 + wide, (int) (y + size * 5.2f) + 1, (int) (220 * out) << 24 | rgb, (int) (220 * out) << 24 | rgb);
            line(g, f, Component.literal(name).withStyle(s -> s.withBold(true)), w / 2f, y - size * 4, size, pale(rgb), in * out);
            line(g, f, Component.literal(mine.meaning), w / 2f, y + size * 5.2f + 7, 1.6f, 0xFFFFFF, ease(peak + 0.06f, peak + 0.13f, t) * out);
            line(g, f, Component.translatable(mine.rarity.key() + ".short"), w / 2f, y - size * 4 - 14, 1, mine.rarity.color, ease(peak + 0.1f, peak + 0.17f, t) * out);
        }
        if (bar > 14) {
            line(g, f, Component.translatable("scene.ssbleach.skip", mc.options.keyShift.getTranslatedKeyMessage()), w - 6 - f.width(Component.translatable("scene.ssbleach.skip", mc.options.keyShift.getTranslatedKeyMessage())) / 2f, h - bar / 2f - 4, 1, 0x8A8F9A, 0.9f);
        }
    }

    private static int pale(int rgb) {
        return (rgb >> 16 & 255) / 2 + 127 << 16 | (rgb >> 8 & 255) / 2 + 127 << 8 | (rgb & 255) / 2 + 127;
    }

    private static void line(GuiGraphics g, Font f, Component c, float x, float y, float size, int rgb, float a) {
        int alpha = (int) (255 * Mth.clamp(a, 0, 1));
        if (alpha < 8) { // the game draws very faint letters as if they were solid
            return;
        }
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.scale(size, size, 1);
        g.drawString(f, c, -f.width(c) / 2, 0, alpha << 24 | rgb, true);
        p.popPose();
        g.flush();
    }

    // ---- how they stand

    private static final HumanoidModel.ArmPose RAISED = HumanoidModel.ArmPose.create("SSBLEACH_RAISED", false, (model, who, arm) -> {
        Scene s = SEEN.get(who.getId());
        if (s == null) {
            return;
        }
        float t = s.at(), up = ease(0.22f, 0.40f, t), open = ease(Scenes.PEAK - 0.015f, Scenes.PEAK + 0.05f, t), end = ease(0.94f, 1, t), o = arm == HumanoidArm.RIGHT ? 1 : -1;
        var a = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        var b = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        float forward = ease(0.02f, 0.14f, t);
        // held out in front, then straight up, then brought down and away
        float x = Mth.lerp(open, Mth.lerp(up, -1.25f * forward, -2.95f), -0.75f), z = Mth.lerp(open, Mth.lerp(up, 0, 0.12f), 0.55f), y = Mth.lerp(open, Mth.lerp(up, -0.35f * forward, 0), 0.35f);
        a.xRot = Mth.lerp(end, x, a.xRot);
        a.yRot = Mth.lerp(end, y * o, a.yRot);
        a.zRot = Mth.lerp(end, z * o, a.zRot);
        b.zRot = Mth.lerp(end, -o * (0.1f + 0.35f * open), b.zRot);
        b.xRot = Mth.lerp(end, 0.15f * up, b.xRot);
    });

    public static final IClientItemExtensions HOLD = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity who, InteractionHand hand, ItemStack s) {
            return hand == InteractionHand.MAIN_HAND && SEEN.containsKey(who.getId()) ? RAISED : null;
        }
    };
}
