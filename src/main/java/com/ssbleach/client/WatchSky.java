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
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The hour before morning, for ever: deep blue overhead, a thin rose line all round the horizon, stars, and slow curtains of light. */
final class WatchSky extends DimensionSpecialEffects {
    private static final float FAR = 100;

    WatchSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.23, 0.20, 0.34);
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
        float[][] ring = {{-90, 0.05f, 0.05f, 0.11f}, {-5, 0.20f, 0.16f, 0.30f}, {0.5f, 0.62f, 0.38f, 0.50f}, {5, 0.40f, 0.30f, 0.52f}, {17, 0.13f, 0.14f, 0.34f}, {42, 0.035f, 0.045f, 0.14f}, {90, 0.012f, 0.016f, 0.06f}};
        int sides = 32;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < ring.length - 1; k++) {
            for (int i = 0; i < sides; i++) {
                dome(b, m, ring[k], i, sides);
                dome(b, m, ring[k], i + 1, sides);
                dome(b, m, ring[k + 1], i + 1, sides);
                dome(b, m, ring[k + 1], i, sides);
            }
        }
        BufferUploader.drawWithShader(b.end());
        float now = (level.getGameTime() % 240000 + partial) * 0.004f;
        RandomSource r = RandomSource.create(771);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 380; i++) {
            Vec3 at = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) + 0.25, r.nextGaussian()).normalize();
            float size = 0.09f + r.nextFloat() * r.nextFloat() * 0.24f, bright = 0.3f + 0.5f * r.nextFloat();
            Vec3 a = at.cross(new Vec3(0.3, 1, 0.2)).normalize().scale(size), c = at.cross(a).normalize().scale(size), p = at.scale(FAR);
            for (int q = 0; q < 4; q++) {
                Vec3 v = p.add(a.scale(q == 0 || q == 3 ? -1 : 1)).add(c.scale(q < 2 ? -1 : 1));
                b.vertex(m, (float) v.x, (float) v.y, (float) v.z).color(0.9f, 0.9f, 1, bright).endVertex();
            }
        }
        // Curtains: bright along the foot, fading upwards
        for (int c = 0; c < 3; c++) {
            float base = c * 2.1f + 0.4f, red = c == 1 ? 0.95f : 0.45f, green = c == 1 ? 0.55f : 0.62f, blue = c == 1 ? 0.72f : 1;
            int n = 56;
            for (int i = 0; i < n; i++) {
                float[] u = {i / (float) n, (i + 1) / (float) n};
                float[][] e = new float[2][];
                for (int q = 0; q < 2; q++) {
                    float a = base + u[q] * 1.9f + 0.10f * Mth.sin(u[q] * 9 + now * 2 + c) + 0.05f * Mth.sin(u[q] * 23 - now * 3), low = 24 + 7 * Mth.sin(u[q] * 5 + c + now), glow = Mth.sin(u[q] * Mth.PI) * (0.20f + 0.10f * Mth.sin(u[q] * 31 + now * 5) + 0.06f * Mth.sin(u[q] * 71 - now * 7));
                    e[q] = new float[] {a, low, Math.max(0, glow)};
                }
                float[] rise = {0, 3, 26};
                for (int k = 0; k < 2; k++) {
                    curtain(b, m, e[0], rise[k], red, green, blue, k == 0 ? 0 : 1);
                    curtain(b, m, e[1], rise[k], red, green, blue, k == 0 ? 0 : 1);
                    curtain(b, m, e[1], rise[k + 1], red, green, blue, k == 0 ? 1 : 0);
                    curtain(b, m, e[0], rise[k + 1], red, green, blue, k == 0 ? 1 : 0);
                }
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    private static void curtain(BufferBuilder b, Matrix4f m, float[] e, float rise, float red, float green, float blue, float k) {
        double up = Math.toRadians(e[1] + rise);
        b.vertex(m, (float) (Math.cos(e[0]) * Math.cos(up)) * FAR, (float) Math.sin(up) * FAR, (float) (Math.sin(e[0]) * Math.cos(up)) * FAR).color(red, green, blue, e[2] * k).endVertex();
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float moon = py / 15f;
        c.max(new Vector3f(0.58f, 0.54f, 0.72f).mul(moon * (0.35f + 0.65f * moon)));
    }

    private static void dome(BufferBuilder b, Matrix4f m, float[] ring, int i, int sides) {
        double up = Math.toRadians(ring[0]), a = Math.PI * 2 * i / sides;
        b.vertex(m, (float) (Math.cos(a) * Math.cos(up)) * FAR, (float) Math.sin(up) * FAR, (float) (Math.sin(a) * Math.cos(up)) * FAR).color(ring[1], ring[2], ring[3], 1).endVertex();
    }
}
