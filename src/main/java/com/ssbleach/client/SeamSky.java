package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** No sky: only cloth, and a violet haze further down the tunnel. */
final class SeamSky extends DimensionSpecialEffects {
    SeamSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.14, 0.085, 0.19); // always: without this it flashes daylight blue until the ground has loaded
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return true;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        return true;
    }

    /** Dim and warm. You can always see where to put your feet. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, Vector3f c) {
        float b = px / 15f;
        c.set(0.40f + b * 0.62f, 0.33f + b * 0.58f, 0.44f + b * 0.60f);
        c.min(new Vector3f(1, 1, 1));
    }
}
