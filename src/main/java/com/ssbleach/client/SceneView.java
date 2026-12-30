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
    private record Scene(int who, int on, int length, int shots, int color, float yaw, String name, String meaning, String phrase, String tag, int tagColor, long from) {
        boolean boss() {
            return shots >= Scenes.RISES && shots <= Scenes.FAR;
        }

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
    private static float fov, reach, tall;
    private static int ticks;
    private static boolean drawn;

    private SceneView() {
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener(SceneView::frame);
        MinecraftForge.EVENT_BUS.addListener(SceneView::tick);
        MinecraftForge.EVENT_BUS.addListener(SceneView::write);
        MinecraftForge.EVENT_BUS.addListener((RenderHandEvent e) -> e.setCanceled(mine != null || e.isCanceled()));
        MinecraftForge.EVENT_BUS.addListener(Pair::onHand);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderNameTagEvent e) -> {
            if (mine != null) {
                e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) -> {
            // whatever wandered in between them and the camera isn't in the picture
            if (mine != null && eye != null && e.getEntity().getId() != mine.who && e.getEntity().getId() != mine.on
                    && e.getEntity().getBoundingBox().inflate(1.8).contains(eye.position())) {
                e.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
            if (mine != null) {
                e.setFOV(fov);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.MovementInputUpdateEvent e) -> {
            if (mine != null && (mine.shots == Scenes.FINISH || mine.shots == Scenes.CLASH)) { // they're busy
                e.getInput().forwardImpulse = e.getInput().leftImpulse = 0;
                e.getInput().jumping = false;
            }
        });
        MinecraftForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (mine != null) {
                e.setCanceled(true);
                e.setSwingHand(false);
            }
        });
    }

    /** From 0 to 1: how much darker everything is while a blade gathers itself. */
    static float gathering() {
        if (mine == null || mine.boss() || mine.shots == Scenes.RELEASE || mine.shots == Scenes.FINISH || mine.shots == Scenes.CLASH) {
            return 0;
        }
        float t = mine.at();
        return ease(0.05f, 0.4f, t) * (1 - ease(Scenes.PEAK, Scenes.PEAK + 0.12f, t));
    }

    public static boolean running() {
        return mine != null;
    }

    /** How much of something this big is left in the picture: nothing stands right in front of the camera. */
    public static float clear(Vec3 at, float size) {
        if (mine == null || eye == null || mine.boss()) {
            return 1;
        }
        double far = eye.position().distanceTo(at.add(0, size * 0.5, 0));
        return ease(1.4f + size * 0.6f, 3.0f + size * 0.9f, (float) far);
    }

    /** The words may be keys of the language file. */
    private static String word(String s) {
        return net.minecraft.client.resources.language.I18n.exists(s) ? net.minecraft.client.resources.language.I18n.get(s) : s;
    }

    public static void begin(int who, int on, int length, int shots, int color, float yaw, String name, String meaning, String phrase, String tag, int tagColor) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        int calling = name.startsWith("transformation.ssbleach.") ? Scenes.calling(name.substring(24)) : 0;
        int form = name.startsWith("form.ssbleach.") ? java.util.Arrays.asList(Scenes.WORLDS).indexOf(name.substring(14)) + 1 : 0;
        String means = means(name), also = means(meaning);
        name = word(name);
        meaning = word(meaning);
        if (!means.isEmpty() && (calling > 0 || shots == Scenes.FINISH || shots == Scenes.ACE)) { // what the name means, under it
            meaning = means;
        } else if (shots == Scenes.FINISH) {
            meaning = "";
        } else if (!also.isEmpty()) {
            meaning = meaning + " (" + also + ")";
        }
        int comma = shots >= Scenes.RISES && shots <= Scenes.FAR ? name.indexOf(", ") : -1;
        if (comma > 0) { // "Somebody, Who Does Something"
            meaning = name.substring(comma + 2);
            name = name.substring(0, comma);
        }
        Scene s = new Scene(who, on, length, shots, color, yaw, name, meaning, word(phrase), word(tag), tagColor, mc.level.getGameTime());
        if (!s.boss()) {
            SEEN.put(who, s);
        }
        if (who == mc.player.getId()) {
            stop();
            mine = s;
            let = flashed = false;
            if (!s.boss() && shots <= Scenes.ACE) {
                Domain.ready(calling + form > 0 ? 7 + calling + form : Math.floorMod(ClientKin.of(mc.player.getUUID())[2], 8));
            }
            stood = mc.player.position();
            reach = 9;
            tall = mc.player.getEyeHeight();
            ticks = 0;
            drawn = false;
            double off = s.boss() ? 7 : 3;
            side = room(mc, s, spot(yaw, 38, off, 1)) >= room(mc, s, spot(yaw, -38, off, 1));
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            eye = new Marker(EntityType.MARKER, mc.level);
            look(mc);
            mc.setCameraEntity(eye);
        }
    }

    /** The same camera, for two people at once. */
    static void clash(com.ssbleach.net.Net.Clashing c, int other) {
        Minecraft mc = Minecraft.getInstance();
        if (mine != null) {
            stop();
        }
        boolean first = other == c.b();
        Vec3 me = first ? c.atA() : c.atB(), them = first ? c.atB() : c.atA(), d = them.subtract(me);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        mine = new Scene(mc.player.getId(), other, c.length(), Scenes.CLASH, first ? c.colorA() : c.colorB(), yaw, "", "", "", "", 0xFFFFFF, mc.level.getGameTime());
        let = flashed = false;
        stood = me;
        reach = 3;
        tall = mc.player.getEyeHeight();
        ticks = 0;
        drawn = false;
        Vec3 mid = c.atA().add(c.atB()).scale(0.5).add(0, 1.6, 0), across = new Vec3(-d.z, 0, d.x).normalize().scale(first ? 1 : -1);
        double[] free = new double[2];
        for (int i = 0; i < 2; i++) {
            Vec3 to = mid.add(across.scale(i == 0 ? 9 : -9));
            HitResult hit = mc.level.clip(new ClipContext(mid, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            free[i] = hit.getType() == HitResult.Type.MISS ? 9 : hit.getLocation().distanceTo(mid);
        }
        side = free[0] >= free[1];
        ClashView.sided(side);
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        eye = new Marker(EntityType.MARKER, mc.level);
        look(mc);
        mc.setCameraEntity(eye);
    }

    static void unclash() {
        if (mine != null && mine.shots == Scenes.CLASH) {
            stop();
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
        if (drawn) {
            ticks++;
        }
        // the server says when it's over; if it never does, a moment later it's over anyway
        boolean late = mc.level == null || mc.level.getGameTime() - mine.from > mine.length + 30;
        if (mc.player == null || mc.level == null || !mc.player.isAlive() || late || eye == null || eye.level() != mc.level) {
            stop();
            return;
        }
        if (mine.shots == Scenes.FINISH) {
            stood = mc.player.position();
            if (mc.options.keyShift.isDown() && mine.at() > 0.1f) {
                Net.skipScene();
            }
            return;
        }
        if (mine.shots == Scenes.CLASH) {
            boolean broken = mine.at() >= com.ssbleach.zanpakuto.Clash.BREAK;
            if (mine.at() >= 1 || ClashView.now() == null) {
                stop();
                return;
            }
            if (mc.options.keyShift.isDown() && let) { // only the picture: the rest of it isn't theirs to skip
                stop();
                return;
            }
            let |= !mc.options.keyShift.isDown();
            if (broken) {
                return;
            }
        }
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(stood);
        float faces = mine.boss() ? mine.yaw + 180 : mine.yaw;
        mc.player.setYRot(faces);
        mc.player.setYBodyRot(faces);
        mc.player.setYHeadRot(faces);
        mc.player.setXRot(0);
        if (mine.shots == Scenes.CLASH) {
            return;
        }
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
            drawn = true;
            look(Minecraft.getInstance());
        }
    }

    // ---- the camera

    static float ease(float a, float b, float t) {
        t = Mth.clamp((t - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Out from where they stand, turned from where they face, and up. */
    private static Vec3 spot(float yaw, double degrees, double far, double up) {
        double a = Math.toRadians(yaw + degrees);
        return new Vec3(-Math.sin(a) * far, up, Math.cos(a) * far);
    }

    /** Where the one it's about is standing. */
    private static Vec3 base(Minecraft mc, Scene s) {
        Entity e = s.boss() ? mc.level.getEntity(s.on) : s.shots == Scenes.FINISH ? mc.player : null;
        return e == null ? stood : e.getPosition(mc.getFrameTime());
    }

    /** Is this their own sword's doing, rather than an Aspect's? Then it has a sky. */
    private static boolean ours(Minecraft mc) {
        int k = ClientKin.of(mc.player.getUUID())[1];
        return (k & com.ssbleach.kin.Kindred.BANKAI) != 0 || com.ssbleach.kin.Kindred.world(k) > 0;
    }

    private static double room(Minecraft mc, Scene s, Vec3 way) {
        Vec3 from = base(mc, s).add(0, 1.4, 0);
        HitResult hit = mc.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS ? way.length() : hit.getLocation().distanceTo(from);
    }

    private static void look(Minecraft mc) {
        Scene s = mine;
        float t = s.at(), flip = side ? 1 : -1;
        float peak = Scenes.PEAK;
        Vec3 off, to, base = base(mc, s);
        boolean grand = s.length >= Rarity.AGELESS.scene;
        if (s.boss()) {
            Entity e = mc.level.getEntity(s.on);
            float h = e == null ? 4 : e.getBbHeight(), w = e == null ? 2 : e.getBbWidth(), far = 2.2f + h * 1.05f + w * 0.7f;
            if (s.shots == Scenes.RISES) { // from its feet up to its face
                if (t < 0.5f) {
                    float k = ease(0, 0.5f, t);
                    off = spot(s.yaw, flip * Mth.lerp(k, 24, 12), far * Mth.lerp(k, 0.75f, 0.95f), Mth.lerp(k, 0.5f, h * 0.35f));
                    to = new Vec3(0, h * Mth.lerp(k, 0.12f, 0.8f), 0);
                    fov = 62;
                } else {
                    float k = ease(0.5f, 1, t);
                    off = spot(s.yaw, flip * Mth.lerp(k, -34, -18), far * Mth.lerp(k, 1.0f, 1.65f), h * Mth.lerp(k, 0.3f, 0.45f));
                    to = new Vec3(0, h * 0.52, 0);
                    fov = Mth.lerp(k, 78, 68);
                }
            } else if (s.shots == Scenes.CIRCLED) { // round it, close, then back
                if (t < peak) {
                    float k = t / peak;
                    off = spot(s.yaw, flip * Mth.lerp(k, 150, 20), far * Mth.lerp(k, 0.9f, 1.05f), h * Mth.lerp(k, 0.95f, 0.5f));
                    to = new Vec3(0, h * 0.66, 0);
                    fov = 66;
                } else {
                    float k = ease(peak, 1, t);
                    off = spot(s.yaw, flip * Mth.lerp(k, 6, -4), far * Mth.lerp(k, 0.9f, 1.5f), h * Mth.lerp(k, 0.32f, 0.4f));
                    to = new Vec3(0, h * 0.55, 0);
                    fov = Mth.lerp(k, 84, 68);
                }
            } else { // very small, a long way off; and then very near
                if (t < 0.42f) {
                    float k = ease(0, 0.42f, t);
                    off = spot(s.yaw, flip * Mth.lerp(k, 30, 20), far * Mth.lerp(k, 2.9f, 2.1f), h * 0.9f);
                    to = new Vec3(0, h * 0.5, 0);
                    fov = 56;
                } else if (t < peak) {
                    float k = ease(0.42f, peak, t);
                    off = spot(s.yaw, -flip * 20, far * Mth.lerp(k, 0.62f, 0.52f), h * 0.86f);
                    to = new Vec3(0, h * 0.86, 0);
                    fov = 46;
                } else {
                    float k = ease(peak, 1, t);
                    off = spot(s.yaw, flip * Mth.lerp(k, 2, 12), far * Mth.lerp(k, 0.85f, 1.45f), h * Mth.lerp(k, 0.1f, 0.3f));
                    to = new Vec3(0, h * 0.55, 0);
                    fov = Mth.lerp(k, 88, 70);
                }
            }
        } else if (s.shots == Scenes.CLASH) {
            if (ClashView.now() == null) {
                return;
            }
            Vec3[] at = ClashView.look(side);
            off = at[0].subtract(base);
            to = at[1].subtract(base);
            fov = ClashView.fov();
        } else if (s.shots == Scenes.FINISH) {
            if (t < 0.24f) { // their face, for as long as it takes to say it
                float k = ease(0, 0.24f, t);
                off = spot(s.yaw, -Mth.lerp(k, 44, 32), Mth.lerp(k, 3.6f, 2.9f), Mth.lerp(k, 1.0f, 1.4f)); // from the side that isn't holding the sword
                to = new Vec3(0, 1.5, 0);
                fov = Mth.lerp(k, 56, 48);
            } else { // and then everything else, from behind them, further and further back
                float k = ease(0.24f, 0.95f, t);
                off = spot(s.yaw, 180 + Mth.lerp(k, 24, 10), Mth.lerp(k, 6.6f, 13), Mth.lerp(k, 2.8f, 7.0f));
                to = new Vec3(0, 1.4, 0).add(spot(s.yaw, 0, Mth.lerp(k, 2.5f, 7), 0));
                fov = Mth.lerp(k, 92, 78);
            }
        } else if (s.shots == Scenes.RELEASE) { // the hand, the blade, and one step back
            if (t < peak - 0.06f) {
                float k = ease(0, peak - 0.06f, t);
                off = spot(s.yaw, flip * Mth.lerp(k, 62, 26), Mth.lerp(k, 2.5f, 1.9f), Mth.lerp(k, 1.0f, 1.5f));
                to = new Vec3(0, Mth.lerp(k, 1.2f, 1.75f), 0);
                fov = Mth.lerp(k, 60, 52);
            } else {
                float k = ease(peak - 0.06f, 1, t);
                off = spot(s.yaw, flip * Mth.lerp(k, -52, -34), Mth.lerp(k, 3.0f, 5.2f), Mth.lerp(k, 0.8f, 1.5f));
                to = new Vec3(0, 1.25, 0);
                fov = Mth.lerp(k, 80, 68);
            }
        } else if (s.shots == Scenes.ACE) {
            if (t < 0.2f) { // the eyes, and nothing else
                float k = ease(0, 0.2f, t);
                off = spot(s.yaw, flip * Mth.lerp(k, 34, 8), Mth.lerp(k, 1.35f, 0.95f), 1.68f);
                to = new Vec3(0, 1.62, 0);
                fov = 42;
            } else if (t < peak) { // up and round, faster and faster
                float k = (t - 0.2f) / (peak - 0.2f), q = k * k;
                off = spot(s.yaw, flip * Mth.lerp(q, 40, 540), Mth.lerp(k, 3.0f, 6.4f), Mth.lerp(k, 0.3f, 4.8f));
                to = new Vec3(0, Mth.lerp(k, 1.0f, 1.7f), 0);
                fov = Mth.lerp(k, 62, 80);
            } else if (t < 0.84f) { // from the ground, looking up at all of it
                float k = ease(peak, 0.84f, t);
                off = spot(s.yaw, flip * Mth.lerp(k, -10, -22), Mth.lerp(k, 3.4f, 5.6f), Mth.lerp(k, 0.35f, 0.7f));
                to = new Vec3(0, Mth.lerp(k, 1.9f, 1.6f), 0);
                fov = Mth.lerp(k, 92, 76);
            } else { // and from behind, at whoever is about to find out
                float k = ease(0.84f, 1, t);
                off = spot(s.yaw, 180 - flip * Mth.lerp(k, 34, 18), Mth.lerp(k, 5.4f, 4.4f), Mth.lerp(k, 2.6f, 2.2f));
                to = new Vec3(0, 1.5, 0).add(spot(s.yaw, 0, 1.5, 0));
                fov = 72;
            }
        } else if (t >= 0.78f && ours(mc)) { // what it has done to the world: from the ground behind them, up at their new sky
            float k = ease(0.74f, 1, t);
            off = spot(s.yaw, 180 + Mth.lerp(k, 26, 14), Mth.lerp(k, 4.6f, 7.4f), Mth.lerp(k, 0.9f, 1.5f));
            to = new Vec3(0, Mth.lerp(k, 2.0f, 2.7f), 0).add(spot(s.yaw, 0, 1.5, 0));
            fov = Mth.lerp(k, 76, 88);
        } else if (t < 0.26f) {
            float k = ease(0, 0.26f, t);
            if (s.shots == 2) { // over the shoulder, at whatever is waiting
                off = spot(s.yaw, 180 - flip * Mth.lerp(k, 30, 22), Mth.lerp(k, 2.8f, 2.2f), Mth.lerp(k, 1.7f, 2.0f));
                to = new Vec3(0, 1.55, 0).add(spot(s.yaw, 0, 1.2, 0));
                fov = 60;
            } else if (s.shots == 3) { // the eyes
                off = spot(s.yaw, flip * Mth.lerp(k, 26, 12), Mth.lerp(k, 1.7f, 1.25f), 1.66f);
                to = new Vec3(0, 1.6, 0);
                fov = 46;
            } else if (s.shots == 1) { // from above
                off = spot(s.yaw, flip * Mth.lerp(k, 70, 40), Mth.lerp(k, 3.2f, 3.0f), Mth.lerp(k, 5.4f, 2.6f));
                to = new Vec3(0, 1.3, 0);
                fov = 60;
            } else { // close, from the front: the hand and the blade
                off = spot(s.yaw, flip * Mth.lerp(k, 46, 30), Mth.lerp(k, 2.7f, 2.0f), Mth.lerp(k, 0.75f, 1.25f));
                to = new Vec3(0, Mth.lerp(k, 1.15f, 1.5f), 0);
                fov = Mth.lerp(k, 58, 50);
            }
        } else if (t < peak) { // round them, rising, while it gathers
            float k = (t - 0.26f) / (peak - 0.26f);
            off = spot(s.yaw, flip * Mth.lerp(k, 118, s.shots == 3 ? 340 : 322), Mth.lerp(k, 5.2f, 7.4f), s.shots == 2 ? Mth.lerp(k, 3.4f, 1.0f) : Mth.lerp(k, 2.0f, 4.6f));
            to = new Vec3(0, Mth.lerp(k, 1.4f, 1.8f), 0);
            fov = Mth.lerp(k, 66, 74);
        } else if (t >= 0.83f && (grand || s.shots == 0)) { // from above, to see what it wrote on the ground
            float k = ease(0.80f, 1, t);
            off = spot(s.yaw, 180 + flip * Mth.lerp(k, 24, 0), Mth.lerp(k, 5.6f, 8.6f), Mth.lerp(k, 11.5f, 8.2f));
            to = new Vec3(0, 0.2, 0).add(spot(s.yaw, 180, 1.6, 0));
            fov = 70;
        } else {
            float k = ease(peak - 0.12f, 1, t);
            switch (s.shots) {
                case 1 -> { // still going round, with the copies
                    off = spot(s.yaw, flip * Mth.lerp(k, -40, 30), Mth.lerp(k, 3.4f, 5.6f), Mth.lerp(k, 0.9f, 2.0f));
                    to = new Vec3(0, 1.25, 0);
                    fov = Mth.lerp(k, 84, 70);
                }
                case 2 -> { // from the ground, up at it
                    off = spot(s.yaw, flip * Mth.lerp(k, -16, -26), Mth.lerp(k, 4.2f, 8.4f), Mth.lerp(k, 0.4f, 0.9f));
                    to = new Vec3(0, Mth.lerp(k, 3.4f, 2.7f), 0);
                    fov = Mth.lerp(k, 86, 76);
                }
                case 3 -> { // from the face round to what stands behind them
                    off = spot(s.yaw, flip * Mth.lerp(k, 20, 166), Mth.lerp(k, 2.8f, 4.6f), Mth.lerp(k, 1.2f, 2.0f));
                    to = new Vec3(0, 1.45, 0);
                    fov = Mth.lerp(k, 80, 66);
                }
                default -> { // low, in front, thrown back as it opens
                    off = spot(s.yaw, flip * Mth.lerp(k, -14, -24), Mth.lerp(k, 3.6f, 7.0f), Mth.lerp(k, 1.0f, 2.1f));
                    to = new Vec3(0, Mth.lerp(k, 1.35f, 1.15f), 0);
                    fov = Mth.lerp(k, 84, 70);
                }
            }
        }
        // never through a wall: it comes in as far as it must at once, and goes back out gently
        Vec3 aim = base.add(to), want = base.add(off), line = want.subtract(aim);
        double full = line.length();
        HitResult hit = mc.level.clip(new ClipContext(aim, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        float free = (float) (hit.getType() == HitResult.Type.MISS ? full : Math.max(0.9, hit.getLocation().distanceTo(aim) - 0.35));
        if ((s.boss() || s.shots == Scenes.FINISH || t >= 0.78f && ours(mc)) && reach < full && free >= full - 0.01) {
            reach = (float) full; // these cut from far to near
        }
        reach = free < reach ? free : Math.min(free, reach + 0.25f);
        Vec3 at = aim.add(line.scale(Math.min(full, reach) / full)), d = aim.subtract(at);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        // the game lowers its camera from their eyes to the marker's, half of what's left each tick; the marker makes up for it
        float over = tall * (ticks == 0 ? 1 : Mth.lerp(mc.getFrameTime(), (float) Math.pow(0.5, ticks - 1), (float) Math.pow(0.5, ticks)));
        at = at.subtract(0, over, 0);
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
        if (mine.shots == Scenes.CLASH) {
            if (ClashView.now() != null) {
                ClashView.write(g, g.guiWidth(), g.guiHeight());
            }
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight(), bar = Math.round(h * 0.115f * ease(0, 0.06f, mine.at()) * (1 - ease(0.96f, 1, mine.at())));
        float t = mine.at(), peak = Scenes.PEAK;
        Font f = mc.font;
        int rgb = mine.color;
        if (mine.shots == Scenes.FINISH) {
            float in = ease(0.04f, 0.16f, t), out = 1 - ease(0.88f, 0.98f, t), y = h - bar - 34;
            bar = Math.round(h * 0.10f * in * out);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            g.fillGradient(0, (int) y - 20, w, h - bar, 0, (int) (150 * in * out) << 24);
            Component c = brush(mine.name);
            float size = Math.min(2.4f, w * 0.7f / Math.max(1, f.width(c))) * (1.25f - 0.25f * in);
            line(g, f, c, w / 2f, y - size * 5, size, pale(rgb), in * out);
            if (!mine.meaning.isEmpty()) {
                line(g, f, Component.literal(mine.meaning), w / 2f, y + size * 6 + 3, 1, 0xFFFFFF, in * out * 0.85f);
            }
            return;
        }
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
        int cut = mine.phrase.lastIndexOf(", " + mine.name);
        String said = cut > 0 ? mine.phrase.substring(0, cut) + "..." : mine.phrase;
        if (t > 0.07f && t < peak - 0.03f) {
            int n = Mth.clamp((int) ((t - 0.07f) / 0.24f * said.length()), 0, said.length());
            line(g, f, Component.literal(said.substring(0, n)).withStyle(s -> s.withItalic(true)), w / 2f, h - bar - 26, 1.5f, 0xFFFFFF, 1 - ease(peak - 0.08f, peak - 0.03f, t));
        }
        // and what it's called
        if (t >= peak) {
            float in = ease(peak, peak + 0.07f, t), out = 1 - ease(0.93f, 0.98f, t), y = h * 0.70f;
            if (ours(mc) && !mine.boss()) { // the one word for it, as large as the picture
                String el = Domain.ELEMENTS[Math.max(0, Domain.world(ClientKin.of(mc.player.getUUID())))];
                float hit = ease(peak, peak + 0.05f, t), gone = 1 - ease(peak + 0.10f, peak + 0.17f, t);
                if (hit * gone > 0.01f) {
                    int big = Math.round(h * 0.86f * (1.5f - 0.5f * hit + 0.06f * (t - peak) * 10));
                    var at = Domain.picture("glyph_" + el);
                    mc.getTextureManager().getTexture(at).setFilter(true, true);
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                    com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                    for (int i = 0; i < 2; i++) {
                        int c = i == 0 ? 0x08060C : pale(rgb), o = i == 0 ? Math.max(1, h / 130) : 0;
                        g.setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, hit * gone * (i == 0 ? 0.7f : 0.95f));
                        g.blit(at, w / 2 - big / 2 + o, h / 2 - big / 2 + o, big, big, 0, 0, 1024, 1024, 1024, 1024);
                    }
                    g.setColor(1, 1, 1, 1);
                }
            }
            boolean own = !mine.boss();
            Component name = own ? brush(mine.name) : Component.literal(mine.name.toUpperCase(java.util.Locale.ROOT)).withStyle(s -> s.withBold(true));
            float size = Math.min(3.3f, w * 0.7f / Math.max(1, f.width(name))) * (1.35f - 0.35f * in);
            int shade = (int) (150 * in * out), top = (int) (y - size * 4 - 22);
            g.fillGradient(0, top, w, (int) y, 0, shade << 24);
            g.fill(0, (int) y, w, h - bar, shade << 24);
            int wide = (int) (w * 0.36f * ease(peak + 0.02f, peak + 0.14f, t));
            g.fillGradient(w / 2 - wide, (int) (y + size * 5.2f), w / 2 + wide, (int) (y + size * 5.2f) + 1, (int) (220 * out) << 24 | rgb, (int) (220 * out) << 24 | rgb);
            line(g, f, name, w / 2f, y - size * (own ? 6 : 4), size, pale(rgb), in * out);
            line(g, f, Component.literal(mine.meaning), w / 2f, y + size * 5.2f + 7, 1.6f, 0xFFFFFF, ease(peak + 0.06f, peak + 0.13f, t) * out);
            line(g, f, Component.literal(mine.tag), w / 2f, y - size * 4 - 14, 1, mine.tagColor, ease(peak + 0.1f, peak + 0.17f, t) * out);
        }
        if (bar > 14) {
            line(g, f, Component.translatable("scene.ssbleach.skip", mc.options.keyShift.getTranslatedKeyMessage()), w - 6 - f.width(Component.translatable("scene.ssbleach.skip", mc.options.keyShift.getTranslatedKeyMessage())) / 2f, h - bar / 2f - 4, 1, 0x8A8F9A, 0.9f);
        }
    }

    /** The English for a Japanese name, if it has any. */
    static String means(String key) {
        return net.minecraft.client.resources.language.I18n.exists(key + ".means") ? net.minecraft.client.resources.language.I18n.get(key + ".means") : "";
    }

    static Component brush(String s) {
        return Component.literal(s).withStyle(q -> q.withFont(com.ssbleach.SsBleach.id("brush")));
    }

    static int pale(int rgb) {
        return (rgb >> 16 & 255) / 2 + 127 << 16 | (rgb >> 8 & 255) / 2 + 127 << 8 | (rgb & 255) / 2 + 127;
    }

    static void line(GuiGraphics g, Font f, Component c, float x, float y, float size, int rgb, float a) {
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

    static {
        Stance.early();
    }

    public static final IClientItemExtensions HOLD = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity who, InteractionHand hand, ItemStack s) {
            return hand != InteractionHand.MAIN_HAND ? null : SEEN.containsKey(who.getId()) ? RAISED : Stance.pose(who, s);
        }

        @Override
        public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.player.LocalPlayer who, HumanoidArm arm, ItemStack s, float partial, float equip, float swing) {
            return Stance.own(pose, who, arm, s, equip, swing);
        }
    };
}
