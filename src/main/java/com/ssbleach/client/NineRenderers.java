package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Hitotsu;
import com.ssbleach.hollow.Kudaki;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** How the one who ate them and the one who made them move. */
final class NineRenderers {
    private static final String[] SIDES = {"right", "left"};

    private NineRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static float drop(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * k;
    }

    static final class Many extends Base<Hitotsu> {
        Many(EntityRendererProvider.Context c) {
            super(c, new Body<>("hitotsu") {
                @Override
                void move(Hitotsu e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.42f, breath = Mth.sin(age * 0.05f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), cloak = m.bone("cloak_b"), front = m.bone("front");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI, out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.7f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.8f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.25f * speed;
                        m.bone(SIDES[s] + "_arm").xRot = -Mth.sin(p) * 0.35f * speed;
                        m.bone(SIDES[s] + "_arm").zRot = -out * (0.06f + breath * 0.02f);
                        m.bone(SIDES[s] + "_fore").xRot = -0.18f;
                        // the lower two aren't his, and can't keep still
                        m.bone(SIDES[s] + "_low").xRot = Mth.sin(age * 0.11f + s * 1.7f) * 0.12f;
                        m.bone(SIDES[s] + "_low").yRot = Mth.sin(age * 0.083f + s) * 0.10f;
                        m.bone(SIDES[s] + "_lowfore").xRot = Mth.sin(age * 0.17f + s * 2.4f) * 0.18f - 0.1f;
                    }
                    root.y = -Math.abs(Mth.sin(w)) * 0.8f * speed;
                    chest.xRot = 0.10f + 0.12f * speed + breath * 0.02f;
                    chest.yRot = Mth.sin(w) * 0.07f * speed;
                    head.yRot = yaw * 0.8f;
                    head.xRot = pitch * 0.7f - 0.05f;
                    cloak.xRot = 0.10f + 0.38f * speed + breath * 0.025f - chest.xRot * 0.7f;
                    front.xRot = Math.min(m.bone("right_thigh").xRot, m.bone("left_thigh").xRot) * 0.85f - 0.03f;
                    switch (e.state()) {
                        case RISE -> { // off the seat
                            float k = 1 - ease(t, 14, Hitotsu.RISE - 6);
                            kneel(m, k, 1);
                            head.xRot += 0.5f * k;
                            arms(m, k, -0.7f, 0.1f, -0.5f);
                        }
                        case CLAWS -> {
                            for (int i = 0; i < 3; i++) {
                                int hit = Hitotsu.HITS[i], from = i == 0 ? 0 : Hitotsu.HITS[i - 1] + 3;
                                float up = ease(t, from, hit - 4), down = drop(t, hit - 4, hit + 1), k = up * (1 - ease(t, hit + 4, hit + (i == 2 ? 12 : 8)));
                                if (k <= 0) {
                                    continue;
                                }
                                for (int s = 0; s < 2; s++) {
                                    if (i < 2 && s != i) {
                                        continue;
                                    }
                                    float out = s == 0 ? 1 : -1;
                                    Bone arm = m.bone(SIDES[s] + "_arm"), fore = m.bone(SIDES[s] + "_fore");
                                    arm.xRot = Mth.lerp(k, arm.xRot, Mth.lerp(down, i == 2 ? -2.9f : -2.2f, -0.75f));
                                    arm.yRot = -out * k * Mth.lerp(down, -0.6f, 0.7f);
                                    fore.xRot = Mth.lerp(k, fore.xRot, Mth.lerp(down, -0.9f, -0.15f));
                                    m.bone(SIDES[s] + "_low").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_low").xRot, Mth.lerp(down, 0.7f, -0.9f));
                                }
                                chest.xRot += k * Mth.lerp(down, -0.2f, 0.3f);
                                chest.yRot += i == 2 ? 0 : (i == 0 ? 1 : -1) * k * Mth.lerp(down, 0.55f, -0.6f);
                                cloak.xRot += 0.22f * k * down;
                                m.bone("right_thigh").xRot = -0.55f * k * down;
                                m.bone("left_thigh").xRot = 0.45f * k * down;
                            }
                        }
                        case LEAP -> {
                            float crouch = ease(t, 0, 9) * (1 - ease(t, 10, 14)), air = ease(t, 11, 16) * (1 - ease(t, Hitotsu.LEAP_HIT - 2, Hitotsu.LEAP_HIT + 1)), land = ease(t, Hitotsu.LEAP_HIT - 2, Hitotsu.LEAP_HIT + 1) * (1 - ease(t, Hitotsu.LEAP_HIT + 8, Hitotsu.LEAP));
                            kneel(m, Math.max(crouch * 0.7f, land), 0.8f);
                            arms(m, air, -2.8f, 0.5f, -0.5f);
                            arms(m, land, -0.8f, 0.35f, -0.2f);
                            m.bone("right_thigh").xRot = Mth.lerp(air, m.bone("right_thigh").xRot, -0.9f);
                            m.bone("right_shin").xRot = Mth.lerp(air, m.bone("right_shin").xRot, 1.3f);
                            m.bone("left_thigh").xRot = Mth.lerp(air, m.bone("left_thigh").xRot, 0.3f);
                            cloak.xRot += 1.1f * air;
                            chest.xRot += 0.35f * land;
                        }
                        case FACES -> { // reaches behind him for them
                            float k = ease(t, 0, 10) * (1 - ease(t, Hitotsu.FACES - 8, Hitotsu.FACES)), throwing = t > Hitotsu.FACES_FROM ? 0.5f + 0.5f * Mth.sin(t * 1.57f) : 0;
                            for (int s = 0; s < 2; s++) {
                                Bone arm = m.bone(SIDES[s] + "_arm");
                                float mine = s == 0 ? throwing : 1 - throwing;
                                arm.xRot = Mth.lerp(k, arm.xRot, t < Hitotsu.FACES_FROM ? -3.3f : Mth.lerp(mine, -3.2f, -1.1f));
                                arm.zRot = Mth.lerp(k, arm.zRot, (s == 0 ? 1 : -1) * 0.25f);
                                m.bone(SIDES[s] + "_fore").xRot = Mth.lerp(k, -0.18f, -1.1f + mine);
                            }
                            cloak.xRot += 0.25f * k + 0.06f * Mth.sin(age * 0.9f) * k;
                        }
                        case CERO -> {
                            float k = ease(t, 0, 16) * (1 - ease(t, Hitotsu.CERO_TO, Hitotsu.CERO)), kick = t > Hitotsu.CERO_FROM && t < Hitotsu.CERO_TO ? Mth.sin(t * 2.1f) * 0.025f : 0;
                            for (int s = 0; s < 2; s++) { // hands on the ground, more or less
                                float out = s == 0 ? 1 : -1;
                                m.bone(SIDES[s] + "_arm").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_arm").xRot, -0.35f);
                                m.bone(SIDES[s] + "_arm").zRot = Mth.lerp(k, m.bone(SIDES[s] + "_arm").zRot, -out * 0.9f);
                                m.bone(SIDES[s] + "_fore").zRot = out * 0.5f * k;
                            }
                            kneel(m, 0.45f * k, 0.5f);
                            chest.xRot += 0.25f * k + kick;
                            head.xRot += -0.2f * k + kick * 2;
                            cloak.xRot += 0.35f * k + Math.abs(kick) * 4;
                        }
                        case CALL -> {
                            float k = ease(t, 0, 14);
                            kneel(m, k, 1);
                            arms(m, k, -1.0f + 0.08f * Mth.sin(age * 0.2f), 0.85f, -0.4f);
                            head.xRot = Mth.lerp(k, head.xRot, -0.7f + 0.05f * Mth.sin(age * 0.35f));
                            chest.xRot = Mth.lerp(k, chest.xRot, -0.12f);
                        }
                        case STARVE -> {
                            float k = ease(t, 0, 12) * (1 - ease(t, Hitotsu.STARVE - 14, Hitotsu.STARVE)), shake = Mth.sin(age * 1.4f) * 0.025f * k;
                            kneel(m, k, 1);
                            arms(m, k, -0.95f, 0.15f, -0.2f);
                            chest.xRot = Mth.lerp(k, chest.xRot, 0.85f) + shake;
                            head.xRot = Mth.lerp(k, head.xRot, 0.5f);
                            for (int s = 0; s < 2; s++) {
                                m.bone(SIDES[s] + "_low").xRot += 0.8f * k;
                            }
                        }
                        case CROWD -> {
                            float k = ease(t, 0, 9) * (1 - ease(t, 58, Hitotsu.CROWD));
                            arms(m, k, -2.9f, 0.55f, -0.1f);
                            for (int s = 0; s < 2; s++) {
                                m.bone(SIDES[s] + "_low").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_low").xRot, -1.3f);
                            }
                            head.xRot -= 0.35f * k;
                            chest.xRot -= 0.25f * k;
                            cloak.xRot += 0.5f * k + 0.08f * Mth.sin(age * 0.6f) * k;
                        }
                        case DYING -> {
                            float k = ease(t, 0, 22), gone = ease(t, 40, Hitotsu.DYING);
                            kneel(m, k, 1);
                            arms(m, k, -0.2f, 0.2f, -0.1f);
                            chest.xRot = Mth.lerp(k, chest.xRot, 0.35f + 0.5f * gone);
                            head.xRot = Mth.lerp(k, head.xRot, -0.4f + 0.9f * gone);
                            cloak.scale = 1 - 0.85f * gone; // they've gone home
                        }
                        default -> { }
                    }
                }

                /** Down on one knee. */
                private void kneel(SkinnedMesh m, float k, float deep) {
                    k *= deep;
                    m.bone("root").y = Mth.lerp(k, m.bone("root").y, 8.4f);
                    m.bone("right_thigh").xRot = Mth.lerp(k, m.bone("right_thigh").xRot, -1.45f);
                    m.bone("right_shin").xRot = Mth.lerp(k, m.bone("right_shin").xRot, 1.5f);
                    m.bone("left_thigh").xRot = Mth.lerp(k, m.bone("left_thigh").xRot, -0.12f);
                    m.bone("left_shin").xRot = Mth.lerp(k, m.bone("left_shin").xRot, 1.55f);
                    m.bone("left_foot").xRot = Mth.lerp(k, m.bone("left_foot").xRot, 0.3f);
                    m.bone("front").xRot = Mth.lerp(k, m.bone("front").xRot, -0.75f);
                    m.bone("cloak_b").xRot = Mth.lerp(k, m.bone("cloak_b").xRot, 0.42f);
                }

                private void arms(SkinnedMesh m, float k, float up, float wide, float bent) {
                    for (int s = 0; s < 2; s++) {
                        float out = s == 0 ? 1 : -1;
                        Bone arm = m.bone(SIDES[s] + "_arm"), fore = m.bone(SIDES[s] + "_fore");
                        arm.xRot = Mth.lerp(k, arm.xRot, up);
                        arm.zRot = Mth.lerp(k, arm.zRot, -out * wide);
                        fore.xRot = Mth.lerp(k, fore.xRot, bent);
                    }
                }
            }, 0.9f);
        }

        @Override
        protected void scale(Hitotsu e, PoseStack pose, float partial) {
            float k = 1.75f + 0.025f * e.fed(); // bigger, the more of them got there
            pose.scale(k, k, k);
        }

        @Override
        protected float getFlipDegrees(Hitotsu e) {
            return 0;
        }

        @Override
        protected int getBlockLightLevel(Hitotsu e, BlockPos pos) {
            return Math.max(10, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(Hitotsu e, Frustum f, double x, double y, double z) {
            return true;
        }
    }

    static final class Maker extends Base<Kudaki> {
        Maker(EntityRendererProvider.Context c) {
            super(c, new Body<>("kudaki") {
                @Override
                void move(Kudaki e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, breath = Mth.sin(age * 0.045f), go = Mth.clamp((float) e.getDeltaMovement().horizontalDistance() * 3, 0, 1);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), face = m.bone("face"), skirt = m.bone("skirt"), hang = m.bone("hang");
                    head.yRot = yaw * 0.7f;
                    head.xRot = pitch * 0.6f;
                    face.scale = 1 + 0.02f * breath;
                    chest.xRot = 0.06f + breath * 0.015f + 0.12f * go;
                    skirt.xRot = 0.05f + 0.22f * go + breath * 0.03f;
                    hang.xRot = 0.10f + 0.25f * go + Mth.sin(age * 0.06f - 1) * 0.06f;
                    hang.zRot = Mth.sin(age * 0.05f) * 0.04f;
                    for (int s = 0; s < 2; s++) {
                        float out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_arm").xRot = -0.12f + Mth.sin(age * 0.05f + s) * 0.04f;
                        m.bone(SIDES[s] + "_arm").zRot = -out * (0.10f + 0.02f * breath);
                        m.bone(SIDES[s] + "_fore").xRot = -0.28f;
                        m.bone(SIDES[s] + "_hand").xRot = 0.1f;
                    }
                    // the nine: round him, each at its own pace, until it isn't there
                    float turn = age * 0.012f, wide = 1, tilt = Mth.sin(age * 0.02f) * 0.06f, small = 1;
                    switch (e.state()) {
                        case COME -> {
                            float k = 1 - ease(t, 0, Kudaki.COME - 8);
                            root.y = 14 * k;
                            head.xRot += 0.7f * k;
                            hold(m, k, -0.9f, -0.25f, -1.5f); // he had something in his hands
                            wide = 1 - 0.75f * k;
                            turn += k * 5;
                        }
                        case SHARDS -> {
                            float k = ease(t, 0, 14) * (1 - ease(t, Kudaki.SHARDS - 8, Kudaki.SHARDS)), out = drop(t, Kudaki.SHARDS_OUT - 6, Kudaki.SHARDS_OUT);
                            hold(m, k, Mth.lerp(out, -2.4f, -1.35f), Mth.lerp(out, 0.5f, 1.0f), Mth.lerp(out, -0.9f, -0.1f));
                            chest.xRot += k * Mth.lerp(out, -0.2f, 0.2f);
                            turn += 2.4f * ease(t, 0, Kudaki.SHARDS_OUT);
                            small = 1 - ease(t, Kudaki.SHARDS_OUT - 2, Kudaki.SHARDS_OUT + 1) * (1 - ease(t, Kudaki.SHARDS_BACK + 14, Kudaki.SHARDS_BACK + 20));
                        }
                        case WALL -> {
                            float k = ease(t, 0, 8) * (1 - ease(t, 60, Kudaki.WALL)), push = ease(t, 6, 40);
                            hold(m, k, -1.5f - 0.1f * push, 0.18f, -0.1f);
                            chest.xRot += 0.18f * k * push;
                            for (String s : SIDES) {
                                m.bone(s + "_hand").xRot = -1.1f * k;
                            }
                        }
                        case ASK -> { // one hand for each
                            float k = ease(t, 0, 16) * (1 - ease(t, Kudaki.ASK_LANDS + 2, Kudaki.ASK)), shut = drop(t, Kudaki.ASK_LANDS - 5, Kudaki.ASK_LANDS);
                            hold(m, k, -1.25f, Mth.lerp(shut, 1.0f, -0.35f), -0.35f);
                            head.zRot = 0.22f * k * Mth.sin(age * 0.05f + 1);
                            wide = 1 + 0.35f * k - 0.55f * shut * k;
                            turn += 0.8f * k;
                        }
                        case HOOKS -> {
                            float k = ease(t, 0, 10) * (1 - ease(t, 70, Kudaki.HOOKS)), pull = Mth.sin(age * 0.5f);
                            hold(m, k, -0.5f + 0.15f * pull, 0.55f, -0.3f);
                            chest.zRot = 0.08f * pull * k;
                            head.xRot += 0.35f * k;
                        }
                        case RINGS -> {
                            for (int hit : new int[] {26, 50, 74}) {
                                float up = ease(t, hit - 18, hit - 5) * (1 - ease(t, hit + 4, hit + 10)), down = drop(t, hit - 5, hit);
                                hold(m, up, Mth.lerp(down, -2.9f, -0.6f), 0.25f, -0.15f);
                                chest.xRot += up * Mth.lerp(down, -0.2f, 0.4f);
                                wide += up * Mth.lerp(down, -0.2f, 0.35f);
                            }
                        }
                        case STEP -> {
                            float k = Mth.sin(Mth.clamp(t / Kudaki.STEP, 0, 1) * Mth.PI);
                            root.scale = 1 - 0.85f * k;
                            turn += 3 * k;
                        }
                        case CHAINED -> {
                            float k = ease(t, 0, 10) * (1 - ease(t, Kudaki.CHAINED - 10, Kudaki.CHAINED)), pull = Mth.sin(age * 0.8f) * 0.04f;
                            root.y = 5.5f * k;
                            chest.xRot = Mth.lerp(k, chest.xRot, 0.7f) + pull * k;
                            head.xRot = Mth.lerp(k, head.xRot, 0.35f);
                            for (int s = 0; s < 2; s++) {
                                float out = s == 0 ? 1 : -1;
                                m.bone(SIDES[s] + "_arm").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_arm").xRot, 0.35f);
                                m.bone(SIDES[s] + "_arm").zRot = Mth.lerp(k, m.bone(SIDES[s] + "_arm").zRot, -out * (0.75f + pull * 2));
                                m.bone(SIDES[s] + "_fore").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_fore").xRot, -0.05f);
                            }
                            wide = 1 + 0.25f * k;
                            tilt += 0.5f * k;
                        }
                        case DYING -> {
                            float k = ease(t, 0, 30), let = ease(t, 60, 100);
                            root.y = 5 * k - 9 * let;
                            hold(m, k, Mth.lerp(let, -0.85f, -0.35f), Mth.lerp(let, -0.2f, 0.7f), Mth.lerp(let, -1.4f, -0.2f));
                            head.xRot = Mth.lerp(k, head.xRot, Mth.lerp(let, 0.5f, -0.6f));
                            face.scale = 1 + 0.9f * let; // the pieces of it drift off
                        }
                        default -> { }
                    }
                    for (int i = 0; i < 9; i++) {
                        Bone b = m.bone("piece" + i);
                        boolean there = i < e.pieces();
                        b.zRot = turn;
                        b.xRot = tilt + Mth.sin(age * 0.03f + i * 0.7f) * 0.03f;
                        b.scale = there ? Math.max(0.001f, wide * small) : 0.001f;
                    }
                }

                private void hold(SkinnedMesh m, float k, float up, float wide, float bent) {
                    for (int s = 0; s < 2; s++) {
                        float out = s == 0 ? 1 : -1;
                        Bone arm = m.bone(SIDES[s] + "_arm"), fore = m.bone(SIDES[s] + "_fore");
                        arm.xRot = Mth.lerp(k, arm.xRot, up);
                        arm.zRot = Mth.lerp(k, arm.zRot, -out * wide);
                        fore.xRot = Mth.lerp(k, fore.xRot, bent);
                    }
                }
            }, 0.6f);
        }

        @Override
        protected void scale(Kudaki e, PoseStack pose, float partial) {
            pose.scale(1.6f, 1.6f, 1.6f);
        }

        @Override
        protected float getFlipDegrees(Kudaki e) {
            return 0;
        }

        @Override
        protected int getBlockLightLevel(Kudaki e, BlockPos pos) {
            return 13;
        }

        @Override
        public boolean shouldRender(Kudaki e, Frustum f, double x, double y, double z) {
            return true;
        }
    }

    /** The hall under the sand: no sky, and a violet light that comes from whoever's sitting down. */
    static final class HallSky extends Plain {
        HallSky() {
            super(0.050f, 0.034f, 0.090f, 0.25f, 0.21f, 0.37f, 0.80f, 0.74f, 0.80f);
        }
    }

    /** The room: white, with nothing in it, in every direction. */
    static final class RoomSky extends Plain {
        RoomSky() {
            super(0.70f, 0.66f, 0.82f, 0.80f, 0.77f, 0.88f, 0.24f, 0.22f, 0.16f);
        }
    }

    abstract static class Plain extends net.minecraft.client.renderer.DimensionSpecialEffects {
        private final net.minecraft.world.phys.Vec3 fog;
        private final float[] c;

        Plain(float r, float g, float b, float... light) {
            super(Float.NaN, true, SkyType.NONE, false, false);
            fog = new net.minecraft.world.phys.Vec3(r, g, b);
            c = light;
        }

        @Override
        public net.minecraft.world.phys.Vec3 getBrightnessDependentFogColor(net.minecraft.world.phys.Vec3 color, float brightness) {
            return fog;
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean renderSky(net.minecraft.client.multiplayer.ClientLevel level, int ticks, float partial, PoseStack pose, net.minecraft.client.Camera camera, org.joml.Matrix4f projection, boolean foggy, Runnable setupFog) {
            return true;
        }

        @Override
        public void adjustLightmapColors(net.minecraft.client.multiplayer.ClientLevel level, float partial, float skyDarken, float sky, float block, int px, int py, org.joml.Vector3f v) {
            float b = px / 15f;
            v.set(c[0] + b * c[3], c[1] + b * c[4], c[2] + b * c[5]);
            v.min(new org.joml.Vector3f(1, 1, 1));
        }
    }
}
