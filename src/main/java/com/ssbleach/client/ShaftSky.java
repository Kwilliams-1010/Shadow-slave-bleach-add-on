package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** No sky: smoke, dark at the top and lit from underneath. */
final class ShaftSky extends DimensionSpecialEffects {
    ShaftSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        var p = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double deep = net.minecraft.util.Mth.clamp((190 - p.y) / 130, 0, 1);
        return new Vec3(0.10 + 0.30 * deep, 0.075 + 0.085 * deep, 0.095 - 0.045 * deep);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        return true;
    }

    /** Dim, and everything that shines is orange. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
float b = px / 15f, deep = (float) net.minecraft.util.Mth.clamp((190 - net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y) / 130, 0, 1);
        c.set(0.56f + 0.16f * deep + b * 0.66f, 0.50f + 0.01f * deep + b * 0.52f, 0.53f - 0.10f * deep + b * 0.30f);
        c.min(new Vector3f(1, 1, 1));
    }
}
