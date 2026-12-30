package com.ssbleach.client;

import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.VastoLorde;
import com.ssbleach.hollow.WildHollow;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** How the Hollows of the wide desert move, and the Vasto Lorde. */
final class WildRenderers {
    private static final String[] SIDES = {"right", "left"};

    private WildRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** How far it is into getting ready, doing it, and getting over it: each 0 to 1. */
    private static float[] going(WildHollow e, float age) {
        float t = e.moveTicks() + age - e.tickCount;
        WildHollow.Kind k = e.kind();
        return switch (e.state()) {
            case HUNT -> new float[] {0, 0, 1};
            case READY -> new float[] {ease(t, 0, k.ready), 0, 0};
            case DO -> new float[] {1, Mth.clamp(t / k.does, 0, 1), 0};
            case REST -> new float[] {1, 1, ease(t, 0, k.rest)};
        };
    }

    private abstract static class Wild extends Base<WildHollow> {
        Wild(EntityRendererProvider.Context c, Body<WildHollow> body, float shadow) {
            super(c, body, shadow);
        }

        @Override
        public boolean shouldRender(WildHollow e, Frustum f, double x, double y, double z) {
            return !e.under() && f.isVisible(e.getBoundingBox().inflate(1.6));
        }
    }

    static final class Prowler extends Wild {
        Prowler(EntityRendererProvider.Context c) {
            super(c, new Body<>("prowler") {
                @Override
                String look(WildHollow e) {
                    return HollowRenderers.of("prowler", e);
                }

                @Override
                void move(WildHollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float breath = Mth.sin(age * 0.12f), w = walk * 0.7f, g[] = going(e, age), crouch = g[0] * (1 - ease(g[1], 0, 0.25f)) * (1 - g[2]), fly = g[1] > 0 ? Mth.sin(g[1] * Mth.PI) * (1 - g[2]) : 0;
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * 0.9f;
                        m.bone(SIDES[s] + "_arm").xRot = Mth.sin(p) * 0.8f * speed + 0.5f * crouch - 1.1f * fly;
                        m.bone(SIDES[s] + "_fore").xRot = -Math.max(0, Mth.cos(p)) * 0.9f * speed - 0.9f * crouch + 0.3f * fly;
                        m.bone(SIDES[s] + "_hand").xRot = Math.max(0, Mth.cos(p)) * 0.6f * speed + 0.4f * crouch;
                        m.bone(SIDES[s] + "_thigh").xRot = -Mth.sin(p + 0.5f) * 0.8f * speed - 0.5f * crouch + 1.0f * fly;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p + 2.4f)) * 0.8f * speed + 0.7f * crouch;
                        m.bone(SIDES[s] + "_foot").xRot = -Math.max(0, Mth.cos(p + 2.4f)) * 0.4f * speed - 0.3f * crouch;
                    }
                    m.bone("root").y = -Math.abs(Mth.sin(w)) * 1.2f * speed + breath * 0.12f + 3.2f * crouch;
                    m.bone("root").xRot = Mth.sin(w * 1.0f) * 0.09f * speed - 0.18f * fly;
                    m.bone("chest").xRot = -Mth.sin(w) * 0.1f * speed + 0.12f * crouch;
                    m.bone("neck").xRot = 0.1f + pitch * 0.3f + 0.35f * speed - 0.3f * crouch;
                    m.bone("neck").yRot = yaw * 0.4f;
                    m.bone("head").yRot = yaw * 0.45f;
                    m.bone("head").xRot = pitch * 0.4f - 0.35f * speed + 0.2f * crouch;
                    float bite = HollowRenderers.strike(attackTime);
                    m.bone("jaw").xRot = 0.08f + (e.isAggressive() ? 0.16f : 0) + 0.5f * fly + 0.55f * Mth.sin(Mth.clamp(bite, 0, 1) * Mth.PI);
                    m.bone("neck").xRot += bite * 0.45f;
                    m.bone("tail").yRot = Mth.sin(age * 0.11f) * 0.25f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.11f - 0.9f) * 0.35f;
                    m.bone("tail3").yRot = Mth.sin(age * 0.11f - 1.8f) * 0.4f;
                    m.bone("tail").xRot = -0.25f * speed - 0.5f * fly;
                }
            }, 0.6f);
        }
    }

    static final class Crusher extends Wild {
        Crusher(EntityRendererProvider.Context c) {
            super(c, new Body<>("crusher") {
                @Override
                String look(WildHollow e) {
                    return HollowRenderers.of("crusher", e);
                }

                @Override
                void move(WildHollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float breath = Mth.sin(age * 0.07f), w = walk * 0.5f, g[] = going(e, age), up = g[0] * (1 - g[2]), down = ease(g[1], 0, 0.6f) * (1 - g[2]);
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI, out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_arm").xRot = Mth.sin(p) * 0.55f * speed - 2.5f * up + 2.35f * down;
                        m.bone(SIDES[s] + "_arm").zRot = out * (breath * 0.015f - 0.25f * up);
                        m.bone(SIDES[s] + "_fore").xRot = -Math.max(0, Mth.cos(p)) * 0.5f * speed - 0.7f * up + 0.6f * down;
                        m.bone(SIDES[s] + "_thigh").xRot = -Mth.sin(p) * 0.6f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p + Mth.PI)) * 0.6f * speed;
                    }
                    m.bone("root").y = -Math.abs(Mth.sin(w)) * 1.1f * speed - 1.5f * up + 2.6f * down;
                    m.bone("root").zRot = Mth.sin(w) * 0.05f * speed;
                    m.bone("chest").xRot = breath * 0.02f - 0.5f * up + 0.95f * down;
                    m.bone("chest").yRot = Mth.sin(w) * 0.1f * speed;
                    m.bone("head").yRot = yaw * 0.7f;
                    m.bone("head").xRot = pitch * 0.6f + 0.3f * up - 0.5f * down;
                    m.bone("jaw").xRot = 0.06f + Math.max(0, breath) * 0.05f + 0.55f * up;
                    float hit = HollowRenderers.strike(attackTime);
                    m.bone("right_arm").xRot -= hit * 1.5f;
                    m.bone("right_arm").yRot = -hit * 0.7f;
                    m.bone("chest").yRot += hit * 0.35f;
                }
            }, 1.2f);
        }
    }

    static final class Coiler extends Wild {
        Coiler(EntityRendererProvider.Context c) {
            super(c, new Body<>("coiler") {
                @Override
                String look(WildHollow e) {
                    return HollowRenderers.of("coiler", e);
                }

                @Override
                void move(WildHollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float g[] = going(e, age), dive = e.state() == WildHollow.Move.READY ? g[0] : e.state() == WildHollow.Move.REST ? 1 - ease(g[2], 0, 0.3f) : 0, w = walk * 0.55f + age * 0.03f;
                    for (int i = 3; i < 9; i++) {
                        m.bone("s" + i).yRot = Mth.sin(w - i * 0.75f) * (0.08f + 0.26f * speed) * (i == 3 ? 0.5f : 1);
                    }
                    float sway = Mth.sin(age * 0.06f);
                    m.bone("s2").zRot = sway * 0.05f;
                    m.bone("s1").zRot = -sway * 0.07f;
                    m.bone("s2").xRot = 0.12f * speed;
                    m.bone("s0").yRot = yaw * 0.35f;
                    m.bone("head").yRot = yaw * 0.55f;
                    m.bone("head").xRot = pitch * 0.7f - 0.1f * speed;
                    float bite = HollowRenderers.strike(attackTime), back = attackTime > 0 && attackTime < 0.3f ? 0 : 0;
                    m.bone("s2").xRot += bite * 0.45f - back;
                    m.bone("s1").xRot = bite * 0.45f;
                    m.bone("s0").xRot = bite * 0.2f;
                    m.bone("head").xRot -= bite * 0.6f;
                    m.bone("jaw").xRot = 0.06f + bite * 0.8f + (e.isAggressive() ? 0.1f : 0);
                    m.bone("root").y = dive * 34;
                    m.bone("root").xRot = dive * (e.state() == WildHollow.Move.READY ? 0.5f : -0.25f);
                }
            }, 0.9f);
        }
    }

    static final class Skitter extends Wild {
        Skitter(EntityRendererProvider.Context c) {
            super(c, new Body<>("skitter") {
                @Override
                String look(WildHollow e) {
                    return HollowRenderers.of("skitter", e);
                }

                @Override
                void move(WildHollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float g[] = going(e, age), rear = g[0] * (1 - g[2]), out = ease(g[1], 0, 1) * (1 - g[2]), w = walk * 1.35f, breath = Mth.sin(age * 0.16f);
                    for (int s = 0; s < 2; s++) {
                        float side = s == 0 ? 1 : -1;
                        for (int k = 0; k < 3; k++) {
                            float p = w + (k + s) % 2 * Mth.PI;
                            Bone leg = m.bone(SIDES[s] + "_leg" + k), low = m.bone(SIDES[s] + "_low" + k);
                            leg.yRot = Mth.sin(p) * 0.42f * speed;
                            leg.zRot = side * -Math.max(0, Mth.cos(p)) * 0.42f * speed;
                            low.zRot = side * Math.max(0, Mth.cos(p)) * 0.25f * speed;
                            if (k == 0) {
                                leg.xRot = -0.55f * rear;
                                leg.zRot -= side * 0.5f * rear;
                            }
                        }
                    }
                    Bone root = m.bone("root");
                    root.y = breath * 0.2f - Math.abs(Mth.sin(w)) * 0.4f * speed;
                    root.xRot = -0.3f * rear + 0.28f * out;
                    m.bone("sac").xRot = breath * 0.04f + 0.3f * rear - 0.2f * out;
                    m.bone("sac").scale = 1 + 0.02f * breath + 0.13f * rear * (1 - out);
                    m.bone("head").yRot = yaw * 0.6f;
                    m.bone("head").xRot = pitch * 0.6f + 0.15f * rear;
                    m.bone("jaw").xRot = 0.08f + breath * 0.05f + 0.5f * rear + HollowRenderers.strike(attackTime) * 0.6f;
                    root.xRot += HollowRenderers.strike(attackTime) * 0.35f;
                }
            }, 0.8f);
        }
    }

    static final class Lord extends Base<VastoLorde> {
        Lord(EntityRendererProvider.Context c) {
            super(c, new Body<>("vasto_lorde") {
                @Override
                void move(VastoLorde e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.55f, breath = Mth.sin(age * 0.06f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), ra = m.bone("right_arm"), la = m.bone("left_arm"), rf = m.bone("right_fore"), lf = m.bone("left_fore");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI, out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.6f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.7f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.2f * speed;
                        m.bone(SIDES[s] + "_arm").xRot = -Mth.sin(p) * 0.3f * speed;
                        m.bone(SIDES[s] + "_arm").zRot = -out * (0.07f + breath * 0.015f);
                        m.bone(SIDES[s] + "_fore").xRot = -0.12f;
                        float leg = m.bone(SIDES[s] + "_thigh").xRot, stir = Mth.sin(age * 0.11f + s * 2) * 0.03f;
                        m.bone(SIDES[s] + "_front").xRot = Math.min(leg, 0) * 0.98f + Math.max(leg, 0) * 0.12f + stir; // cloth: the leg pushes what's on its side
                        m.bone(SIDES[s] + "_back").xRot = Math.max(leg, 0) * 0.98f + 0.1f * speed + stir;
                    }
                    root.y = -Math.abs(Mth.sin(w)) * 0.6f * speed;
                    chest.xRot = 0.03f + breath * 0.012f;
                    m.bone("head").yRot = yaw * 0.85f;
                    m.bone("head").xRot = pitch * 0.75f;
                    m.bone("coat_b").xRot = Math.max(m.bone("right_thigh").xRot, m.bone("left_thigh").xRot) * 0.9f + 0.12f * speed + breath * 0.02f;
                    m.bone("tail1").yRot = Mth.sin(age * 0.07f) * 0.16f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.07f - 0.9f) * 0.24f;
                    m.bone("tail3").yRot = Mth.sin(age * 0.07f - 1.8f) * 0.3f;
                    m.bone("tail1").xRot = 0.2f * speed + breath * 0.03f;
                    Bone mane = m.bone("mane");
                    mane.zRot = Mth.sin(w) * 0.05f * speed + Mth.sin(age * 0.037f) * 0.02f;
                    switch (e.state()) {
                        case CUT -> {
                            cut(m, 0, t, 0, VastoLorde.CUT_ONE);
                            cut(m, 1, t, VastoLorde.CUT_ONE + 1, VastoLorde.CUT_TWO);
                            float up = ease(t, VastoLorde.CUT_TWO + 1, VastoLorde.CUT_THREE - 3), down = ease(t, VastoLorde.CUT_THREE - 3, VastoLorde.CUT_THREE + 1), k = up * (1 - ease(t, VastoLorde.CUT_THREE + 4, VastoLorde.CUT));
                            ra.xRot = Mth.lerp(k, ra.xRot, -2.9f + 2.5f * down);
                            la.xRot = Mth.lerp(k, la.xRot, -2.9f + 2.5f * down);
                            chest.xRot += k * (-0.25f + 0.75f * down);
                            capes(m, k * (0.7f - 0.4f * down));
                        }
                        case STEP -> {
                            float k = 1 - ease(t, 0, VastoLorde.STEP);
                            chest.xRot += 0.4f * k;
                            capes(m, 0.9f * k);
                        }
                        case GATHER, CERO -> {
                            float k = e.state() == VastoLorde.Move.CERO ? 1 : ease(t, 0, 8), kick = e.state() == VastoLorde.Move.CERO ? Mth.sin(t * 2.2f) * 0.03f : 0;
                            ra.xRot = Mth.lerp(k, ra.xRot, -1.55f + pitch * 0.8f + kick);
                            ra.yRot = -0.12f * k;
                            rf.xRot = Mth.lerp(k, rf.xRot, 0);
                            chest.yRot = 0.25f * k;
                            m.bone("head").yRot -= 0.25f * k;
                            capes(m, 0.45f * k + Math.abs(kick) * 3);
                        }
                        case RAIN -> {
                            float k = ease(t, 0, 10) * (1 - ease(t, VastoLorde.RAIN - 10, VastoLorde.RAIN));
                            la.xRot = Mth.lerp(k, la.xRot, -3.0f);
                            la.zRot = Mth.lerp(k, la.zRot, 0.15f);
                            lf.xRot = Mth.lerp(k, lf.xRot, 0);
                            m.bone("head").xRot = Mth.lerp(k, m.bone("head").xRot, -0.45f);
                            root.y -= 3.5f * k + breath * k;
                            capes(m, 0.9f * k + 0.1f * Mth.sin(age * 0.3f) * k);
                        }
                        default -> {
                        }
                    }
                    mane.xRot += Mth.clamp(-m.bone("head").xRot - chest.xRot, -0.5f, 1.1f) + 0.3f * speed + 0.03f; // hair hangs down, wherever it looks
                }

                /** Hair, tail and rags lift. */
                private void capes(SkinnedMesh m, float k) {
                    for (int s = 0; s < 2; s++) {
                        m.bone(SIDES[s] + "_back").xRot += 0.5f * k;
                        m.bone(SIDES[s] + "_front").xRot -= 0.35f * k;
                    }
                    m.bone("mane").xRot += 0.55f * k;
                    m.bone("coat_b").xRot += 0.6f * k;
                    m.bone("tail1").xRot += 0.35f * k;
                    m.bone("tail2").xRot += 0.2f * k;
                }

                private void cut(SkinnedMesh m, int s, float t, float from, float hit) {
                    float up = ease(t, from, hit - 2), down = ease(t, hit - 2, hit + 2), k = up * (1 - ease(t, hit + 2, hit + 9)), out = s == 0 ? 1 : -1;
                    m.bone(SIDES[s] + "_arm").xRot = Mth.lerp(k, m.bone(SIDES[s] + "_arm").xRot, -2.0f + 1.1f * down);
                    m.bone(SIDES[s] + "_arm").yRot = -out * k * (-0.7f + 1.6f * down);
                    m.bone("chest").yRot += out * k * (0.5f - 1.0f * down);
                }
            }, 0.5f);
        }

        @Override
        protected void scale(VastoLorde e, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
            pose.scale(1.1f, 1.1f, 1.1f); // a head taller than anybody who turns into one
        }

        @Override
        protected int getBlockLightLevel(VastoLorde e, net.minecraft.core.BlockPos pos) {
            return Math.max(9, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(VastoLorde e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(1.5));
        }
    }
}
