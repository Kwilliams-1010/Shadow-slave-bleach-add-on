package com.ssbleach.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kindred;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.joml.Matrix4f;

/**
 * The world round somebody in Bankai: another sky, another ground, and something drifting in the air. It's only what people nearby see; not one block changes.
 * The pictures come from tools/domain.py.
 */
final class Domain {
    static final String[] ELEMENTS = {"flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone",
            "ichigo", "byakuya", "hitsugaya", "yamamoto", "aizen", "lamplighter", "gravekeeper", "kite_runner", "bell_ringer", "thornwright", "wirewalker", "tidewright", "weighmaster", "wordless", "impaler", "swordstorm", "hydra", "puppeteer", "bone_colossus", "night_terror",
            "chainwarden", "harvester", "winterkill", "leviathan", "faultwalker", "faceless",
            "vasto_lorde", "hell", "segunda", "saigo", "hakuyoku", "gattai", "cho"}; // eight elements, and then an Aspect each
    /** How far the ground reaches, how near you have to be for all of it, and where it's gone. */
    private static final int REACH = 24;

    private static int reach() {
        return Quality.of(14, 19, REACH);
    }

    private static final double NEAR = 26, GONE = 60;
    private static final float DOME = 100;
    /** What the sky does to the light on the land: it's multiplied by this. */
    private static final float[][] TINT = {{0.80f, 0.46f, 0.36f}, {0.86f, 0.97f, 1.0f}, {0.46f, 0.47f, 0.64f}, {0.94f, 1.0f, 0.94f}, {0.34f, 0.29f, 0.50f}, {0.42f, 0.50f, 0.80f}, {0.86f, 0.46f, 0.52f}, {0.98f, 0.84f, 0.62f}, {0.54f, 0.36f, 0.44f}, {0.98f, 0.85f, 0.90f}, {0.42f, 0.66f, 0.76f}, {0.74f, 0.66f, 0.62f}, {0.92f, 0.87f, 1.0f}, {0.56f, 0.48f, 0.66f}, {0.56f, 0.64f, 0.38f}, {0.62f, 0.34f, 0.36f}, {0.52f, 0.72f, 0.82f}, {0.62f, 0.30f, 0.36f}, {0.46f, 0.47f, 0.47f}, {0.42f, 0.66f, 0.84f}, {0.44f, 0.40f, 0.66f}, {0.62f, 0.36f, 0.62f},
            {0.68f, 0.44f, 0.38f}, {0.84f, 0.92f, 1.0f}, {0.46f, 0.70f, 0.58f}, {0.86f, 0.62f, 0.58f}, {0.86f, 0.72f, 0.58f}, {0.32f, 0.32f, 0.52f},
            {0.72f, 0.46f, 0.38f}, {0.80f, 0.74f, 0.60f}, {0.86f, 0.95f, 1.0f}, {0.34f, 0.60f, 0.68f}, {0.76f, 0.60f, 0.48f}, {0.78f, 0.64f, 0.62f},
            {0.50f, 0.74f, 0.64f}, {0.82f, 0.46f, 0.36f}, {0.42f, 0.50f, 0.86f}, {0.62f, 0.68f, 0.80f}, {1.0f, 0.96f, 0.84f}, {0.72f, 0.60f, 0.56f}, {0.80f, 0.60f, 0.86f}};
    /** The far edge of it. */
    private static final int[] FOG = {0xC8501C, 0xE2F0FA, 0x5C5A7C, 0xE6EED4, 0x1C1236, 0x46609E, 0xE4707A, 0xE8C78A, 0x2C1424, 0xE6C6C6, 0xB4D6DA, 0x9C7E6C, 0xF0EAFC, 0x3A2440, 0x7C8432, 0x7A1A22, 0x8CC4CC, 0x74101E, 0x34322C, 0x3C84A0, 0x2A1C50, 0x7E1C5C,
            0x9A4634, 0xCCDAEC, 0x3E8464, 0x5A2A30, 0xDCB088, 0x20203E,
            0x8A3418, 0xB08A4C, 0xD8ECF6, 0x0E4454, 0x9A6A44, 0x6A3440,
            0x8CB09C, 0x8C2C14, 0x3458C0, 0xA8B4C4, 0xFFF0CC, 0x7A5A50, 0xB870C0};
    private static final float[] BRIGHT = {0.95f, 1, 0.9f, 1, 1, 0.95f, 0.92f, 0.95f, 0.95f, 0.92f, 0.95f, 0.9f, 0.92f, 1, 0.92f, 0.95f, 0.9f, 0.95f, 0.95f, 0.95f, 0.94f, 0.95f,
            0.95f, 0.95f, 0.95f, 0.92f, 0.94f, 1, 0.95f, 0.95f, 0.95f, 0.95f, 0.95f, 0.95f, 0.92f, 1, 1, 0.95f, 0.88f, 0.95f, 0.95f};

    /** How fast what's over the sky goes round. */
    private static final float[] ROUND = {0.018f, 0.010f, 0, 0.11f, 0.012f, 0.016f, 0.07f, 0.03f, 0.012f, 0.02f, 0.010f, 0.05f, 0.06f, 0.015f, 0.03f, 0, 0, 0, 0.30f, 0.05f, 0, 0, 0.03f, 0, 0.03f, 0.01f, 0.03f, 0, 0, 0.02f, 0.012f, 0.015f, 0.02f, 0, 0.010f, 0, 0.020f, 0.012f, 0.03f, 0.02f, 0.02f};

    private static final class State {
        int element;
        float is, was, share;
        /** Which way they were facing when it opened: that's where the sky's own light stands. */
        float yaw;
        long since;
        Vec3 mid, mid0;
        final Map<Long, Float> land = new HashMap<>();
        long looked = -100;
    }

    private static final Map<UUID, State> OPEN = new HashMap<>();
    private static ForgeConfigSpec.BooleanValue on;
    private static float flash, flash0, turn;
    private static int next = 40;

    private Domain() {
    }

    static void listen() {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        on = b.comment("Whether the sky and the ground change around somebody in Bankai").define("bankaiWorld", true);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, b.build());
        MinecraftForge.EVENT_BUS.addListener(Domain::tick);
        MinecraftForge.EVENT_BUS.addListener(Domain::draw);
        MinecraftForge.EVENT_BUS.addListener(Domain::fog);
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(Commands.literal("bankaiworld")
                .then(Commands.literal("on").executes(c -> set(c.getSource(), true))).then(Commands.literal("off").executes(c -> set(c.getSource(), false)))));
    }

    private static int set(net.minecraft.commands.CommandSourceStack s, boolean yes) {
        on.set(yes);
        on.save();
        s.sendSystemMessage(Component.translatable(yes ? "domain.ssbleach.on" : "domain.ssbleach.off"));
        return 1;
    }

    /** Which of {@link #ELEMENTS} somebody who looks like this has round them, or -1. An Aspect's comes before a sword's. */
    static int world(int[] k) {
        return Kindred.world(k[1]) > 0 ? Math.min(ELEMENTS.length - 1, 7 + Kindred.world(k[1])) : (k[1] & (Kindred.BANKAI | Kindred.ACE)) != 0 ? Math.floorMod(k[2], 8) : -1;
    }

    private static boolean in(State s, int... these) {
        for (int i : these) {
            if (s.element == i) {
                return true;
            }
        }
        return false;
    }

    static ResourceLocation picture(String name) {
        return Fine.picture(SsBleach.id("textures/domain/" + name + ".png"));
    }

    /** They're large, and read off to one side: ask before they're needed. */
    static void ready(int element) {
        Shed.ready(ELEMENTS[element]); // the body first: it's looked at first
        for (String n : new String[] {"sky_", "over_", "ground_", "lines_", "mote_", "glyph_"}) {
            picture(n + ELEMENTS[element]);
        }
        Fine.skin(SsBleach.id("textures/entity/garb_" + ELEMENTS[element] + ".png"));
    }

    /** Is there any sky to change? */
    private static boolean sky(Level w) {
        String at = w.dimension().location().toString();
        return !at.equals("ssbleach:menos_forest") && !at.equals("ssbleach:the_plummet") && !at.equals("ssbleach:the_seam") && !at.equals("ssbleach:crowded_hall");
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Which one somebody has, from whoever ought to know. */
    static void known(UUID who, int element) {
        State s = OPEN.get(who);
        if (s != null && s.element != element) {
            s.element = element;
            ready(element);
        }
    }

    /** For somebody who isn't a player, while they push against one. */
    static void lend(UUID who, int element, Vec3 at, float yaw, Vec3 eye) {
        State s = OPEN.get(who);
        if (s == null) {
            s = new State();
            s.yaw = yaw;
            s.since = Minecraft.getInstance().level.getGameTime();
            s.element = element;
            s.mid = s.mid0 = at;
            ready(element);
            OPEN.put(who, s);
        }
        s.share = 1 - ease((float) ((at.distanceTo(eye) - NEAR) / (GONE - NEAR)));
        s.is = Mth.clamp(s.is + 0.125f, 0, 1);
    }

    /** The one there's most of, or null. While two of them push against each other, it's whoever's side we're on. */
    private static State most() {
        State here = OPEN.get(ClashView.here(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()));
        if (here != null && here.is * here.share > 0.001f) {
            return here;
        }
        return OPEN.values().stream().filter(s -> s.is * s.share > 0.001f).max(Comparator.comparingDouble(s -> s.is * s.share)).orElse(null);
    }

    /** From 0 to 1: how much of the sky is somebody's. */
    static float strength() {
        State s = most();
        return s == null ? 0 : s.is * s.share;
    }

    // ---- who, and how far along

    private static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            OPEN.clear();
            return;
        }
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (State s : OPEN.values()) {
            s.was = s.is;
            s.mid0 = s.mid;
        }
        for (Player p : mc.level.players()) {
            int[] k = ClientKin.of(p.getUUID());
            boolean open = (world(k) >= 0 || ClashView.holds(p.getUUID())) && p.isAlive() && on.get();
            State s = OPEN.get(p.getUUID());
            if (!open && s == null || open && s == null && p.distanceToSqr(eye) > GONE * GONE) {
                continue;
            }
            if (s == null) {
                s = new State();
                s.yaw = p.getYRot();
                s.since = mc.level.getGameTime();
                s.mid = s.mid0 = p.position();
                s.element = Math.max(0, world(k));
                ready(s.element);
                OPEN.put(p.getUUID(), s);
                if (p.distanceToSqr(eye) < 40 * 40) {
                    Flourish.shake(1.6f);
                }
            }
            if (open) {
                if (world(k) >= 0 && s.element != world(k)) { // one thing over another
                    s.element = world(k);
                    ready(s.element);
                }
                Vec3 to = p.position();
                s.mid = to.distanceToSqr(s.mid) > 30 * 30 ? to : s.mid.add(to.subtract(s.mid).scale(0.12));
                s.share = 1 - ease((float) ((p.position().distanceTo(eye) - NEAR) / (GONE - NEAR)));
            }
            s.is = Mth.clamp(s.is + (open ? 0.09f : -0.035f), 0, 1);
        }
        OPEN.entrySet().removeIf(q -> {
            State s = q.getValue();
            if (mc.level.getPlayerByUUID(q.getKey()) == null && !ClashView.holds(q.getKey())) { // they've gone somewhere else
                s.is = Math.max(0, s.is - 0.05f);
            }
            return s.is <= 0 && s.was <= 0;
        });
        ClashView.lend(mc.level, eye);
        for (State s : OPEN.values()) {
            if (mc.level.getGameTime() - s.looked >= Quality.of(20, 12, 8) && s.share > 0) {
                s.looked = mc.level.getGameTime();
                look(mc.level, s);
            }
        }
        // the storm has weather of its own
        flash0 = flash;
        flash = Math.max(0, flash - 0.13f);
        State s = most();
        if (s != null && s.element == 2 && s.is > 0.6f && --next <= 0) {
            var r = mc.level.random;
            next = r.nextInt(4) == 0 ? 5 : 26 + r.nextInt(70);
            flash = 0.75f + 0.25f * r.nextFloat();
            turn = r.nextFloat() * 360;
            if (sky(mc.level)) {
                mc.level.playLocalSound(eye.x, eye.y + 20, eye.z, com.ssbleach.fx.Sounds.STORM.get(), SoundSource.WEATHER, 0.35f, 0.45f + 0.2f * r.nextFloat(), false);
            }
        }
    }

    /** Where the top of the ground is, round about them. */
    private static void look(Level w, State s) {
        s.land.clear();
        int cx = Mth.floor(s.mid.x), cy = Mth.floor(s.mid.y + 0.5), cz = Mth.floor(s.mid.z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -reach(); x <= reach(); x++) {
            for (int z = -reach(); z <= reach(); z++) {
                if (x * x + z * z > reach() * reach()) {
                    continue;
                }
                for (int y = 4; y >= -7; y--) {
                    p.set(cx + x, cy + y, cz + z);
                    var b = w.getBlockState(p);
                    if (b.isAir()) {
                        continue;
                    }
                    var shape = b.getCollisionShape(w, p);
                    float top = !b.getFluidState().isEmpty() && shape.isEmpty() ? b.getFluidState().getHeight(w, p)
                            : !shape.isEmpty() && shape.min(net.minecraft.core.Direction.Axis.X) <= 0.01 && shape.max(net.minecraft.core.Direction.Axis.X) >= 0.99 && shape.min(net.minecraft.core.Direction.Axis.Z) <= 0.01 && shape.max(net.minecraft.core.Direction.Axis.Z) >= 0.99 ? (float) shape.max(net.minecraft.core.Direction.Axis.Y) : -1;
                    if (top < 0) {
                        continue;
                    }
                    if (y < 4) { // or it's the inside of a hill
                        s.land.put(BlockPos.asLong(p.getX(), 0, p.getZ()), p.getY() + top);
                    }
                    break;
                }
            }
        }
    }

    // ---- drawing

    private static void draw(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = e.getPartialTick();
        var stage = e.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            State s = most();
            float dim = SceneView.gathering();
            if (s != null || dim > 0) {
                float k = s == null ? 0 : Mth.lerp(partial, s.was, s.is) * s.share * (sky(mc.level) ? 1 : 0.5f);
                float[] t = s == null ? TINT[0] : TINT[s.element];
                float f = s != null && s.element == 2 ? 0.5f * light(partial) : 0, d = 1 - 0.6f * dim * (1 - k);
                shade(Mth.lerp(k, 1, Math.min(1, t[0] + f)) * d, Mth.lerp(k, 1, Math.min(1, t[1] + f)) * d, Mth.lerp(k, 1, Math.min(1, t[2] + f)) * d);
            }
        }
        if (OPEN.isEmpty()) {
            return;
        }
        List<State> all = new ArrayList<>(OPEN.values());
        all.sort(Comparator.comparingDouble(s -> s.is * s.share));
        Vec3 eye = e.getCamera().getPosition();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY && sky(mc.level)) {
            for (State s : all) {
                line = ClashView.line(id(s), eye, partial);
                heaven(s, e.getPoseStack(), Mth.lerp(partial, s.was, s.is) * s.share, mc.level.getGameTime() - s.since + partial, partial);
            }
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            for (State s : all) {
                if (s.share > 0.02f) {
                    line = ClashView.line(id(s), eye, partial);
                    ground(s, e.getPoseStack(), eye, partial, mc.level.getGameTime() - s.since + partial);
                }
            }
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            for (State s : all) {
                if (s.share > 0.02f) {
                    line = ClashView.line(id(s), eye, partial);
                    motes(s, e.getPoseStack(), e, eye, partial, mc.level.getGameTime() - s.since + partial);
                }
            }
        }
    }

    private static UUID id(State s) {
        for (var q : OPEN.entrySet()) {
            if (q.getValue() == s) {
                return q.getKey();
            }
        }
        return null;
    }

    /** Where their part of it ends, seen from the camera: a direction, and how far along it. Null if all of it's theirs. */
    private static float[] line;

    /** How far off the sky is taken to be, for where the line falls on it; and how far round it has been turned. */
    private static final float SKY = 24;
    private static float turned;

    /** How much of a place is theirs. @param soft over how many blocks it changes */
    private static float theirs(double x, double z, float soft) {
        return line == null ? 1 : Mth.clamp((float) (line[2] - x * line[0] - z * line[1]) / soft + 0.5f, 0, 1);
    }

    private static float light(float partial) {
        return Mth.lerp(partial, flash0, flash) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
    }

    /** Darkens or colours everything solid that's been drawn so far, and leaves the sky alone: only what is nearer than the far end of the world. */
    private static void shade(float r, float g, float b) {
        if (Fine.packed() || r > 0.995f && g > 0.995f && b > 0.995f) {
            return;
        }
        var m = new Matrix4f(RenderSystem.getProjectionMatrix());
        var v = RenderSystem.getModelViewStack();
        v.pushPose();
        v.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(516); // passes where something is in front of it
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        BufferBuilder o = Tesselator.getInstance().getBuilder();
        o.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float z = 0.99999f;
        o.vertex(-1, -1, z).color(r, g, b, 1).endVertex();
        o.vertex(1, -1, z).color(r, g, b, 1).endVertex();
        o.vertex(1, 1, z).color(r, g, b, 1).endVertex();
        o.vertex(-1, 1, z).color(r, g, b, 1).endVertex();
        BufferUploader.drawWithShader(o.end());
        v.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(m, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        done();
    }

    private static void begin(ResourceLocation at, boolean adds) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, at);
        Minecraft.getInstance().getTextureManager().getTexture(at).setFilter(true, true);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        if (adds) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
    }

    private static void done() {
        RenderSystem.depthFunc(515);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disablePolygonOffset();
        RenderSystem.polygonOffset(0, 0);
    }

    private static void heaven(State s, PoseStack pose, float a, float age, float partial) {
        if (a <= 0.003f) {
            return;
        }
        FogRenderer.setupNoFog();
        String el = ELEMENTS[s.element];
        float f = s.element == 2 ? light(partial) : 0, b = s.element == 2 ? 0.88f + 0.12f * f : 1;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        begin(picture("sky_" + el), false);
        turned = -s.yaw * Mth.DEG_TO_RAD;
        dome(pose, b, b, b, a);
        pose.popPose();
        if (f > 0.02f) { // the whole sky, for a moment
            begin(picture("sky_" + el), true);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-s.yaw));
            dome(pose, 1, 1, 1, 0.8f * a * f);
            pose.popPose();
        }
        // and what moves across it
        float round = s.element == 2 ? turn : ROUND[s.element] * age - s.yaw + (in(s, 15, 23, 27) ? (s.element == 15 ? 7 : 3) * Mth.sin(age * 0.055f) : 0); // whatever hangs there swings
        float show = s.element == 2 ? (f > 0.35f ? 1 : f * 2.2f) : s.element == 1 ? 0.75f + 0.25f * Mth.sin(age * 0.03f) : s.element == 16 ? 0.5f + 0.5f * Mth.sin(age * 0.157f) : s.element == 17 ? 0.75f + 0.25f * Mth.sin(age * 0.05f) : s.element == 20 ? 0.6f + 0.4f * Mth.sin(age * 0.12f) : 1;
        if (show > 0.01f && !Quality.low()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(round));
            turned = round * Mth.DEG_TO_RAD;
            begin(picture("over_" + el), in(s, 1, 2, 16, 17, 18, 20));
            dome(pose, 1, 1, 1, a * show);
            pose.popPose();
        }
        if (s.element == STARS) {
            meteors(s, pose, a, age);
        }
        done();
    }

    /** The one with falling stars in it. */
    private static final int STARS = 13;

    /** Stars that come down across the sky, each in its own time, out of one place high up in front. */
    private static void meteors(State s, PoseStack pose, float a, float age) {
        begin(picture("meteor"), true);
        BufferBuilder o = Tesselator.getInstance().getBuilder();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        Matrix4f m = pose.last().pose();
        o.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Vec3 from = way(0, 74);
        for (int i = 0; i < 26; i++) {
            boolean big = i % 9 == 0;
            float wait = (big ? 90 : 34) + 40 * hash(i, 11), took = big ? 34 : 13 + 9 * hash(i, 12), run = age + wait * hash(i, 13);
            int turn = (int) (run / wait);
            float t = (run - turn * wait) / took;
            if (t >= 1) {
                continue;
            }
            int n = i * 31 + turn * 17;
            Vec3 to = way((hash(n, 14) * 2 - 1) * (big ? 60 : 150), big ? 3 : -4 + 26 * hash(n, 15));
            float head = 0.12f + 0.88f * t, tail = Math.max(0.05f, head - (big ? 0.42f : 0.30f) * Math.min(1, t * 3)), wide = big ? 2.6f : 0.7f + 0.7f * hash(n, 16);
            Vec3 p = from.lerp(to, head).normalize().scale(DOME * 0.97), q = from.lerp(to, tail).normalize().scale(DOME * 0.97), side = p.subtract(q).cross(p).normalize().scale(wide);
            float k = line == null ? Mth.clamp(a * Math.min(1, t * 6) * Math.min(1, (1 - t) * 5), 0, 1) : 0;
            Vec3[] at = {q.subtract(side), q.add(side), p.add(side), p.subtract(side)};
            for (int c = 0; c < 4; c++) {
                o.vertex(m, (float) at[c].x, (float) at[c].y, (float) at[c].z).uv(c < 2 ? 0 : 1, c == 0 || c == 3 ? 0 : 1).color(1, 1, 1, k).endVertex();
            }
        }
        BufferUploader.drawWithShader(o.end());
        pose.popPose();
    }

    private static Vec3 way(float az, float el) {
        return Vec3.directionFromRotation(-el, -az);
    }

    /** The inside of a ball. The picture runs once round, and from straight up to 20 degrees under the horizon. */
    private static void dome(PoseStack pose, float r, float g, float b, float a) {
        BufferBuilder o = Tesselator.getInstance().getBuilder();
        Matrix4f m = pose.last().pose();
        o.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int sides = line == null ? 64 : 160, rows = line == null ? 28 : 56;
        for (int j = 0; j < rows; j++) {
            float e0 = j == rows - 1 ? -20 : 90 - 110f * j / (rows - 1), e1 = j == rows - 1 ? -90 : 90 - 110f * (j + 1) / (rows - 1);
            for (int i = 0; i < sides; i++) {
                spot(o, m, i, sides, e0, r, g, b, a);
                spot(o, m, i, sides, e1, r, g, b, a);
                spot(o, m, i + 1, sides, e1, r, g, b, a);
                spot(o, m, i + 1, sides, e0, r, g, b, a);
            }
        }
        BufferUploader.drawWithShader(o.end());
    }

    private static void spot(BufferBuilder o, Matrix4f m, int i, int sides, float up, float r, float g, float b, float a) {
        float az = Mth.TWO_PI * i / sides, el = up * Mth.DEG_TO_RAD;
        if (line != null) { // the dome's turned: so is the line across it
            float x = Mth.cos(el) * Mth.sin(az), z = Mth.cos(el) * Mth.cos(az), c = Mth.cos(turned), n = Mth.sin(turned);
            a *= theirs((x * c + z * n) * SKY, (z * c - x * n) * SKY, 1.1f);
        }
        o.vertex(m, Mth.cos(el) * Mth.sin(az) * DOME, Mth.sin(el) * DOME, Mth.cos(el) * Mth.cos(az) * DOME).uv(i / (float) sides, Mth.clamp((90 - up) / 110, 0.001f, 0.998f)).color(r, g, b, a).endVertex();
    }

    // ---- the ground

    private static float far(State s, float age, float partial) {
        float out = Mth.clamp(age / 16, 0, 1), k = Mth.lerp(partial, s.was, s.is);
        return (reach() - 1.5f) * (1 - (1 - out) * (1 - out)) * (0.55f + 0.45f * k);
    }

    private static float odd(int x, int z) {
        long h = x * 73428767L ^ z * 912931L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 1023) / 1023f;
    }

    private static void ground(State s, PoseStack pose, Vec3 eye, float partial, float age) {
        if (s.land.isEmpty()) {
            return;
        }
        String el = ELEMENTS[s.element];
        Vec3 mid = s.mid0.lerp(s.mid, partial);
        float r = far(s, age, partial), k = ease(Mth.lerp(partial, s.was, s.is)) * s.share, b = BRIGHT[s.element];
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();
        RenderSystem.enableDepthTest();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -4);
        for (int layer = 0; layer < 2; layer++) {
            begin(picture((layer == 0 ? "ground_" : "lines_") + el), layer == 1);
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1 - layer, -4 - 4 * layer);
            BufferBuilder o = Tesselator.getInstance().getBuilder();
            o.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float throb = layer == 0 ? 1 : 0.8f + 0.2f * Mth.sin(age * 0.09f) + 1.2f * Math.max(0, 1 - age / 14) + (s.element == 2 ? light(partial) : 0);
            for (var q : s.land.entrySet()) {
                int x = BlockPos.getX(q.getKey()), z = BlockPos.getZ(q.getKey());
                float y = q.getValue() + 0.008f + 0.004f * layer;
                float u = Math.floorMod(x, 8) / 8f, v = Math.floorMod(z, 8) / 8f;
                for (int c = 0; c < 4; c++) {
                    int dx = c == 2 || c == 3 ? 1 : 0, dz = c == 1 || c == 2 ? 1 : 0;
                    float d = (float) Math.hypot(x + dx - mid.x, z + dz - mid.z), a = k * ease((r - d - 1.6f * odd(x + dx, z + dz)) / 3.2f);
                    a *= theirs(x + dx - eye.x, z + dz - eye.z, 1.4f);
                    float hot = layer == 1 ? Math.min(1, throb + 1.6f * (float) Math.exp(-Math.pow((d - r) / 1.6, 2)) * Math.max(0, 1 - age / 30)) : 1;
                    o.vertex(m, x + dx, y, z + dz).uv(u + dx / 8f, v + dz / 8f).color(b, b, b, Mth.clamp(a * hot, 0, 1)).endVertex();
                }
            }
            BufferUploader.drawWithShader(o.end());
        }
        pose.popPose();
        done();
    }

    // ---- what drifts

    /** How many, how big, how fast across, how fast up, how much they turn. */
    private static final float[][] AIR = {{90, 0.10f, 0.012f, 0.055f, 2}, {110, 0.10f, 0.014f, -0.035f, 2.5f}, {34, 0.26f, 0.0f, 0.02f, 0}, {70, 0.17f, 0.16f, 0.008f, 9}, {80, 0.15f, 0.004f, 0.010f, 0}, {46, 0.13f, 0.006f, 0.018f, 1}, {120, 0.12f, 0.035f, -0.030f, 6}, {46, 0.15f, 0.004f, 0.028f, 2}, {60, 0.13f, 0.006f, 0.07f, 1}, {38, 0.20f, 0.030f, -0.016f, 3}, {130, 0.07f, 0.010f, -0.022f, 0}, {110, 0.09f, 0.020f, -0.030f, 4}, {46, 0.15f, 0.004f, 0.014f, 3}, {80, 0.10f, 0.022f, -0.05f, 1}, {110, 0.075f, 0.030f, 0.006f, 14}, {40, 0.13f, 0.004f, -0.075f, 1}, {34, 0.24f, 0.012f, 0.030f, 0.6f}, {46, 0.20f, 0.006f, -0.014f, 1.5f}, {60, 0.14f, 0.0f, 0.012f, 0}, {80, 0.11f, 0.006f, 0.045f, 0}, {80, 0.13f, 0.030f, 0.030f, 5}, {40, 0.20f, 0.006f, 0.016f, 2},
            {44, 0.13f, 0.004f, 0.060f, 0.5f}, {46, 0.20f, 0.003f, -0.110f, 0}, {70, 0.10f, 0.006f, -0.060f, 0}, {26, 0.26f, 0.006f, -0.014f, 0.8f}, {60, 0.13f, 0.030f, 0.016f, 5}, {36, 0.17f, 0.006f, 0.010f, 0.5f},
            {70, 0.12f, 0.010f, 0.050f, 2}, {90, 0.10f, 0.026f, 0.014f, 3}, {120, 0.11f, 0.014f, -0.020f, 2}, {70, 0.14f, 0.008f, 0.045f, 0.5f}, {60, 0.17f, 0.006f, 0.034f, 2}, {34, 0.24f, 0.012f, -0.012f, 0.8f},
            {60, 0.12f, 0.004f, 0.050f, 1.5f}, {110, 0.09f, 0.010f, 0.060f, 1}, {46, 0.18f, 0.016f, -0.022f, 1.2f},
            {54, 0.15f, 0.030f, -0.030f, 1.0f}, {60, 0.20f, 0.012f, -0.026f, 1.2f}, {46, 0.13f, 0.004f, 0.034f, 0.8f}, {48, 0.22f, 0.034f, 0.010f, 0.4f}};

    static { // one line each, for every world there is
        int n = ELEMENTS.length;
        if (TINT.length != n || FOG.length != n || BRIGHT.length != n || ROUND.length != n || AIR.length != n || n != 8 + com.ssbleach.zanpakuto.Scenes.WORLDS.length) {
            throw new IllegalStateException("A world's missing something: " + n + " " + TINT.length + " " + FOG.length + " " + BRIGHT.length + " " + ROUND.length + " " + AIR.length);
        }
    }

    private static float hash(int i, int n) {
        float f = Mth.sin(i * 12.9898f + n * 78.233f) * 43758.547f;
        return f - Mth.floor(f);
    }

    private static void motes(State s, PoseStack pose, RenderLevelStageEvent e, Vec3 eye, float partial, float age) {
        float[] air = AIR[s.element];
        float k = ease(Mth.lerp(partial, s.was, s.is)) * s.share, w = 15, h = 10;
        Vec3 mid = s.mid0.lerp(s.mid, partial);
        var left = e.getCamera().getLeftVector();
        var up = e.getCamera().getUpVector();
        pose.pushPose();
        Matrix4f m = pose.last().pose();
        begin(picture("mote_" + ELEMENTS[s.element]), in(s, 0, 2, 4, 8, 13, 16, 18));
        RenderSystem.enableDepthTest();
        BufferBuilder o = Tesselator.getInstance().getBuilder();
        o.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < air[0] * Quality.of(30, 65, 100) / 100; i++) {
            float own = 0.6f + 0.8f * hash(i, 3), a0 = hash(i, 4) * 6.283f, t = age * own;
            double x = hash(i, 0) * 2 * w + t * air[2] + 0.5 * Mth.sin(t * 0.045f + a0), z = hash(i, 1) * 2 * w + t * air[2] * 0.45 + 0.5 * Mth.cos(t * 0.038f + a0), y = hash(i, 2) * h + t * air[3];
            x = mid.x - w + Mth.positiveModulo(x - mid.x, 2 * w);
            z = mid.z - w + Mth.positiveModulo(z - mid.z, 2 * w);
            double q = Mth.positiveModulo(y, h);
            y = mid.y - 0.6 + q;
            float d = (float) Math.hypot(x - mid.x, z - mid.z), a = k * ease((w - d) / 4) * ease((float) q / 1.2f) * ease((float) (h - q) / 2.5f);
            double near = Math.sqrt(eye.distanceToSqr(x, y, z));
            a *= ease((float) (near - 0.9) / 1.6f) * theirs(x - eye.x, z - eye.z, 1);
            if (s.element == 2) { // here, and then not
                a *= hash(i, (int) (age / 5) + i) > 0.72f ? 1 : 0;
            } else if (in(s, 4, 5, 13, 16, 18)) {
                a *= 0.55f + 0.45f * Mth.sin(age * 0.11f * own + a0);
            }
            if (a < 0.01f) {
                continue;
            }
            float size = air[1] * (0.55f + 0.9f * hash(i, 5)) * (s.element == 7 && i % 9 == 0 ? 2.6f : 1), roll = a0 + age * air[4] * 0.01f * own * (i % 2 == 0 ? 1 : -1), flat = in(s, 3, 6, 9, 11, 12, 15, 17, 20) ? 0.35f + 0.65f * Math.abs(Mth.cos(age * 0.06f * own + a0)) : 1;
            float cx = (float) (x - eye.x), cy = (float) (y - eye.y), cz = (float) (z - eye.z), cos = Mth.cos(roll) * size, sin = Mth.sin(roll) * size;
            for (int c = 0; c < 4; c++) {
                float p = c == 1 || c == 2 ? 1 : -1, r = c >= 2 ? 1 : -1, r2 = r * flat, l = p * cos - r2 * sin, n = p * sin + r2 * cos;
                o.vertex(m, cx + left.x() * l + up.x() * n, cy + left.y() * l + up.y() * n, cz + left.z() * l + up.z() * n).uv(p / 2 + 0.5f, r / 2 + 0.5f).color(1, 1, 1, Mth.clamp(a, 0, 1)).endVertex();
            }
        }
        BufferUploader.drawWithShader(o.end());
        pose.popPose();
        done();
    }

    private static void fog(ViewportEvent.ComputeFogColor e) {
        State s = most();
        Minecraft mc = Minecraft.getInstance();
        if (s == null || mc.level == null || !sky(mc.level) || e.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) {
            return;
        }
        float k = ease(Mth.lerp((float) e.getPartialTick(), s.was, s.is)) * s.share;
        int c = FOG[s.element];
        e.setRed(Mth.lerp(k, e.getRed(), (c >> 16 & 255) / 255f));
        e.setGreen(Mth.lerp(k, e.getGreen(), (c >> 8 & 255) / 255f));
        e.setBlue(Mth.lerp(k, e.getBlue(), (c & 255) / 255f));
    }
}
