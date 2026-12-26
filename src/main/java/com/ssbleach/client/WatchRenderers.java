package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Meridian;
import com.ssbleach.hollow.Wakeful;
import com.ssbleach.seam.Mender;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** How the archers of the Long Watch, their captain and the Mender move. */
final class WatchRenderers {
    private static final String[] SIDES = {"right", "left"};

    private WatchRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static void legs(SkinnedMesh m, float w, float speed) {
        for (int s = 0; s < 2; s++) {
            float p = w + s * Mth.PI;
            m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.6f * speed;
            m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.75f * speed;
            m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.2f * speed;
        }
    }

    /** Brings the bow up and draws it: aimed is 0 to 1, drawn is how far back the string hand is. */
    private static void archery(SkinnedMesh m, float aimed, float drawn, float pitch) {
        Bone chest = m.bone("chest"), la = m.bone("left_arm"), lf = m.bone("left_fore"), ra = m.bone("right_arm"), rf = m.bone("right_fore");
        chest.yRot = Mth.lerp(aimed, chest.yRot, 0.75f);
        la.xRot = Mth.lerp(aimed, la.xRot, -1.5f + pitch);
        la.yRot = Mth.lerp(aimed, la.yRot, -0.75f);
        la.zRot *= 1 - aimed;
        lf.xRot *= 1 - aimed;
        ra.xRot = Mth.lerp(aimed, ra.xRot, -1.5f + pitch);
        ra.yRot = Mth.lerp(aimed, ra.yRot, -0.95f + 0.75f * drawn);
        rf.xRot = Mth.lerp(aimed, rf.xRot, -0.5f - 1.35f * drawn);
        m.bone("head").yRot -= 0.75f * aimed;
    }

    /** Keeps the bow upright whatever the arm does. */
    private static void upright(SkinnedMesh m, float lean) {
        m.bone("left_hand").xRot = lean - m.bone("left_arm").xRot - m.bone("left_fore").xRot - m.bone("chest").xRot - m.bone("root").xRot;
    }

    static final class Archer extends Base<Wakeful> {
        Archer(EntityRendererProvider.Context c) {
            super(c, new Body<>("wakeful") {
                @Override
                void move(Wakeful e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.64f, breath = Mth.sin(age * 0.07f);
                    Bone root = m.bone("root"), chest = m.bone("chest");
                    legs(m, w, speed);
                    root.y = -Math.abs(Mth.sin(w)) * 0.8f * speed;
                    chest.xRot = 0.05f * speed + breath * 0.012f;
                    chest.yRot = Mth.sin(w) * 0.07f * speed;
                    m.bone("head").yRot = yaw * 0.85f;
                    m.bone("head").xRot = pitch * 0.7f;
                    m.bone("right_arm").xRot = Mth.sin(w + Mth.PI) * 0.4f * speed;
                    m.bone("left_arm").xRot = -0.12f + Mth.sin(w) * 0.15f * speed;
                    m.bone("right_arm").zRot = -0.05f;
                    m.bone("left_arm").zRot = 0.10f;
                    m.bone("right_fore").xRot = -0.15f;
                    m.bone("left_fore").xRot = -0.2f;
                    m.bone("cape").xRot = 0.05f + 0.45f * speed + breath * 0.02f;
                    m.bone("skirt").xRot = 0.05f * speed;
                    switch (e.state()) {
                        case SHOT -> {
                            float k = ease(t, 0, 7) * (1 - ease(t, Wakeful.SHOT - 5, Wakeful.SHOT));
                            archery(m, k, ease(t, 5, Wakeful.DRAW - 3) * (t < Wakeful.DRAW ? 1 : 0), pitch * 0.8f);
                        }
                        case FAN -> {
                            float k = ease(t, 0, 8) * (1 - ease(t, Wakeful.FAN - 6, Wakeful.FAN)), n = t < Wakeful.FAN_FROM ? ease(t, 5, Wakeful.FAN_FROM) : Mth.clamp(((t - Wakeful.FAN_FROM) % 5) / 5, 0, 1);
                            archery(m, k, n * 0.8f, pitch * 0.8f);
                        }
                        case SLIP -> {
                            float k = Mth.sin(Mth.clamp(t / Wakeful.SLIP, 0, 1) * Mth.PI);
                            root.xRot = -0.35f * k;
                            root.y = -2 * k;
                            m.bone("right_thigh").xRot = -0.9f * k;
                            m.bone("left_thigh").xRot = 0.3f * k;
                            m.bone("right_shin").xRot = 0.9f * k;
                            m.bone("cape").xRot = -0.5f * k;
                        }
                        case KICK -> {
                            float k = ease(t, 0, Wakeful.KICK_HIT - 1) * (1 - ease(t, Wakeful.KICK_HIT + 3, Wakeful.KICK));
                            root.xRot = -0.35f * k;
                            m.bone("right_thigh").xRot = -1.7f * k;
                            m.bone("right_shin").xRot = 0.15f * k;
                            m.bone("left_thigh").xRot = 0.35f * k;
                            m.bone("right_arm").xRot = 0.6f * k;
                        }
                        default -> { }
                    }
                    upright(m, e.state() == Wakeful.Move.WATCH ? 0.05f : 0);
                }
            }, 0.45f);
        }

        @Override
        protected int getBlockLightLevel(Wakeful e, net.minecraft.core.BlockPos pos) {
            return Math.max(10, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(Wakeful e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(1.5));
        }
    }

    static final class Captain extends Base<Meridian> {
        Captain(EntityRendererProvider.Context c) {
            super(c, new Body<>("meridian") {
                @Override
                void move(Meridian e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.46f, breath = Mth.sin(age * 0.06f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), ra = m.bone("right_arm"), la = m.bone("left_arm"), rf = m.bone("right_fore"), lf = m.bone("left_fore");
                    legs(m, w, speed * 0.85f);
                    root.y = -Math.abs(Mth.sin(w)) * 1.1f * speed;
                    chest.xRot = 0.05f * speed + breath * 0.012f;
                    chest.yRot = Mth.sin(w) * 0.06f * speed;
                    head.yRot = yaw * 0.8f;
                    head.xRot = pitch * 0.6f;
                    ra.xRot = Mth.sin(w + Mth.PI) * 0.25f * speed - 0.05f;
                    la.xRot = -0.15f + Mth.sin(w) * 0.12f * speed;
                    ra.zRot = -0.10f - breath * 0.01f;
                    la.zRot = 0.14f + breath * 0.01f;
                    rf.xRot = -0.18f;
                    lf.xRot = -0.22f;
                    for (int i = 0; i < 2; i++) {
                        String n = i == 0 ? "" : "2";
                        m.bone("cape" + n).xRot = 0.04f + 0.28f * speed + Mth.sin(age * 0.08f - i) * (0.02f + 0.03f * i);
                        m.bone("cape" + n).zRot = Mth.sin(age * 0.05f - i * 0.8f) * 0.02f * (1 + i);
                        m.bone("skirt" + n).xRot = 0.06f * speed;
                    }
                    switch (e.state()) {
                        case VOLLEY -> {
                            float k = ease(t, 0, 9) * (1 - ease(t, Meridian.VOLLEY - 7, Meridian.VOLLEY)), n = t < Meridian.VOLLEY_FROM ? ease(t, 5, Meridian.VOLLEY_FROM) : Mth.clamp(((t - Meridian.VOLLEY_FROM) % 6) / 6, 0, 1);
                            archery(m, k, n * 0.85f, pitch * 0.8f);
                        }
                        case DRAW -> {
                            float k = ease(t, 0, 10);
                            archery(m, k, ease(t, 6, Meridian.DRAW - 4), pitch * 0.8f);
                            chest.xRot -= 0.06f * k;
                            head.yRot += Mth.sin(age * 2.2f) * 0.01f * k;
                        }
                        case LOOSE -> {
                            float k = 1 - ease(t, 8, Meridian.LOOSE);
                            archery(m, k, 0, pitch * 0.8f);
                            ra.yRot += 0.9f * k;
                        }
                        case MIRROR -> { // the mirror across her body, facing you
                            float k = ease(t, 0, 7) * (1 - ease(t, Meridian.MIRROR - 7, Meridian.MIRROR));
                            ra.xRot = Mth.lerp(k, ra.xRot, -1.15f);
                            ra.yRot = 1.3f * k;
                            rf.xRot = Mth.lerp(k, rf.xRot, -0.25f);
                            chest.yRot = -0.25f * k;
                            head.yRot += 0.25f * k;
                            root.y += 1.6f * k;
                            m.bone("right_thigh").xRot += 0.25f * k;
                            m.bone("left_thigh").xRot -= 0.3f * k;
                        }
                        case SWEEP -> {
                            float k = ease(t, 0, 14) * (1 - ease(t, Meridian.SWEEP - 10, Meridian.SWEEP));
                            ra.xRot = Mth.lerp(k, ra.xRot, -0.3f);
                            la.xRot = Mth.lerp(k, la.xRot, -0.3f);
                            ra.zRot = -1.0f * k;
                            la.zRot = 1.0f * k;
                            head.xRot = 0.05f;
                            head.yRot = 0;
                            head.y = -1.5f * k;
                            head.scale = 1 + 0.10f * k + 0.02f * Mth.sin(age * 0.9f) * k;
                            m.bone("cape").xRot += 0.35f * k;
                        }
                        case BASH -> {
                            float back = ease(t, 0, Meridian.BASH_HIT - 3), push = ease(t, Meridian.BASH_HIT - 3, Meridian.BASH_HIT), k = back * (1 - ease(t, Meridian.BASH_HIT + 5, Meridian.BASH));
                            ra.xRot = Mth.lerp(k, ra.xRot, -0.8f - 0.6f * push);
                            ra.yRot = k * (0.3f + 0.95f * push);
                            chest.yRot = k * (0.55f - 0.95f * push);
                            chest.xRot += 0.25f * push * k;
                            m.bone("left_thigh").xRot = -0.5f * push * k;
                            m.bone("right_thigh").xRot = 0.45f * push * k;
                        }
                        case DAZZLED -> {
                            float k = ease(t, 0, 5) * (1 - ease(t, Meridian.DAZZLED - 14, Meridian.DAZZLED)), sway = Mth.sin(age * 0.16f) * k;
                            chest.xRot = 0.55f * k + sway * 0.05f;
                            head.xRot = 0.55f * k;
                            head.zRot = sway * 0.12f;
                            root.y += 5.5f * k;
                            m.bone("right_thigh").xRot = -1.15f * k;
                            m.bone("right_shin").xRot = 1.35f * k;
                            m.bone("left_thigh").xRot = 0.35f * k;
                            m.bone("left_shin").xRot = 1.1f * k;
                            ra.xRot = Mth.lerp(k, ra.xRot, -2.0f);
                            ra.yRot = 0.5f * k;
                            rf.xRot = Mth.lerp(k, rf.xRot, -1.3f);
                            m.bone("skirt").xRot = -0.35f * k;
                        }
                        case DYING -> {
                            float k = ease(t, 0, 30);
                            root.y += 6 * k;
                            chest.xRot = 0.45f * k;
                            head.xRot = 0.5f * k;
                            m.bone("right_thigh").xRot = m.bone("left_thigh").xRot = -1.0f * k;
                            m.bone("right_shin").xRot = m.bone("left_shin").xRot = 1.6f * k;
                            m.bone("skirt").xRot = -0.3f * k;
                        }
                        default -> { }
                    }
                    upright(m, e.state() == Meridian.Move.STALK ? 0.08f : 0);
                }
            }, 0.7f);
        }

        @Override
        protected float getFlipDegrees(Meridian e) {
            return 0;
        }

        @Override
        protected int getBlockLightLevel(Meridian e, net.minecraft.core.BlockPos pos) {
            return 14;
        }

        @Override
        public boolean shouldRender(Meridian e, Frustum f, double x, double y, double z) {
            return !e.isInvisible() && f.isVisible(e.getBoundingBox().inflate(2.5));
        }
    }

    /** It fills the tunnel, turning slowly, with every hand sewing. */
    static final class Sewing extends EntityRenderer<Mender> {
        private static final ResourceLocation SKIN = SsBleach.id("textures/entity/mender.png"), GLOW = SsBleach.id("textures/entity/mender_glow.png");

        Sewing(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public ResourceLocation getTextureLocation(Mender e) {
            return SKIN;
        }

        @Override
        public void render(Mender e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            SkinnedMesh m = SkinnedMesh.get("mender");
            if (m == null) {
                return;
            }
            float age = e.tickCount + partial;
            m.rest();
            m.bone("wheel").zRot = age * 0.012f;
            m.bone("face").zRot = Mth.sin(age * 0.05f) * 0.25f;
            m.bone("face").z = Mth.sin(age * 0.3f) * 0.8f;
            for (int k = 0; k < 8; k++) {
                float p = age * 0.55f + k * 2.4f, stab = Mth.sin(p);
                m.bone("arm" + k).zRot = Mth.sin(age * 0.11f + k) * 0.12f;
                m.bone("fore" + k).zRot = stab * 0.16f;
                m.bone("fore" + k).z = -Math.max(0, stab) * 5;
                m.bone("hand" + k).zRot = Mth.cos(p) * 0.5f;
                m.bone("hand" + k).z = Math.max(0, -stab) * 5;
            }
            m.bend();
            pose.pushPose();
            pose.scale(-2.35f, -2.35f, 2.35f);
            pose.translate(0, -1.5f, 0);
            m.draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), LightTexture.pack(12, 0), OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            m.draw(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            pose.popPose();
        }
    }
}
