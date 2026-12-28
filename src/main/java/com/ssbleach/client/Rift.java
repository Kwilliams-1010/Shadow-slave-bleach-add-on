package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A tear in the sky: black, with light along the edges of it, always turned towards whoever is looking. And what it does to the air under it. */
@Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT)
final class Rift {
    private static final ResourceLocation BEAM = SsBleach.id("textures/entity/beam.png"), GLOW = SsBleach.id("textures/particle/glow.png"), PLAIN = SsBleach.id("textures/entity/rift.png");
    private static final int PARTS = 22;
    private static float gloom, was;

    private Rift() {
    }

    /** The same every time for the same number, from -1 to 1. */
    private static float odd(int n) {
        float f = Mth.sin(n * 127.1f + 11.7f) * 43758.547f;
        return (f - Mth.floor(f)) * 2 - 1;
    }

    static void draw(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers, Vec3 eye) {
        float k = Mth.clamp(age / 26, 0, 1) * Mth.clamp((e.life() - age) / 30, 0, 1);
        k = k * k * (3 - 2 * k);
        if (k <= 0.01f) {
            return;
        }
        Vec3 to = eye.subtract(e.getPosition(partial));
        double flat = Math.max(1e-3, to.horizontalDistance());
        Vec3 right = new Vec3(to.z / flat, 0, -to.x / flat), up = new Vec3(0, 1, 0), near = to.normalize();
        float high = e.size() * (0.35f + 0.65f * k), wide = e.size() * 0.26f * k;
        float[] x = new float[PARTS + 1], y = new float[PARTS + 1], w = new float[PARTS + 1];
        for (int i = 0; i <= PARTS; i++) {
            float t = i / (float) PARTS;
            y[i] = (t * 2 - 1) * high;
            x[i] = (i % 2 == 0 ? 1 : -1) * e.size() * 0.055f + odd(i) * e.size() * 0.07f + 0.05f * e.size() * Mth.sin(age * 0.04f + i * 0.9f) * k;
            w[i] = i == 0 || i == PARTS ? 0 : (float) Math.pow(Math.sin(Math.PI * t), 0.8) * wide * (0.78f + 0.3f * odd(i + 40)) * (1 + 0.06f * Mth.sin(age * 0.23f + i * 1.7f));
        }
        float throb = 0.85f + 0.15f * Mth.sin(age * 0.13f);
        glow(pose, buffers, near.scale(-0.4), e.size() * 1.5f, e.edge(), 0.55f * k * throb);
        glow(pose, buffers, near.scale(-0.2), e.size() * 0.75f, e.core(), 0.22f * k * throb);
        ribbon(pose, buffers.getBuffer(Fine.lit(BEAM)), right, up, near.scale(0.02), x, y, w, 2.1f, 0.35f, e.edge(), 0.75f * k * throb);
        ribbon(pose, buffers.getBuffer(Fine.lit(PLAIN)), right, up, near.scale(0.03), x, y, w, 1.14f, 0.05f, e.core(), k);
        ribbon(pose, buffers.getBuffer(Fine.lit(PLAIN)), right, up, near.scale(0.04), x, y, w, 1, 0, 0x07040D, k);
        // small ones that run off to the sides
        for (int c = 0; c < 9; c++) {
            int at = 3 + c * 2;
            float side = c % 2 == 0 ? 1 : -1, far = e.size() * (0.34f + 0.2f * odd(c + 80)) * k, drop = e.size() * 0.22f * odd(c + 90);
            float[] bx = new float[5], by = new float[5], bw = new float[5];
            for (int i = 0; i < 5; i++) {
                float t = i / 4f;
                bx[i] = x[at] + side * (w[at] * 0.7f + far * t);
                by[i] = y[at] + drop * t + (i % 2 == 0 ? 0.03f : -0.03f) * e.size();
                bw[i] = e.size() * 0.02f * (1 - t) * k;
            }
            branch(pose, buffers.getBuffer(Fine.lit(BEAM)), right, up, near.scale(0.05), bx, by, bw, 3.2f, e.edge(), 0.8f * k * throb);
            branch(pose, buffers.getBuffer(Fine.lit(PLAIN)), right, up, near.scale(0.06), bx, by, bw, 1, e.core(), k);
        }
    }

    private static void ribbon(PoseStack pose, VertexConsumer out, Vec3 right, Vec3 up, Vec3 off, float[] x, float[] y, float[] w, float by, float more, int rgb, float a) {
        for (int i = 0; i < PARTS; i++) {
            float w0 = w[i] * by + (w[i] > 0 ? more : more * 0.2f), w1 = w[i + 1] * by + (w[i + 1] > 0 ? more : more * 0.2f);
            corner(pose, out, right, up, off, x[i] - w0, y[i], 0.5f, 0, rgb, a);
            corner(pose, out, right, up, off, x[i + 1] - w1, y[i + 1], 0.5f, 0, rgb, a);
            corner(pose, out, right, up, off, x[i + 1] + w1, y[i + 1], 0.5f, 1, rgb, a);
            corner(pose, out, right, up, off, x[i] + w0, y[i], 0.5f, 1, rgb, a);
        }
    }

    /** One that goes sideways, so its thickness is up and down. */
    private static void branch(PoseStack pose, VertexConsumer out, Vec3 right, Vec3 up, Vec3 off, float[] x, float[] y, float[] w, float by, int rgb, float a) {
        for (int i = 0; i < x.length - 1; i++) {
            corner(pose, out, right, up, off, x[i], y[i] - w[i] * by, 0.5f, 0, rgb, a);
            corner(pose, out, right, up, off, x[i + 1], y[i + 1] - w[i + 1] * by, 0.5f, 0, rgb, a);
            corner(pose, out, right, up, off, x[i + 1], y[i + 1] + w[i + 1] * by, 0.5f, 1, rgb, a);
            corner(pose, out, right, up, off, x[i], y[i] + w[i] * by, 0.5f, 1, rgb, a);
        }
    }

    private static void corner(PoseStack pose, VertexConsumer out, Vec3 right, Vec3 up, Vec3 off, float x, float y, float u, float v, int rgb, float a) {
        Vec3 p = right.scale(x).add(up.scale(y)).add(off);
        out.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255)).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    private static void glow(PoseStack pose, MultiBufferSource buffers, Vec3 at, float r, int rgb, float a) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        VertexConsumer out = buffers.getBuffer(Fine.lit(GLOW));
        for (int c = 0; c < 4; c++) {
            float x = c == 1 || c == 2 ? 1 : -1, y = c >= 2 ? 1 : -1;
            out.vertex(pose.last().pose(), x * r, y * r, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255)).uv(x / 2 + 0.5f, 0.5f - y / 2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
        pose.popPose();
    }

    // ---- the air

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            was = gloom;
            boolean under = Minecraft.getInstance().level != null && Tunes.playing().equals("the_opening");
            gloom = Mth.clamp(gloom + (under ? 0.02f : -0.02f), 0, 1);
        }
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.ComputeFogColor e) {
        float k = 0.55f * Mth.lerp((float) e.getPartialTick(), was, gloom);
        if (k > 0) {
            e.setRed(Mth.lerp(k, e.getRed(), 0.16f));
            e.setGreen(Mth.lerp(k, e.getGreen(), 0.06f));
            e.setBlue(Mth.lerp(k, e.getBlue(), 0.27f));
        }
    }
}
