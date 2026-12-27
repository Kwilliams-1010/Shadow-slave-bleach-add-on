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

/** Inside a sword: deep blue overhead, pearl along the edge of the water, and a moon that's only a ring. */
final class StillSky extends DimensionSpecialEffects {
    private static final float FAR = 100;
    private static final Vec3 MOON = new Vec3(0.10, 0.52, -0.85).normalize();
    private static final float[][] RING = {{-90, 0.10f, 0.13f, 0.24f}, {-20, 0.16f, 0.20f, 0.34f}, {-4, 0.40f, 0.44f, 0.60f}, {-0.6f, 0.62f, 0.62f, 0.76f}, {1, 0.80f, 0.74f, 0.82f}, {7, 0.60f, 0.58f, 0.76f}, {20, 0.32f, 0.36f, 0.60f}, {45, 0.13f, 0.17f, 0.36f}, {90, 0.05f, 0.07f, 0.18f}};

    StillSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.62, 0.62, 0.76);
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
        int sides = 48;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < RING.length - 1; k++) {
            for (int i = 0; i < sides; i++) {
                dome(b, m, RING[k], i, sides);
                dome(b, m, RING[k], i + 1, sides);
                dome(b, m, RING[k + 1], i + 1, sides);
                dome(b, m, RING[k + 1], i, sides);
            }
        }
        float now = (level.getGameTime() % 24000 + partial) * 0.05f;
        for (int i = 0; i < 240; i++) { // stars, and the same ones in the water below
            double az = i * 2.39996, el = Math.asin(0.10 + 0.88 * ((i * 0.7548777) % 1));
            float size = 0.16f + 0.05f * (i * 7 % 5), glow = 0.45f + 0.35f * Mth.sin(now * 0.7f + i * 1.7f) * (i % 3 == 0 ? 1 : 0.3f);
            Vec3 at = new Vec3(Math.cos(az) * Math.cos(el), Math.sin(el), Math.sin(az) * Math.cos(el));
            ring(b, m, at, 0, size, 6, 0.92f, 0.94f, 1, glow, glow);
            ring(b, m, new Vec3(at.x, -at.y, at.z), 0, size, 6, 0.8f, 0.86f, 1, glow * 0.4f, glow * 0.4f);
        }
        ring(b, m, MOON, 13, 40, 64, 0.86f, 0.84f, 1, 0.20f, 0);
        ring(b, m, MOON, 3, 11.2f, 64, 0.86f, 0.84f, 1, 0, 0.14f);
        ring(b, m, MOON, 11.2f, 13, 64, 1, 0.97f, 0.94f, 1, 1);
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    /** A flat ring, or a disc if it has no inside. */
    private static void ring(BufferBuilder b, Matrix4f m, Vec3 at, float in, float out, int n, float red, float green, float blue, float inner, float outer) {
        Vec3 s = at.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(at), c = at.scale(FAR);
        for (int i = 0; i < n; i++) {
            float a0 = i * Mth.TWO_PI / n, a1 = (i + 1) * Mth.TWO_PI / n;
            float[][] v = {{a0, in, inner}, {a1, in, inner}, {a1, out, outer}, {a0, out, outer}};
            for (float[] q : v) {
                Vec3 p = c.add(s.scale(Mth.cos(q[0]) * q[1])).add(u.scale(Mth.sin(q[0]) * q[1]));
                b.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(red, green, blue, Mth.clamp(q[2], 0, 1)).endVertex();
            }
        }
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float s = py / 15f, l = px / 15f;
        c.max(new Vector3f(0.86f, 0.88f, 1.0f).mul(0.42f + 0.50f * s));
        c.max(new Vector3f(1.0f, 0.92f, 0.84f).mul(0.42f + 0.58f * l));
        c.min(new Vector3f(1, 1, 1));
    }

    private static void dome(BufferBuilder b, Matrix4f m, float[] ring, int i, int sides) {
        double up = Math.toRadians(ring[0]), a = Math.PI * 2 * i / sides;
        b.vertex(m, (float) (Math.cos(a) * Math.cos(up)) * FAR, (float) Math.sin(up) * FAR, (float) (Math.sin(a) * Math.cos(up)) * FAR).color(ring[1], ring[2], ring[3], 1).endVertex();
    }
}
