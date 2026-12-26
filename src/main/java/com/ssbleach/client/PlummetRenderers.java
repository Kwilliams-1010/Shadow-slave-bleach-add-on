package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Omoshi;
import com.ssbleach.hollow.Tethered;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** How the chained dead and the giant at the bottom move. */
final class PlummetRenderers {
    private static final String[] SIDES = {"right", "left"};

    private PlummetRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Slow to start and very quick at the end, like something heavy. */
    private static float drop(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * k;
    }

    static final class Chained extends Base<Tethered> {
        Chained(EntityRendererProvider.Context c) {
            super(c, new Body<>("tethered") {
                @Override
                void move(Tethered e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.6f, breath = Mth.sin(age * 0.055f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), ra = m.bone("right_arm"), la = m.bone("left_arm"), rf = m.bone("right_fore"), lf = m.bone("left_fore"), chain = m.bone("chain"), ball = m.bone("ball");
                    for (int s = 0; s < 2; s++) { // the left leg drags
                        float p = w + s * Mth.PI, k = s == 0 ? 1 : 0.6f;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.55f * speed * k;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.6f * speed * k;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.2f * speed * k;
                    }
                    root.y = -Math.abs(Mth.sin(w)) * 0.7f * speed;
                    root.zRot = Mth.sin(w) * 0.05f * speed;
                    chest.xRot = 0.16f + 0.08f * speed + breath * 0.02f;
                    chest.zRot = 0.07f;
                    chest.yRot = Mth.sin(w) * 0.08f * speed;
                    head.xRot = 0.1f + pitch * 0.6f;
                    head.yRot = yaw * 0.7f;
                    ra.xRot = 0.1f + Mth.sin(w + Mth.PI) * 0.12f * speed;
                    la.xRot = Mth.sin(w) * 0.35f * speed - 0.1f;
                    ra.zRot = -0.16f;
                    la.zRot = 0.10f + breath * 0.01f;
                    rf.xRot = -0.3f;
                    lf.xRot = -0.35f;
                    m.bone("tail").xRot = -0.16f + 0.25f * speed;
                    m.bone("tail").zRot = Mth.sin(age * 0.05f) * 0.05f;
                    m.bone("rag").xRot = 0.05f * speed;
                    boolean hang = true;
                    switch (e.state()) {
                        case SMASH -> { // up over its head in both hands, and down
                            float up = ease(t, 0, Tethered.SMASH_HIT - 5), down = drop(t, Tethered.SMASH_HIT - 5, Tethered.SMASH_HIT), back = 1 - ease(t, Tethered.SMASH_HIT + 8, Tethered.SMASH);
                            float k = up * back, a = Mth.lerp(down, -2.75f, -0.75f);
                            ra.xRot = Mth.lerp(k, ra.xRot, a);
                            la.xRot = Mth.lerp(k, la.xRot, a);
                            ra.zRot = Mth.lerp(k, ra.zRot, 0.18f);
                            la.zRot = Mth.lerp(k, la.zRot, -0.18f);
                            rf.xRot = Mth.lerp(k, rf.xRot, -0.5f + 0.4f * down);
                            lf.xRot = Mth.lerp(k, lf.xRot, -0.5f + 0.4f * down);
                            chest.xRot = Mth.lerp(k, chest.xRot, -0.3f + 0.95f * down);
                            head.xRot = Mth.lerp(k, head.xRot, 0.3f - 0.5f * down);
                            m.bone("right_thigh").xRot = -0.45f * down * k;
                            m.bone("left_thigh").xRot = 0.35f * down * k;
                            chain.xRot = Mth.lerp(k, 0, Mth.lerp(down, 1.2f, -0.9f));
                            hang = k < 0.05f;
                        }
                        case SWING -> { // round and round its body
                            float up = ease(t, 0, Tethered.SWING_FROM) * (1 - ease(t, Tethered.SWING_TO + 2, Tethered.SWING)), turn = ease(t, Tethered.SWING_FROM, Tethered.SWING_TO) * Mth.TWO_PI;
                            root.yRot = (0.7f * up - turn) * (t > Tethered.SWING_TO + 2 ? 0 : 1);
                            ra.zRot = Mth.lerp(up, ra.zRot, -1.45f);
                            ra.xRot *= 1 - up;
                            rf.xRot *= 1 - up;
                            chain.zRot = -0.15f * up;
                            la.zRot = Mth.lerp(up, la.zRot, 0.5f);
                            hang = up < 0.05f;
                        }
                        case FLING -> {
                            float back = ease(t, 0, Tethered.FLING_LET_GO - 4), out = drop(t, Tethered.FLING_LET_GO - 4, Tethered.FLING_LET_GO), k = 1 - ease(t, Tethered.FLING - 6, Tethered.FLING);
                            ra.xRot = Mth.lerp(k * back, ra.xRot, Mth.lerp(out, 0.9f, -1.5f));
                            rf.xRot = Mth.lerp(k * back, rf.xRot, Mth.lerp(out, -0.9f, -0.05f));
                            chest.yRot = k * Mth.lerp(out, 0.6f * back, -0.4f);
                            chest.xRot += 0.15f * out * k;
                            m.bone("left_thigh").xRot = -0.35f * out * k;
                            m.bone("right_thigh").xRot = 0.3f * out * k;
                            chain.scale = t >= Tethered.FLING_LET_GO ? 0.001f : 1; // it's out there
                        }
                        case HAUL -> {
                            float pull = 0.5f + 0.5f * Mth.sin(t * 0.55f);
                            ra.xRot = -1.3f + 0.5f * pull;
                            la.xRot = -1.3f + 0.5f * (1 - pull);
                            ra.zRot = 0.1f;
                            la.zRot = -0.1f;
                            rf.xRot = -0.3f - 1.1f * pull;
                            lf.xRot = -0.3f - 1.1f * (1 - pull);
                            chest.xRot = -0.18f;
                            m.bone("right_thigh").xRot = -0.4f;
                            m.bone("left_thigh").xRot = 0.3f;
                            chain.scale = 0.001f;
                        }
                        case FALLEN, RISING -> {
                            float k = e.state() == Tethered.Move.FALLEN ? ease(t, 0, 9) : 1 - ease(t, 0, Tethered.RISING), shake = e.state() == Tethered.Move.FALLEN ? ease(t, Tethered.FALLEN - 18, Tethered.FALLEN) : k;
                            root.y = 9.5f * k;
                            root.xRot = 0.15f * k;
                            m.bone("right_thigh").xRot = -1.35f * k;
                            m.bone("left_thigh").xRot = -0.55f * k;
                            m.bone("right_shin").xRot = 1.9f * k;
                            m.bone("left_shin").xRot = 1.75f * k;
                            chest.xRot = Mth.lerp(k, chest.xRot, 0.95f + Mth.sin(age * 1.7f) * 0.03f * shake);
                            head.xRot = Mth.lerp(k, head.xRot, 0.55f - 0.5f * shake);
                            ra.xRot = Mth.lerp(k, ra.xRot, -0.85f);
                            la.xRot = Mth.lerp(k, la.xRot, -0.95f);
                            rf.xRot = lf.xRot = -0.15f;
                            m.bone("rag").xRot = -0.4f * k;
                        }
                        default -> { }
                    }
                    if (hang) { // it always hangs straight down, and swings a little
                        chain.xRot = -(ra.xRot + rf.xRot + chest.xRot + root.xRot) + Mth.sin(age * 0.09f) * 0.05f + Mth.sin(w) * 0.2f * speed;
                        chain.zRot = -(ra.zRot + chest.zRot) + Mth.sin(age * 0.07f) * 0.04f;
                        chain.y = -3 - Math.max(0, root.y) * 0.4f; // held up off the ground
                        if (root.y > 2) {
                            chain.scale = Math.max(0.55f, 1 - root.y * 0.05f);
                        }
                    }
                    ball.yRot = age * 0.01f;
                }
            }, 0.7f);
        }

        @Override
        protected void scale(Tethered e, PoseStack pose, float partial) {
            pose.scale(1.14f, 1.14f, 1.14f);
        }

        @Override
        protected int getBlockLightLevel(Tethered e, BlockPos pos) {
            return Math.max(8, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(Tethered e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(2));
        }
    }

    static final class Giant extends Base<Omoshi> {
        /** How much bigger than it was made, how far it's sunk, and the arm's two lengths, all in blocks. */
        private static final float BIG = 3.2f, SUNK = 1.5f, UPPER = 28 * BIG / 16, LOWER = 34 * BIG / 16, SHOULDER_X = 18.5f * BIG / 16, SHOULDER_Y = 39 * BIG / 16 - SUNK;

        /** Bends an arm so that its fist is at this place: out in front, to the side (outwards), and up. */
        private static void put(SkinnedMesh m, int s, float ahead, float out, float up, float lean, float k) {
            float fx = 15 * BIG / 16; // the shoulder goes with the chest
            float sy = SHOULDER_Y - fx * (1 - Mth.cos(lean)), sz = fx * Mth.sin(lean), dz = ahead - sz, dx = out - SHOULDER_X, dy = sy - up;
            float flat = Mth.sqrt(dz * dz + dx * dx), far = Mth.clamp(Mth.sqrt(flat * flat + dy * dy), 2, UPPER + LOWER - 0.02f), down = (float) Mth.atan2(flat, dy);
            float a = (float) Math.acos(Mth.clamp((UPPER * UPPER + far * far - LOWER * LOWER) / (2 * UPPER * far), -1, 1)), b = Mth.PI - (float) Math.acos(Mth.clamp((UPPER * UPPER + LOWER * LOWER - far * far) / (2 * UPPER * LOWER), -1, 1));
            Bone arm = m.bone(SIDES[s] + "_arm"), fore = m.bone(SIDES[s] + "_fore");
            float turn = (float) Mth.atan2(-dx, dz) * (s == 0 ? 1 : -1);
            arm.xRot = Mth.lerp(k, arm.xRot, -(down + a) - lean);
            arm.yRot = Mth.lerp(k, arm.yRot, turn);
            arm.zRot *= 1 - k;
            fore.xRot = Mth.lerp(k, fore.xRot, b);
            fore.zRot *= 1 - k;
        }

        Giant(EntityRendererProvider.Context c) {
            super(c, new Body<>("omoshi") {
                @Override
                void move(Omoshi e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, breath = Mth.sin(age * 0.04f), lean = 0.10f + breath * 0.015f;
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), heart = m.bone("heart"), waist = m.bone("waist");
                    int s = e.side(), o = 1 - s;
                    heart.zRot = Mth.sin(age * 0.06f) * 0.10f;
                    heart.xRot = Mth.sin(age * 0.047f) * 0.06f;
                    head.xRot = 0.12f + pitch * 0.35f;
                    head.yRot = yaw * 0.6f;
                    // at rest it leans on its fists
                    switch (e.state()) {
                        case RISE -> {
                            float k = 1 - ease(t, 4, Omoshi.RISE - 8);
                            root.y = 62 * k;
                            lean += 0.4f * k;
                            chest.xRot = lean;
                            rest(m, 0, lean, age, 1);
                            rest(m, 1, lean, age, 1);
                            head.xRot += 0.5f * k;
                        }
                        case SLAM -> {
                            float up = ease(t, 0, Omoshi.SLAM_HIT - 8), down = drop(t, Omoshi.SLAM_HIT - 7, Omoshi.SLAM_HIT), back = ease(t, Omoshi.SLAM_FREE, Omoshi.SLAM), pull = t > Omoshi.SLAM_HIT + 10 && t < Omoshi.SLAM_FREE ? Mth.sin(age * 0.9f) * 0.02f : 0;
                            lean += (-0.18f * up + 0.60f * down) * (1 - back) + pull;
                            chest.xRot = lean;
                            chest.yRot = (s == 0 ? 1 : -1) * (0.22f * up - 0.30f * down) * (1 - back);
                            rest(m, o, lean, age, 1);
                            rest(m, s, lean, age, 1);
                            put(m, s, Mth.lerp(up, 5.6f, 3.2f), Mth.lerp(up, 4.2f, 3.8f), Mth.lerp(up, 1.1f, 12.5f), lean, 1 - Math.max(down, back));
                            if (down > 0) {
                                put(m, s, e.reach(), 0.4f, 1.15f, lean, down * (1 - back));
                            }
                            head.xRot += 0.2f * down * (1 - back);
                        }
                        case SWEEP -> {
                            float k = ease(t, 0, Omoshi.SWEEP_FROM - 4) * (1 - ease(t, Omoshi.SWEEP_TO + 4, Omoshi.SWEEP)), a = Omoshi.swing(t) * Mth.DEG_TO_RAD * (s == 0 ? 1 : 1);
                            lean += 0.42f * k;
                            chest.xRot = lean;
                            waist.yRot = (s == 0 ? 1 : -1) * a * 0.45f * k;
                            rest(m, o, lean, age, 1);
                            rest(m, s, lean, age, 1);
                            float left = a * 0.55f;
                            put(m, s, 10.4f * Mth.cos(left), 10.4f * Mth.sin(left), 1.0f, lean, k);
                        }
                        case RAIN -> { // hauls on the chains above it
                            float k = ease(t, 0, 12) * (1 - ease(t, Omoshi.RAIN - 14, Omoshi.RAIN)), pull = Mth.sin(t * 0.52f);
                            lean += -0.22f * k;
                            chest.xRot = lean;
                            rest(m, 0, lean, age, 1);
                            rest(m, 1, lean, age, 1);
                            put(m, 0, 2.4f, 5, 14.5f + 2.2f * pull, lean, k);
                            put(m, 1, 2.4f, 5, 14.5f - 2.2f * pull, lean, k);
                            head.xRot -= 0.5f * k;
                        }
                        case HEAVY -> {
                            float k = ease(t, 0, Omoshi.HEAVY_FROM) * (1 - ease(t, Omoshi.HEAVY_TO + 6, Omoshi.HEAVY)), burst = ease(t, Omoshi.HEAVY_TO - 2, Omoshi.HEAVY_TO + 3) * k;
                            lean += -0.12f * k + 0.25f * burst;
                            chest.xRot = lean;
                            rest(m, 0, lean, age, 1);
                            rest(m, 1, lean, age, 1);
                            float wide = 8.5f - 5 * ease(t, Omoshi.HEAVY_FROM, Omoshi.HEAVY_TO) + 6 * burst;
                            put(m, 0, 5.5f, wide, 5.5f, lean, k);
                            put(m, 1, 5.5f, wide, 5.5f, lean, k);
                            heart.scale = 1 + 0.25f * k * ease(t, Omoshi.HEAVY_FROM, Omoshi.HEAVY_TO);
                            heart.zRot += Mth.sin(age * 0.5f) * 0.25f * k;
                            head.xRot -= 0.15f * k;
                        }
                        case TOLL -> {
                            float up = 0, down = 0;
                            for (int hit : Omoshi.TOLLS) {
                                if (t > hit - 24 && t < hit + 6) {
                                    up = ease(t, hit - 22, hit - 7);
                                    down = drop(t, hit - 6, hit);
                                } else if (t >= hit + 6 && t < hit + 12) {
                                    up = down = 1 - ease(t, hit + 6, hit + 12);
                                }
                            }
                            lean += -0.2f * up + 0.55f * down;
                            chest.xRot = lean;
                            rest(m, 0, lean, age, 1);
                            rest(m, 1, lean, age, 1);
                            for (int k = 0; k < 2; k++) {
                                put(m, k, Mth.lerp(down, 3.4f, 7), Mth.lerp(down, 3, 2.4f), Mth.lerp(down, 13, 1.1f), lean, up);
                            }
                        }
                        case DOWN, DYING -> { // folded forward, with its face on the floor
                            float k = e.state() == Omoshi.Move.DYING ? ease(t, 0, 40) : ease(t, 4, 24) * (1 - ease(t, Omoshi.DOWN - 22, Omoshi.DOWN));
                            waist.xRot = 0.42f * k;
                            chest.xRot = Mth.lerp(k, lean, 0.92f);
                            rest(m, 0, lean, age, 1 - k);
                            rest(m, 1, lean, age, 1 - k);
                            for (int q = 0; q < 2; q++) {
                                m.bone(SIDES[q] + "_arm").xRot = Mth.lerp(k, m.bone(SIDES[q] + "_arm").xRot, -1.75f);
                                m.bone(SIDES[q] + "_arm").zRot = (q == 0 ? -1 : 1) * 0.75f * k;
                                m.bone(SIDES[q] + "_fore").xRot = Mth.lerp(k, m.bone(SIDES[q] + "_fore").xRot, -0.5f);
                            }
                            head.xRot = Mth.lerp(k, head.xRot, -0.62f);
                            head.yRot *= 1 - k;
                            if (e.state() == Omoshi.Move.DYING) {
                                m.bone("shackle").y = -7 * ease(t, 30, 38); // the lock opens
                                m.bone("shackle").zRot = 0.35f * ease(t, 34, 48);
                                root.y = 58 * ease(t, 58, Omoshi.DYING);
                            }
                        }
                        default -> {
                            chest.xRot = lean;
                            rest(m, 0, lean, age, 1);
                            rest(m, 1, lean, age, 1);
                        }
                    }
                }
            }, 0);
        }

        private static void rest(SkinnedMesh m, int s, float lean, float age, float k) {
            put(m, s, 5.6f, 5.4f, 1.1f, lean + Mth.sin(age * 0.04f) * 0.004f, k);
        }

        @Override
        protected void scale(Omoshi e, PoseStack pose, float partial) {
            pose.scale(BIG, BIG, BIG);
            pose.translate(0, SUNK / BIG, 0);
        }

        @Override
        protected float getFlipDegrees(Omoshi e) {
            return 0;
        }

        @Override
        protected int getBlockLightLevel(Omoshi e, BlockPos pos) {
            return 12;
        }

        @Override
        protected boolean isShaking(Omoshi e) {
            return false;
        }

        @Override
        public boolean shouldRender(Omoshi e, Frustum f, double x, double y, double z) {
            return true;
        }
    }
}
