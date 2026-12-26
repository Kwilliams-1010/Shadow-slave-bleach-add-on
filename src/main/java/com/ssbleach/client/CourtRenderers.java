package com.ssbleach.client;

import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Countsworn;
import com.ssbleach.hollow.Kazoe;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** How the soldiers of the Court of Zero move, and the one they serve. */
final class CourtRenderers {
    private static final String[] SIDES = {"right", "left"};

    private CourtRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    static final class Soldier extends Base<Countsworn> {
        Soldier(EntityRendererProvider.Context c) {
            super(c, new Body<>("countsworn") {
                @Override
                void move(Countsworn e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.62f, breath = Mth.sin(age * 0.08f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), arm = m.bone("right_arm"), fore = m.bone("right_fore");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.62f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.75f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.2f * speed;
                    }
                    root.y = -Math.abs(Mth.sin(w)) * 0.9f * speed;
                    chest.xRot = 0.07f * speed + breath * 0.015f;
                    chest.yRot = Mth.sin(w) * 0.08f * speed;
                    m.bone("head").yRot = yaw * 0.85f - chest.yRot;
                    m.bone("head").xRot = pitch * 0.7f;
                    m.bone("coat").xRot = 0.32f * speed + Mth.sin(w * 2) * 0.05f * speed + breath * 0.012f;
                    m.bone("left_arm").xRot = Mth.sin(w) * 0.45f * speed;
                    m.bone("left_arm").zRot = -0.05f - breath * 0.01f;
                    m.bone("left_fore").xRot = -0.12f - 0.3f * speed;
                    boolean ready = e.getTarget() != null || e.isAggressive();
                    arm.xRot = -0.22f - 0.12f * speed + breath * 0.01f;
                    fore.xRot = -0.35f;
                    float tip = ready || speed > 0.2f ? 0.30f : 0.02f; // how far the glaive leans forward
                    switch (e.state()) {
                        case SWEEP -> {
                            float back = ease(t, 0, Countsworn.SWEEP_HIT - 3), cut = ease(t, Countsworn.SWEEP_HIT - 3, Countsworn.SWEEP_HIT + 3), k = back * (1 - ease(t, Countsworn.SWEEP_HIT + 6, Countsworn.SWEEP));
                            chest.yRot = k * (0.95f - 2.0f * cut);
                            root.yRot = k * (0.25f - 0.55f * cut);
                            arm.xRot = Mth.lerp(k, arm.xRot, -1.05f);
                            arm.zRot = -0.3f * k;
                            fore.xRot = Mth.lerp(k, fore.xRot, -0.2f);
                            tip = Mth.lerp(k, tip, 1.5f);
                            m.bone("left_arm").xRot = Mth.lerp(k, m.bone("left_arm").xRot, -0.95f);
                            m.bone("left_arm").yRot = -0.5f * k;
                            root.y += 1.4f * k;
                            m.bone("coat").yRot = -chest.yRot * 0.4f;
                        }
                        case THRUST -> {
                            float back = ease(t, 0, Countsworn.THRUST_HIT - 3), stab = ease(t, Countsworn.THRUST_HIT - 3, Countsworn.THRUST_HIT), k = back * (1 - ease(t, Countsworn.THRUST - 10, Countsworn.THRUST));
                            arm.xRot = Mth.lerp(k, arm.xRot, 0.75f - 2.15f * stab);
                            fore.xRot = Mth.lerp(k, fore.xRot, -1.5f + 1.45f * stab);
                            tip = Mth.lerp(k, tip, 1.55f);
                            chest.yRot = k * (0.55f - 0.95f * stab);
                            chest.xRot += 0.35f * stab * k;
                            m.bone("left_arm").xRot = Mth.lerp(k, m.bone("left_arm").xRot, -1.1f + 1.6f * stab);
                            m.bone("right_thigh").xRot = 0.5f * stab * k;
                            m.bone("left_thigh").xRot = -0.65f * stab * k;
                            m.bone("left_shin").xRot = 0.5f * stab * k;
                            root.y += 2.4f * stab * k;
                        }
                        case GATHER, FIRE -> {
                            float k = e.state() == Countsworn.Move.GATHER ? ease(t, 0, 8) : 1 - ease(t, Countsworn.FIRE - 3, Countsworn.FIRE);
                            m.bone("left_arm").xRot = Mth.lerp(k, m.bone("left_arm").xRot, -1.5f + pitch * 0.6f);
                            m.bone("left_fore").xRot *= 1 - k;
                            chest.yRot = -0.45f * k;
                            m.bone("head").yRot += 0.45f * k;
                            if (e.state() == Countsworn.Move.FIRE) {
                                m.bone("left_arm").xRot += Mth.sin(age * 2.4f) * 0.02f;
                                chest.xRot -= 0.12f * k;
                            }
                        }
                        case PARRY -> {
                            float k = ease(t, 0, 2) * (1 - ease(t, 5, Countsworn.PARRY));
                            arm.xRot = Mth.lerp(k, arm.xRot, -1.2f);
                            arm.zRot = 0.45f * k;
                            fore.xRot = Mth.lerp(k, fore.xRot, -0.5f);
                            tip = Mth.lerp(k, tip, -0.12f);
                            m.bone("right_hand").zRot = 0.55f * k;
                            chest.xRot -= 0.15f * k;
                            root.xRot = -0.1f * k;
                        }
                        default -> { }
                    }
                    m.bone("right_hand").xRot = tip - arm.xRot - fore.xRot - chest.xRot - root.xRot;
                }
            }, 0.5f);
        }

        @Override
        protected int getBlockLightLevel(Countsworn e, net.minecraft.core.BlockPos pos) {
            return Math.max(10, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(Countsworn e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(2));
        }
    }

    static final class Keeper extends Base<Kazoe> {
        Keeper(EntityRendererProvider.Context c) {
            super(c, new Body<>("kazoe") {
                @Override
                void move(Kazoe e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, bob = Mth.sin(age * 0.07f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), halo = m.bone("halo"), ra = m.bone("right_arm"), la = m.bone("left_arm"), glass = m.bone("glass");
                    var v = e.getDeltaMovement();
                    float yr = e.yBodyRot * Mth.DEG_TO_RAD, ahead = (float) (-v.x * Mth.sin(yr) + v.z * Mth.cos(yr)), across = (float) (v.x * Mth.cos(yr) + v.z * Mth.sin(yr));
                    ahead = Mth.clamp(ahead * 2, -0.6f, 0.6f);
                    across = Mth.clamp(across * 2, -0.5f, 0.5f);
                    root.y = bob * 1.4f;
                    root.xRot = ahead * 0.5f;
                    root.zRot = across * 0.4f;
                    for (int i = 0; i < 3; i++) {
                        Bone s = m.bone(i == 0 ? "skirt" : "skirt" + (i + 1));
                        s.xRot = ahead * (0.25f + 0.2f * i) + Mth.sin(age * 0.09f - i * 0.8f) * (0.03f + 0.04f * i);
                        s.zRot = across * 0.25f + Mth.sin(age * 0.07f - i * 0.9f) * (0.02f + 0.04f * i);
                    }
                    head.yRot = yaw * 0.7f;
                    head.xRot = pitch * 0.5f - root.xRot * 0.7f;
                    halo.zRot = age * 0.008f;
                    float sway = Mth.sin(age * 0.06f) * 0.05f;
                    ra.xRot = la.xRot = -0.08f + sway;
                    ra.zRot = -0.05f - sway;
                    la.zRot = 0.05f + sway;
                    m.bone("right_low").xRot = m.bone("left_low").xRot = sway * 0.4f;
                    glass.y = sway * 5;
                    int lit = 10;
                    float flare = 1 + 0.08f * Mth.sin(age * 0.3f);
                    switch (e.state()) {
                        case SLASH -> {
                            slash(m, ra, "right", 1, t, 0, Kazoe.SLASH_ONE);
                            slash(m, la, "left", -1, t, Kazoe.SLASH_ONE - 1, Kazoe.SLASH_TWO);
                            root.xRot += 0.2f;
                        }
                        case NEEDLES -> {
                            float k = ease(t, 0, 10);
                            ra.xRot = la.xRot = -1.35f * k;
                            ra.zRot = -0.5f * k;
                            la.zRot = 0.5f * k;
                            m.bone("right_fore").xRot = m.bone("left_fore").xRot = -0.4f * k;
                            chest.xRot = -0.12f * k;
                        }
                        case RAIN -> {
                            float k = ease(t, 0, 7), down = ease(t, 18, 24);
                            ra.xRot = la.xRot = (-2.5f + 1.5f * down) * k;
                            ra.zRot = -0.25f * k;
                            la.zRot = 0.25f * k;
                            head.xRot = (-0.45f + 0.8f * down) * k;
                            chest.xRot = (-0.2f + 0.35f * down) * k;
                        }
                        case STEP -> {
                            float k = Mth.sin(Mth.clamp(t / Kazoe.STEP, 0, 1) * Mth.PI);
                            root.scale = 1 - 0.75f * k;
                            root.y += 14 * k;
                        }
                        case COUNT -> {
                            float k = ease(t, 0, 14), near = Mth.clamp(t / Kazoe.COUNT, 0, 1);
                            lit = 10 - Mth.clamp((int) (t / Kazoe.BEAT), 0, 9);
                            halo.zRot = age * 0.008f + t * t * 0.0012f;
                            ra.xRot = la.xRot = -0.35f * k;
                            ra.zRot = -1.15f * k;
                            la.zRot = 1.15f * k;
                            head.xRot = -0.3f * k;
                            head.yRot *= 1 - k;
                            root.y += Mth.sin(age * (0.6f + near * 1.6f)) * near * 0.6f;
                            flare = 1 + 0.5f * near + 0.12f * Mth.sin(age * 0.9f);
                        }
                        case ZERO -> {
                            float k = ease(t, 0, 3);
                            lit = 0;
                            ra.xRot = la.xRot = -0.35f - 0.9f * k;
                            ra.zRot = -1.15f + 1.3f * k;
                            la.zRot = 1.15f - 1.3f * k;
                            chest.xRot = 0.45f * k;
                        }
                        case SPENT -> {
                            float k = ease(t, 0, 12) * (1 - ease(t, Kazoe.SPENT - 14, Kazoe.SPENT)), pant = Mth.sin(age * 0.25f) * k;
                            lit = Mth.clamp((int) ((t - 14) / (Kazoe.SPENT - 20) * 10), 0, 10);
                            chest.xRot = 0.75f * k + pant * 0.03f;
                            head.xRot = 0.25f * k;
                            head.yRot *= 1 - k;
                            root.y += 5 * k;
                            root.xRot = 0.1f * k;
                            m.bone("skirt").xRot = -0.35f * k;
                            m.bone("skirt2").xRot = 0.5f * k;
                            m.bone("skirt3").xRot = 1.1f * k;
                            ra.xRot = la.xRot = -0.55f * k;
                            halo.zRot = 0.4f * k;
                            halo.xRot = -0.25f * k;
                        }
                        case TURN -> {
                            float k = ease(t, 0, 20);
                            glass.zRot = Mth.PI * k;
                            glass.y -= 3 * Mth.sin(k * Mth.PI);
                            ra.zRot = -0.9f * k;
                            la.zRot = 0.9f * k;
                            head.xRot = 0.4f * k;
                            halo.zRot = -age * 0.05f;
                        }
                        case DYING -> {
                            float k = ease(t, 0, Kazoe.DYING);
                            lit = 10 - (int) (k * 10);
                            head.xRot = 0.5f * k;
                            chest.xRot = 0.5f * k;
                            root.scale = 1 - 0.35f * k * k;
                            root.y += 10 * k * k;
                        }
                        default -> { }
                    }
                    for (int i = 0; i < 10; i++) { // the lights go out one by one, from the top round
                        m.bone("bead" + i).scale = i >= 10 - lit ? flare : 0.05f;
                    }
                }

                private void slash(SkinnedMesh m, Bone arm, String side, float out, float t, float from, float hit) {
                    float up = ease(t, from, hit - 3), cut = ease(t, hit - 3, hit + 1), k = up * (1 - ease(t, hit + 3, hit + 12));
                    arm.xRot = Mth.lerp(k, arm.xRot, -1.7f + 0.95f * cut);
                    arm.yRot = out * k * (0.85f - 1.9f * cut);
                    arm.zRot = Mth.lerp(k, arm.zRot, -out * 0.35f);
                    m.bone(side + "_fore").xRot = -0.4f * k * (1 - cut);
                    m.bone("chest").yRot += out * k * (0.35f - 0.75f * cut);
                }
            }, 0.9f);
        }

        /** It comes apart into light. It doesn't fall over. */
        @Override
        protected float getFlipDegrees(Kazoe e) {
            return 0;
        }

        /** It has its own light. */
        @Override
        protected int getBlockLightLevel(Kazoe e, net.minecraft.core.BlockPos pos) {
            return 15;
        }

        @Override
        public boolean shouldRender(Kazoe e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(3));
        }
    }
}
