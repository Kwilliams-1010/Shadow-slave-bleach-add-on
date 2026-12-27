package com.ssbleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Morning, at last: pale blue overhead, gold all round, a low sun, and a floor of cloud a long way under your feet. */
final class DawnSky extends DimensionSpecialEffects {
    private static final float FAR = 100;
    private static final Vec3 SUN = new Vec3(0.42, 0.20, -0.88).normalize();

    DawnSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.98, 0.84, 0.66);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        FogRenderer.setupNoFog();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        Matrix4f m = pose.last().pose();
        float[][] ring = {{-90, 0.96f, 0.90f, 0.86f}, {-30, 0.98f, 0.88f, 0.78f}, {-8, 1f, 0.90f, 0.74f}, {-1.5f, 1f, 0.94f, 0.80f}, {1, 1f, 0.80f, 0.54f}, {8, 0.99f, 0.76f, 0.58f}, {20, 0.86f, 0.76f, 0.78f}, {42, 0.56f, 0.68f, 0.88f}, {90, 0.32f, 0.50f, 0.80f}};
        int sides = 40;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < ring.length - 1; k++) {
            for (int i = 0; i < sides; i++) {
                dome(b, m, ring[k], i, sides);
                dome(b, m, ring[k], i + 1, sides);
                dome(b, m, ring[k + 1], i + 1, sides);
                dome(b, m, ring[k + 1], i, sides);
            }
        }
        // the sun: a hard disc in a soft one, and its light along the horizon
        disc(b, m, 34, 1, 0.86f, 0.56f, 0.34f);
        disc(b, m, 15, 1, 0.94f, 0.72f, 0.5f);
        disc(b, m, 6.2f, 1, 0.98f, 0.90f, 1);
        disc(b, m, 5.4f, 1, 1, 0.96f, 1);
        // long clouds, lit from underneath, drifting
        float now = (level.getGameTime() % 480000 + partial) * 0.00006f;
        for (int c = 0; c < 30; c++) {
            float a = c * 2.399f + now * (1 + c % 3), up = 4 + (c * 37 % 24), wide = 0.12f + 0.05f * (c % 5), high = 0.7f + 0.35f * (c % 4), light = 0.40f + 0.16f * (c % 3);
            boolean low = up < 13;
            puff(b, m, a, up, wide, high, 1, low ? 0.84f : 0.92f, low ? 0.68f : 0.88f, light);
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    private static void disc(BufferBuilder b, Matrix4f m, float size, float red, float green, float blue, float alpha) {
        Vec3 s = SUN.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(SUN);
        boolean soft = alpha < 1;
        int n = 36;
        for (int i = 0; i < n; i++) {
            float a0 = i * Mth.TWO_PI / n, a1 = (i + 1) * Mth.TWO_PI / n;
            Vec3[] v = {SUN.scale(FAR), SUN.scale(FAR), SUN.scale(FAR).add(s.scale(Mth.cos(a1) * size)).add(u.scale(Mth.sin(a1) * size)), SUN.scale(FAR).add(s.scale(Mth.cos(a0) * size)).add(u.scale(Mth.sin(a0) * size))};
            for (int q = 0; q < 4; q++) {
                b.vertex(m, (float) v[q].x, (float) v[q].y, (float) v[q].z).color(red, green, blue, q < 2 || !soft ? alpha : 0).endVertex();
            }
        }
    }

    /** A flat, soft streak: brightest along its middle and gone at every edge. */
    private static void puff(BufferBuilder b, Matrix4f m, float a, float up, float wide, float high, float red, float green, float blue, float alpha) {
        int n = 14;
        for (int i = 0; i < n; i++) {
            float u0 = i / (float) n * 2 - 1, u1 = (i + 1) / (float) n * 2 - 1;
            for (int h = -1; h <= 1; h += 2) {
                float[][] at = {{u0, 0}, {u1, 0}, {u1, h}, {u0, h}};
                for (float[] p : at) {
                    float k = 1 - p[0] * p[0], bulge = high * (0.5f + 0.5f * k + 0.25f * Mth.sin(p[0] * 9 + a * 5)) * (h > 0 ? 1.5f : 0.6f);
                    double el = Math.toRadians(up + p[1] * bulge), az = a + p[0] * wide * 2.2;
                    b.vertex(m, (float) (Math.cos(az) * Math.cos(el)) * FAR, (float) Math.sin(el) * FAR, (float) (Math.sin(az) * Math.cos(el)) * FAR).color(red, green, blue, p[1] == 0 ? alpha * k * k : 0).endVertex();
                }
            }
        }
    }

    /** Warm light on everything the sky can see, and shadows that never go black. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float s = py / 15f, b = px / 15f;
        c.max(new Vector3f(1.0f, 0.95f, 0.88f).mul(0.46f + 0.54f * s));
        c.max(new Vector3f(1.0f, 0.90f, 0.74f).mul(0.46f + 0.54f * b));
        c.min(new Vector3f(1, 1, 1));
    }

    private static void dome(BufferBuilder b, Matrix4f m, float[] ring, int i, int sides) {
        double up = Math.toRadians(ring[0]), a = Math.PI * 2 * i / sides;
        b.vertex(m, (float) (Math.cos(a) * Math.cos(up)) * FAR, (float) Math.sin(up) * FAR, (float) (Math.sin(a) * Math.cos(up)) * FAR).color(ring[1], ring[2], ring[3], 1).endVertex();
    }
}
