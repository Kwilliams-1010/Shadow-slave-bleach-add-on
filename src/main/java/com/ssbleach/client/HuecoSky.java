package com.ssbleach.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.ssbleach.SsBleach;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A night that never ends: black overhead, a pale haze low down, a few stars and one great thin moon. */
final class HuecoSky extends DimensionSpecialEffects {
    private static final ResourceLocation MOON = SsBleach.id("textures/environment/hueco_moon.png");
    private static final float FAR = 100;

    HuecoSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.106, 0.118, 0.173);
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
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        Matrix4f m = pose.last().pose();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        // Rings of colour from below the horizon to straight up.
        float[][] ring = {{-90, 0.055f, 0.06f, 0.10f}, {-6, 0.10f, 0.11f, 0.17f}, {3, 0.17f, 0.19f, 0.28f}, {16, 0.065f, 0.075f, 0.13f}, {42, 0.018f, 0.02f, 0.042f}, {90, 0.004f, 0.005f, 0.014f}};
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int sides = 32;
        for (int k = 0; k < ring.length - 1; k++) {
            for (int i = 0; i < sides; i++) {
                dome(b, m, ring[k], i, sides);
                dome(b, m, ring[k], i + 1, sides);
                dome(b, m, ring[k + 1], i + 1, sides);
                dome(b, m, ring[k + 1], i, sides);
            }
        }
        BufferUploader.drawWithShader(b.end());

        RandomSource r = RandomSource.create(4129);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 420; i++) {
            Vec3 at = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) + 0.12, r.nextGaussian()).normalize();
            float size = 0.09f + r.nextFloat() * r.nextFloat() * 0.24f, bright = 0.35f + 0.5f * r.nextFloat();
            bright *= 0.8f + 0.2f * (float) Math.sin((ticks + partial) * 0.03 + i);
            Vec3 a = at.cross(new Vec3(0.3, 1, 0.2)).normalize().scale(size), c = at.cross(a).normalize().scale(size), p = at.scale(FAR);
            for (int q = 0; q < 4; q++) {
                Vec3 v = p.add(a.scale(q == 0 || q == 3 ? -1 : 1)).add(c.scale(q < 2 ? -1 : 1));
                b.vertex(m, (float) v.x, (float) v.y, (float) v.z).color(0.85f, 0.9f, 1, bright).endVertex();
            }
        }
        BufferUploader.drawWithShader(b.end());

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-35));
        pose.mulPose(Axis.XP.rotationDegrees(48));
        Matrix4f mm = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, MOON);
        float s = 27;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(mm, -s, FAR, -s).uv(0, 0).endVertex();
        b.vertex(mm, s, FAR, -s).uv(1, 0).endVertex();
        b.vertex(mm, s, FAR, s).uv(1, 1).endVertex();
        b.vertex(mm, -s, FAR, s).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(b.end());
        pose.popPose();

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    /** Moonlight: cool and clear enough to see the dunes by, but only out under the sky. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float moon = py / 15f;
        c.max(new Vector3f(0.50f, 0.54f, 0.64f).mul(moon * (0.35f + 0.65f * moon)));
    }

    private static void dome(BufferBuilder b, Matrix4f m, float[] ring, int i, int sides) {
        double up = Math.toRadians(ring[0]), a = Math.PI * 2 * i / sides;
        b.vertex(m, (float) (Math.cos(a) * Math.cos(up)) * FAR, (float) Math.sin(up) * FAR, (float) (Math.sin(a) * Math.cos(up)) * FAR).color(ring[1], ring[2], ring[3], 1).endVertex();
    }
}
