package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** No sky at all: dark blue haze between the trunks. */
final class ForestSky extends DimensionSpecialEffects {
    ForestSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.082, 0.106, 0.165); // always: without this it flashes daylight blue until the ground has loaded
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return true;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        return true;
    }

    /** Dark, but never so dark that you can't find a trunk to hide behind. Crystal light is blue. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float b = px / 15f;
        c.set(0.21f + b * b * 0.62f, 0.245f + b * b * 0.78f, 0.33f + b * (0.35f + 0.65f * b) * 0.85f);
        c.min(new Vector3f(1, 1, 1));
    }
}
