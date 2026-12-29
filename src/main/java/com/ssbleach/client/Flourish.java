package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import org.joml.Quaternionf;

/** The light round a move: seals, shock rings, bursts, trails, broken ground, and the jolt you feel standing near it. Pictures by tools/fx.py. */
final class Flourish {
    private Flourish() {
    }

    private static final String[] SIGNS = {"flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone"};

    static String seal(int element) {
        return "fx/seal_" + (element >= 0 && element < SIGNS.length ? SIGNS[element] : "plain");
    }

    private static float out(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // ---- shapes

    private static VertexConsumer pen(MultiBufferSource b, String picture, Fine.Mode mode) {
        return b.getBuffer(Fine.of(Fine.at(picture), mode));
    }

    private static void corner(PoseStack pose, VertexConsumer out, float x, float y, float z, float u, float v, int rgb, float a) {
        out.vertex(pose.last().pose(), x, y, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255)).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    /** Lying on the ground, r blocks from the middle to the rim. */
    static void ground(PoseStack pose, MultiBufferSource b, String picture, Fine.Mode mode, float r, float y, float turn, int rgb, float a) {
        if (a <= 0.01f || r <= 0) {
            return;
        }
        VertexConsumer out = pen(b, picture, mode);
        float c = Mth.cos(turn) * r, s = Mth.sin(turn) * r;
        corner(pose, out, -c - s, y, -c + s, 0, 0, rgb, a);
        corner(pose, out, -c + s, y, c + s, 0, 1, rgb, a);
        corner(pose, out, c + s, y, c - s, 1, 1, rgb, a);
        corner(pose, out, c - s, y, -c - s, 1, 0, rgb, a);
    }

    /** Always turned to face you. */
    static void facing(PoseStack pose, MultiBufferSource b, String picture, float x, float y, float z, float r, float roll, int rgb, float a) {
        if (a <= 0.01f || r <= 0) {
            return;
        }
        pose.pushPose();
        pose.translate(x, y, z);
        undo(pose);
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        pose.mulPose(Axis.ZP.rotation(roll));
        VertexConsumer out = pen(b, picture, Fine.Mode.LIGHT);
        corner(pose, out, -r, -r, 0, 0, 1, rgb, a);
        corner(pose, out, r, -r, 0, 1, 1, rgb, a);
        corner(pose, out, r, r, 0, 1, 0, rgb, a);
        corner(pose, out, -r, r, 0, 0, 0, rgb, a);
        pose.popPose();
    }

    /** Takes back every turn made so far, but not where it is or how big. */
    private static void undo(PoseStack pose) {
        pose.mulPose(pose.last().pose().getUnnormalizedRotation(new Quaternionf()).conjugate());
    }

    /** A pillar of light, w to each side and h tall, turned about its own length to face you. */
    static void shaft(PoseStack pose, MultiBufferSource b, String picture, float w, float h, int rgb, float a) {
        if (a <= 0.01f) {
            return;
        }
        pose.pushPose();
        undo(pose);
        pose.mulPose(Axis.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
        VertexConsumer out = pen(b, picture, Fine.Mode.LIGHT);
        corner(pose, out, -w, 0, 0, 0, 1, rgb, a);
        corner(pose, out, w, 0, 0, 1, 1, rgb, a);
        corner(pose, out, w, h, 0, 1, 0, rgb, a);
        corner(pose, out, -w, h, 0, 0, 0, rgb, a);
        pose.popPose();
    }

    /** The moment something lands or breaks out: t from 0 to 1 over about half a second. */
    static void impact(PoseStack pose, MultiBufferSource b, float t, float s, int rgb, int core, float a) {
        if (t < 0 || t >= 1) {
            return;
        }
        float k = out(t), fade = (1 - t) * (1 - t);
        a *= Math.min(1, 2.2f / s); // something huge needn't blind anyone
        s = calm(s);
        ground(pose, b, "fx/shock", Fine.Mode.LIGHT, s * (0.5f + 3.1f * k), 0.09f, 0.4f, rgb, a * (1 - t) * 0.95f);
        ground(pose, b, "fx/shock", Fine.Mode.LIGHT, s * (0.3f + 1.9f * k), 0.11f, 2.1f, core, a * fade * 0.7f);
        facing(pose, b, "fx/burst", 0, s * 0.55f, 0, s * (1.2f + 1.3f * k), t * 0.5f, core, a * fade * fade);
        facing(pose, b, "fx/soft", 0, s * 0.5f, 0, s * (2.0f + 1.4f * k), 0, rgb, a * fade * 0.7f);
        shaft(pose, b, "fx/shaft", s * (0.9f - 0.4f * t), s * (2.4f + 2.6f * k), rgb, a * (1 - t) * 0.75f);
    }

    /** Past a certain size the light round a thing stops growing with it. */
    private static float calm(float s) {
        return s <= 1.8f ? s : 1.8f + (s - 1.8f) * 0.4f;
    }

    /** What it leaves: singed ground, and light in the cracks until it cools. */
    static void broken(PoseStack pose, MultiBufferSource b, float since, float left, float s, int rgb, float turn) {
        float fade = Mth.clamp(left / 8, 0, 1);
        ground(pose, b, "fx/scorch", Fine.Mode.CLEAR, s * 2.1f, 0.035f, turn, 0x0A090C, 0.62f * fade);
        ground(pose, b, "fx/cracks", Fine.Mode.LIGHT, s * 2.1f, 0.05f, turn, rgb, Mth.clamp(1.1f - since / 26, 0, 1) * fade);
    }

    // ---- what goes round the pieces that zanpakutō and offices conjure

    /** Where a falling star starts from: this far to one side, and this high. */
    static final float OVER = 9, HIGH = 21;

    /** Under and around, before the piece itself. The pose stands on the ground where the piece does. */
    static void round(Conjured e, float age, PoseStack pose, MultiBufferSource b) {
        int which = Math.floorMod((int) e.turn(), Conjured.ARTS.length), how = (int) e.tilt(), rgb = e.edge(), core = e.core();
        float s = e.size(), left = e.life() - age, fade = Mth.clamp(left / 8, 0, 1), turn = Math.floorMod(e.getId() * 37, 63) / 10f, heft = Mth.clamp(s * 1.25f, 0.35f, 1);
        switch (how) {
            case Conjured.RISE -> {
                jolt(e, age, 0, s * 0.5f);
                broken(pose, b, age, left, s * 0.8f, rgb, turn);
                ground(pose, b, seal(which), Fine.Mode.LIGHT, calm(s) * 2.1f * (0.35f + 0.65f * out(age / 7)), 0.07f, turn + age * 0.02f, rgb, 0.8f * fade * heft * Math.min(1, 2.6f / s));
                impact(pose, b, age / 12, s * 0.9f, rgb, core, heft);
            }
            case Conjured.FALL -> {
                float land = Math.max(1, e.life() - 10f), t = age / land;
                if (t < 1) { // where it's going to come down, closing as it nears
                    ground(pose, b, seal(which), Fine.Mode.LIGHT, s * 2.1f, 0.07f, turn - age * 0.03f, rgb, 0.9f * t * heft);
                    ground(pose, b, "fx/shock", Fine.Mode.LIGHT, s * (4.6f - 2.5f * t * t), 0.09f, turn, rgb, 0.7f * t);
                    float up = (1 - t * t * t) * s * 9;
                    pose.pushPose();
                    pose.translate(0, up + s * 0.8f, 0);
                    shaft(pose, b, "fx/shaft", s * 0.8f, s * 7 * t, rgb, 0.8f * t);
                    pose.popPose();
                } else {
                    jolt(e, age, land, s);
                    broken(pose, b, age - land, left, s, rgb, turn);
                    impact(pose, b, (age - land) / 11, s * 1.2f, rgb, core, 1);
                }
            }
            case Conjured.DROP -> {
                float t = age / Conjured.DROPS;
                if (t < 1) {
                    pose.pushPose();
                    pose.translate(0, (1 - t) * HIGH * 0.6f + s, 0);
                    burning(pose, b, s * 0.55f, 4 + s * 3, rgb);
                    pose.popPose();
                } else {
                    jolt(e, age, Conjured.DROPS, s * 0.7f);
                    broken(pose, b, age - Conjured.DROPS, left, s * 0.8f, rgb, turn);
                    impact(pose, b, (age - Conjured.DROPS) / 8, s * 0.8f, rgb, core, heft);
                }
            }
            case Conjured.LAND -> {
                float land = Conjured.LANDS, t = age / land;
                if (t < 1) {
                    ground(pose, b, "fx/shock", Fine.Mode.LIGHT, s * (4.2f - 2.4f * t * t), 0.09f, turn, rgb, 0.8f * t);
                    float up = 1 - t;
                    pose.pushPose();
                    pose.translate(up * OVER, up * HIGH + s * 0.4f, 0);
                    facing(pose, b, "fx/soft", 0, 0, 0, s * 2.6f, 0, rgb, 0.7f);
                    pose.mulPose(Axis.ZP.rotation(-(float) Math.atan2(OVER, HIGH)));
                    burning(pose, b, s * 0.95f, 5 + s * 8, rgb);
                    burning(pose, b, s * 0.45f, 3 + s * 5, core);
                    pose.popPose();
                } else {
                    jolt(e, age, land, s);
                    broken(pose, b, age - land, left, s * 1.1f, rgb, turn);
                    impact(pose, b, (age - land) / 11, s * 1.3f, rgb, core, 1);
                    facing(pose, b, "fx/soft", 0, s * 0.5f, 0, s * 1.5f, 0, rgb, (0.30f + 0.08f * Mth.sin(age * 0.3f)) * fade);
                }
            }
            case Conjured.STRIKE -> {
                jolt(e, age, 0, s * 0.8f);
                broken(pose, b, age * 1.6f, left, s * 0.8f, rgb, turn);
                impact(pose, b, age / 9, s, rgb, core, 1);
                shaft(pose, b, "fx/shaft", s * 1.6f, s * 7, rgb, 0.8f * fade * (1 - Mth.clamp(age / 10, 0, 1)));
            }
            default -> { // it spins: a blur of light round the edge, and a glow inside
                boolean lies = how == Conjured.FLAT;
                float k = Mth.clamp(age / 5, 0, 1) * fade, r = s * (lies ? 1.25f : 1.45f), y = lies ? 0 : s * 0.8f, spin = -age * (lies ? 38 : 24) * Mth.DEG_TO_RAD;
                pose.pushPose();
                pose.scale(-1, 1, 1);
                ground(pose, b, "fx/arc", Fine.Mode.LIGHT, r * k, y, spin, rgb, 0.85f * k);
                ground(pose, b, "fx/arc", Fine.Mode.LIGHT, r * 0.94f * k, y + 0.02f, spin + Mth.PI, core, 0.6f * k);
                pose.popPose();
                facing(pose, b, "fx/soft", 0, y, 0, r * 1.5f * k, 0, rgb, 0.34f * k);
            }
        }
        if (age < 1.5f && !e.sparked) {
            e.sparked = true;
            sparks(e.level(), e.position(), s, which, rgb, how == Conjured.FALL || how == Conjured.FLAT || how == Conjured.LAND || how == Conjured.DROP ? 5 : 12 + (int) (s * 8));
        }
    }

    /** A ring drawn on the ground when a blade is let loose, with its owner's own sign in it. */
    static void circle(Conjured e, float age, PoseStack pose, MultiBufferSource b) {
        float s = e.size(), left = e.life() - age, fade = Mth.clamp(left / 10, 0, 1), grow = out(age / 9), turn = Math.floorMod(e.getId() * 37, 63) / 10f;
        jolt(e, age, 0, Math.min(1.4f, s * 0.14f));
        ground(pose, b, seal((int) e.turn()), Fine.Mode.LIGHT, s * grow, 0.07f, turn + age * 0.012f, e.edge(), (s > 5 ? 0.7f : 0.95f) * fade);
        ground(pose, b, "fx/shock", Fine.Mode.LIGHT, s * 1.3f * out(age / 10), 0.09f, turn, e.core(), 1 - Mth.clamp(age / 11, 0, 1));
        ground(pose, b, "fx/soft", Fine.Mode.LIGHT, s * 1.5f, 0.05f, 0, e.edge(), (s > 5 ? 0.25f : 0.45f) * fade * (1 - Mth.clamp(age / 16, 0, 1) * 0.7f));
        int n = 10;
        for (int i = 0; i < n; i++) { // a fence of light where the ring runs, quickly gone
            float a = Mth.TWO_PI * i / n + turn;
            pose.pushPose();
            pose.translate(Mth.cos(a) * s * 0.93f * grow, 0, Mth.sin(a) * s * 0.93f * grow);
            shaft(pose, b, "fx/shaft", 0.16f + s * 0.06f, (0.8f + e.tall()) * (0.7f + 0.3f * Mth.sin(i * 2.4f)), e.edge(), 0.7f * (1 - Mth.clamp((age - 3) / 13, 0, 1)));
            pose.popPose();
        }
        if (age < 1.5f && !e.sparked) {
            e.sparked = true;
            sparks(e.level(), e.position(), s * 0.6f, (int) e.turn(), e.edge(), 26);
        }
    }

    /** Where somebody went too fast to see: a line of light from there to here. */
    static void streak(Conjured e, float age, PoseStack pose, MultiBufferSource b) {
        float t = Mth.clamp(age / e.life(), 0, 1), a = (1 - t) * (1 - t), far = e.tall();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(e.turn()));
        pose.mulPose(Axis.XP.rotation(-e.tilt()));
        VertexConsumer out = pen(b, "fx/trail", Fine.Mode.LIGHT);
        for (int i = 0; i < 5; i++) {
            float y = (i - 2) * 0.36f, x = (i % 2 == 0 ? 0.12f : -0.16f), w = (i == 2 ? 0.34f : 0.14f) * (1 - t * 0.6f), from = far * (0.06f * i + t * 0.35f);
            int rgb = i == 2 ? e.core() : e.edge();
            for (int side = 0; side < 2; side++) { // standing and lying, so it shows from anywhere
                float dx = side == 0 ? 0 : w, dy = side == 0 ? w : 0;
                corner(pose, out, x - dx, y - dy, far, 0, 0, rgb, a);
                corner(pose, out, x + dx, y + dy, far, 0, 1, rgb, a);
                corner(pose, out, x + dx, y + dy, from, 1, 1, rgb, a);
                corner(pose, out, x - dx, y - dy, from, 1, 0, rgb, a);
            }
        }
        pose.popPose();
    }

    /** What a falling star draws behind it. The pose points along it, up being the way it came. */
    private static void burning(PoseStack pose, MultiBufferSource b, float w, float far, int rgb) {
        VertexConsumer out = pen(b, "fx/trail", Fine.Mode.LIGHT);
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? w : 0, z = side == 0 ? 0 : w;
            corner(pose, out, -x, -0.3f * w, -z, 0, 0, rgb, 1);
            corner(pose, out, x, -0.3f * w, z, 0, 1, rgb, 1);
            corner(pose, out, x, far, z, 1, 1, rgb, 1);
            corner(pose, out, -x, far, -z, 1, 0, rgb, 1);
        }
    }

    /** What a thrown blade leaves in the air. The pose points along it, up being forward. */
    static void tail(PoseStack pose, MultiBufferSource b, int rgb) {
        VertexConsumer out = pen(b, "fx/trail", Fine.Mode.LIGHT);
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? 0.3f : 0, z = side == 0 ? 0 : 0.3f;
            corner(pose, out, -x, 0.7f, -z, 0, 0, rgb, 0.9f);
            corner(pose, out, x, 0.7f, z, 0, 1, rgb, 0.9f);
            corner(pose, out, x, -2.4f, z, 1, 1, rgb, 0.9f);
            corner(pose, out, -x, -2.4f, -z, 1, 0, rgb, 0.9f);
        }
    }

    // ---- the last thing somebody has

    /** By kin: the picture, how many to a side, the shortest and the longest, how wide, how high the fan starts and ends (degrees), how fast it beats. */
    private record Wing(String picture, int n, float near, float far, float wide, float from, float to, float beat) {
    }

    private static final Wing[] WINGS = {null, new Wing("fx/shard", 5, 1.1f, 2.0f, 0.17f, 70, -6, 0.05f), new Wing("fx/fang", 5, 0.9f, 2.2f, 0.36f, 72, -14, 0.11f), new Wing("fx/lance", 4, 1.2f, 2.3f, 0.22f, 58, -8, 0.06f),
            new Wing("fx/feather", 9, 0.8f, 2.3f, 0.24f, 58, -34, 0.08f), null, new Wing("fx/shard", 6, 1.1f, 2.2f, 0.18f, 74, -22, 0.05f)};

    private static void panel(PoseStack pose, MultiBufferSource b, String picture, float w, float from, float to, int rgb, int core, float a, boolean flip) {
        for (int pass = 0; pass < 3; pass++) { // a body first, so that it shows against a bright sky, and then its light
            VertexConsumer out = pen(b, picture, pass == 0 ? Fine.Mode.SHEER : Fine.Mode.LIGHT);
            int c = pass == 0 ? rgb : core;
            float k = a * (pass == 0 ? 0.9f : core == 0xFFFFFF ? 0.5f : 0.26f), z = pass == 0 ? 0 : pass == 1 ? 0.014f : -0.014f, x = flip ? -w : w;
            even(pose, out, -x, from, z, 0, 1, c, k);
            even(pose, out, x, from, z, 1, 1, c, k);
            even(pose, out, x, to, z, 1, 0, c, k);
            even(pose, out, -x, to, z, 0, 0, c, k);
        }
    }

    /** Lit the same whichever way it's turned. */
    private static void even(PoseStack pose, VertexConsumer out, float x, float y, float z, float u, float v, int rgb, float a) {
        out.vertex(pose.last().pose(), x, y, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255)).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    /** Wings of blades, of claws, of lances or of feathers, or a clock with nobody in front of it. The pose stands where they do. */
    static void aura(Conjured e, net.minecraft.world.entity.LivingEntity who, float age, float partial, PoseStack pose, MultiBufferSource b) {
        Minecraft mc = Minecraft.getInstance();
        int rgb = e.edge(), kin = Mth.clamp(Math.round(e.tall()), 0, WINGS.length - 1);
        float left = e.life() - age, k = out(age / 16) * Mth.clamp(left / 8, 0, 1);
        ground(pose, b, "fx/seal_plain", Fine.Mode.LIGHT, 2.3f * k, 0.06f, age * 0.03f, rgb, 0.55f * k);
        ground(pose, b, "fx/soft", Fine.Mode.LIGHT, 2.9f * k, 0.05f, 0, rgb, 0.4f * k);
        if (e.tall() < 0 || who == mc.player && mc.options.getCameraType().isFirstPerson() && !SceneView.running()) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)));
        pose.translate(0, who.getBbHeight() * (who.isCrouching() ? 0.62f : 0.74f), -0.34f);
        Wing g = WINGS[kin];
        boolean blades = kin == 1 || kin == 6;
        float seen = who == mc.player && !SceneView.running() ? 0.6f : 1; // their own mustn't hide what they're fighting
        if (g == null) { // hours, going the wrong way
            for (int i = 0; i < 2; i++) {
                float r = (i == 0 ? 1.55f : 0.95f) * k;
                pose.pushPose();
                pose.translate(0, 0.28f, -0.16f - 0.14f * i);
                pose.mulPose(Axis.ZP.rotation(age * (i == 0 ? 0.012f : -0.045f)));
                panel(pose, b, "fx/clock", r, -r, r, rgb, 0xFFFFFF, 0.9f * k, i == 1);
                pose.popPose();
            }
            for (int i = 0; i < 9; i++) { // and what's been put away in it
                float a = Mth.TWO_PI * i / 9 - age * 0.02f, r = 2.05f * k;
                pose.pushPose();
                pose.translate(Mth.cos(a) * r, 0.28f + Mth.sin(a) * r, -0.2f + 0.1f * Mth.sin(age * 0.09f + i));
                pose.mulPose(Axis.ZP.rotation(a - Mth.HALF_PI));
                panel(pose, b, "fx/shard", 0.16f * k, -0.32f, 0.42f, rgb, 0xFFFFFF, 0.9f * k, false);
                pose.popPose();
            }
        } else {
            boolean air = !who.onGround();
            float beat = Mth.sin(age * g.beat * (air ? 2.2f : 1)) * (air ? 13 : 5);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < g.n; i++) {
                    float t = i / (g.n - 1f), up = Mth.lerp(t, g.from, g.to) + beat * (1 - 0.5f * t) + 2 * Mth.sin(age * 0.09f + i * 1.3f), l = Mth.lerp(Mth.sin((0.12f + 0.62f * (1 - t)) * Mth.PI), g.near, g.far) * k, gap = 0.3f + 0.05f * Mth.sin(age * 0.07f + i);
                    pose.pushPose();
                    pose.translate(side * 0.12f, 0, -0.012f * i);
                    pose.mulPose(Axis.YP.rotationDegrees(side * 38)); // swept back
                    pose.mulPose(Axis.ZP.rotationDegrees(side * (up - 90)));
                    panel(pose, b, g.picture, g.wide * (0.7f + 0.3f * k), gap, gap + l, blades ? dark(rgb) : i % 2 == 0 ? rgb : pale(rgb), blades ? rgb : 0xFFFFFF, k * seen * (blades ? 1.15f : 1), side < 0);
                    pose.popPose();
                }
            }
        }
        facing(pose, b, "fx/soft", 0, 0.2f, -0.3f, 1.9f * k, 0, rgb, 0.34f * k);
        pose.popPose();
    }

    private static int dark(int rgb) {
        return net.minecraft.util.FastColor.ARGB32.lerp(0.22f, 0xFF17151E, 0xFF000000 | rgb) & 0xFFFFFF;
    }

    private static int pale(int rgb) {
        return net.minecraft.util.FastColor.ARGB32.lerp(0.35f, 0xFF000000 | rgb, 0xFFFFFFFF) & 0xFFFFFF;
    }

    static void felt(Conjured e, float power) {
        jolt(e, 0, 0, power);
    }

    /** The light in a flying cut: torn along the back, and a hard line in front. The pose looks where it's going. */
    static void wave(PoseStack pose, MultiBufferSource b, float w, float deep, float tall, int edge, int core, float a, float age) {
        VertexConsumer out = pen(b, "fx/wave", Fine.Mode.LIGHT);
        int n = 24;
        for (int l = 0; l < 4; l++) {
            float y = l == 3 ? 0 : (l - 1) * tall * 0.8f, d = l == 3 ? deep * 0.55f : deep * (l == 1 ? 1.5f : 1.15f), k = a * (l == 3 ? 0.9f : 0.6f);
            int rgb = l == 3 ? core : edge;
            float slip = 0.012f * Mth.sin(age * 1.7f + l * 2);
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < 4; c++) {
                    float u = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) n, x = u * 2 - 1, v = c >= 2 ? 1 : 0, body = Mth.sqrt(Math.max(0, 1 - x * x));
                    corner(pose, out, x * w, y * body * v, -x * x * w * 0.7f - v * d * body + 0.05f, Mth.clamp(u + slip, 0, 1), v, rgb, k);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            facing(pose, b, "fx/star", s * w * 0.72f, 0, -w * 0.36f, 0.5f + 0.12f * w, age * 0.2f * s, core, a * 0.8f);
        }
        facing(pose, b, "fx/soft", 0, 0, -deep * 0.4f, w * 0.9f, 0, edge, a * 0.32f);
    }

    /** Now and then a mote of light leaves a rare blade. */
    static void motes(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || mc.level == null || mc.isPaused()) {
            return;
        }
        for (Player p : mc.level.players()) {
            int rare = com.ssbleach.zanpakuto.Rarity.of(p.getMainHandItem()).ordinal();
            boolean mine = p == mc.player && mc.options.getCameraType().isFirstPerson() && !SceneView.running();
            if (rare == 0 || mine || p.isInvisible() || p.tickCount % (rare == 2 ? 4 : 9) != 0 || p.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 900) {
                continue;
            }
            var r = mc.level.random;
            float a = p.yBodyRot * Mth.DEG_TO_RAD;
            double out = 0.2 + r.nextDouble() * 1.1, side = 0.38;
            Vec3 at = p.position().add(-Mth.cos(a) * side - Mth.sin(a) * out, 0.75 + r.nextDouble() * 0.5 + out * 0.25, -Mth.sin(a) * side + Mth.cos(a) * out);
            mc.level.addParticle(Spark.glow(ZanpakutoItem.of(p.getMainHandItem()).color(), 0.5f), at.x, at.y, at.z, 0, 0.02, 0);
        }
    }

    private static void sparks(Level level, Vec3 at, float s, int element, int rgb, int n) {
        var r = level.random;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = s * (0.3 + 0.9 * r.nextDouble()), v = 0.05 + 0.16 * r.nextDouble();
            Spark k = switch (element) {
                case 0 -> i % 2 == 0 ? Spark.flame(1.4f) : Spark.glow(rgb, 0.8f);
                case 1 -> Spark.flake(rgb, 1.3f);
                case 6 -> Spark.petal(rgb, 1.4f);
                case 7 -> Spark.shard(rgb, 1.5f);
                default -> Spark.glow(rgb, 0.5f + r.nextFloat() * 0.7f);
            };
            level.addParticle(k, at.x + Math.cos(a) * d, at.y + 0.15 + r.nextDouble() * 0.4, at.z + Math.sin(a) * d, Math.cos(a) * v, 0.08 + 0.26 * r.nextDouble(), Math.sin(a) * v);
        }
    }

    // ---- the jolt

    private static float jolt;
    private static long joltAt;

    /** Felt once, the first time it's drawn after {@code when}. */
    private static void jolt(Conjured e, float age, float when, float power) {
        if (age >= when && !e.felt) {
            e.felt = true;
            if (age < when + 4) {
                double d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(e.position());
                shake((float) (power * Mth.clamp(1 - d / 26, 0, 1)));
            }
        }
    }

    static void shake(float power) {
        jolt = Math.min(1.6f, Math.max(power, left()));
        joltAt = net.minecraft.Util.getMillis();
    }

    private static float left() {
        float t = (net.minecraft.Util.getMillis() - joltAt) / 420f;
        return t >= 1 ? 0 : jolt * (1 - t) * (1 - t);
    }

    /** Follows the game's own slider for how much the picture may move ("Distortion Effects"). */
    static void look(ViewportEvent.ComputeCameraAngles e) {
        float k = left() * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (k > 0.001f && !Minecraft.getInstance().isPaused()) {
            float t = net.minecraft.Util.getMillis() % 100000 / 1000f;
            e.setPitch(e.getPitch() + k * 0.95f * Mth.sin(t * 61));
            e.setYaw(e.getYaw() + k * 0.7f * Mth.sin(t * 47 + 1));
            e.setRoll(e.getRoll() + k * 0.8f * Mth.sin(t * 39 + 2));
        }
    }

    // ---- the light a zanpakutō leaves behind when it's swung

    static void swings(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        for (Player p : mc.level.players()) {
            float t = p.getAttackAnim(e.getPartialTick());
            if (t <= 0 || t >= 1 || p.isInvisible() || p.distanceToSqr(eye) > 64 * 64) {
                continue;
            }
            Zanpakuto z = ZanpakutoItem.of(p.getMainHandItem());
            if (z == null) {
                continue;
            }
            int loose = ZanpakutoItem.released(p.getMainHandItem());
            boolean mine = p == mc.player && mc.options.getCameraType().isFirstPerson();
            float a = Mth.sin(t * Mth.PI) * (loose == 0 ? 0.42f : loose == 1 ? 0.8f : 1) * (mine ? 0.6f : 1), r = (loose >= 2 ? 2.7f : loose == 1 ? 2.2f : 1.8f) * (0.55f + 0.45f * BladeModels.size(p.getMainHandItem()));
            int way = (p.tickCount - (int) (t * 6)) / 7 % 2 == 0 ? 1 : -1;
            pose.pushPose();
            pose.translate(Mth.lerp(e.getPartialTick(), p.xOld, p.getX()) - eye.x, Mth.lerp(e.getPartialTick(), p.yOld, p.getY()) - eye.y + p.getBbHeight() * (mine ? 0.62f : 0.66f), Mth.lerp(e.getPartialTick(), p.zOld, p.getZ()) - eye.z);
            pose.mulPose(Axis.YP.rotationDegrees(-p.getViewYRot(e.getPartialTick())));
            pose.mulPose(Axis.XP.rotationDegrees(p.getViewXRot(e.getPartialTick()) * 0.8f));
            pose.mulPose(Axis.ZP.rotationDegrees(way * Stance.tilt(p.getMainHandItem())));
            pose.scale(way, 1, 1);
            float turn = Mth.lerp(out(t), 3.4f, 0.1f);
            ground(pose, buffers, "fx/arc", Fine.Mode.LIGHT, r, 0, turn, z.color(), a);
            ground(pose, buffers, "fx/arc", Fine.Mode.LIGHT, r * 0.985f, 0.015f, turn + 0.05f, 0xFFFFFF, a * 0.9f);
            pose.popPose();
        }
        buffers.endBatch(Fine.of(Fine.at("fx/arc"), Fine.Mode.LIGHT));
    }
}
