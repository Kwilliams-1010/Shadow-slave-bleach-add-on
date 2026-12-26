package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Adjuchas;
import com.ssbleach.hollow.MenosGrande;
import com.ssbleach.hollow.Shirotsuno;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** How the Hollows of the Forest of Menos move and look. */
final class ForestRenderers {
    private static final String[] SIDES = {"right", "left"};

    private ForestRenderers() {
    }

    /** 0 to 1 between two ticks, easing in and out. */
    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    static final class Grande extends Base<MenosGrande> {
        Grande(EntityRendererProvider.Context c) {
            super(c, new Body<>("menos_grande") {
                @Override
                void move(MenosGrande e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.2f, breath = Mth.sin(age * 0.045f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), jaw = m.bone("jaw");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI, out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_leg").xRot = Mth.sin(p) * 0.4f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.3f * speed;
                        m.bone(SIDES[s] + "_leg").y = -Math.max(0, Mth.cos(p)) * 4 * speed;
                        m.bone(SIDES[s] + "_arm").xRot = -Mth.sin(p) * 0.16f * speed + breath * 0.02f;
                        m.bone(SIDES[s] + "_arm").zRot = -out * (0.03f + breath * 0.012f);
                        m.bone(SIDES[s] + "_fore").xRot = -0.08f - Math.max(0, -Mth.sin(p)) * 0.12f * speed;
                        m.bone(SIDES[s] + "_hand").xRot = breath * 0.06f;
                    }
                    root.zRot = Mth.sin(w) * 0.05f * speed;
                    root.y = Math.abs(Mth.sin(w)) * -1.6f * speed + breath * 0.5f;
                    m.bone("skirt").xRot = Mth.sin(w * 2 - 0.6f) * 0.035f * speed + breath * 0.008f;
                    m.bone("skirt").zRot = -Mth.sin(w - 0.5f) * 0.05f * speed;
                    chest.xRot = 0.02f + breath * 0.012f;
                    head.yRot = yaw * 0.6f;
                    head.xRot = Mth.clamp(pitch, -0.3f, 0.7f) * 0.6f;
                    jaw.xRot = 0.03f + Math.max(0, breath) * 0.05f;
                    switch (e.state()) {
                        case GATHER -> {
                            float k = ease(t, 0, 20);
                            chest.xRot -= 0.1f * k;
                            head.xRot = Mth.lerp(k, head.xRot, pitch * 0.5f - 0.16f);
                            jaw.xRot = 0.5f * k;
                            arms(m, -0.35f * k, 0.32f * k);
                            head.zRot = Mth.sin(age * 1.8f) * 0.012f * k;
                        }
                        case FIRE -> {
                            head.xRot = pitch * 0.5f + 0.05f;
                            chest.xRot = 0.05f;
                            jaw.xRot = 0.62f + Mth.sin(age * 2.6f) * 0.03f;
                            arms(m, -0.25f, 0.42f);
                        }
                        case SPENT -> {
                            // Folds over, mask nearly on the ground, then heaves itself up again.
                            float k = ease(t, 0, 13) * (1 - ease(t, MenosGrande.SPENT - 12, MenosGrande.SPENT)), pant = Mth.sin(age * 0.28f) * k;
                            root.xRot = 0.35f * k;
                            root.y += 5 * k;
                            m.bone("skirt").xRot -= 0.35f * k;
                            for (String s : SIDES) {
                                m.bone(s + "_leg").xRot -= 0.35f * k;
                                m.bone(s + "_arm").xRot = -1.35f * k + pant * 0.04f;
                                m.bone(s + "_fore").xRot = -0.35f * k;
                            }
                            chest.xRot = 1.25f * k + pant * 0.03f;
                            head.xRot = -0.55f * k + pant * 0.05f;
                            head.yRot *= 1 - k;
                            jaw.xRot = 0.3f * k + pant * 0.08f;
                        }
                        case STAMP -> {
                            float up = ease(t, 0, 11) * (1 - ease(t, MenosGrande.STAMP_HIT - 4, MenosGrande.STAMP_HIT)), rest = 1 - ease(t, MenosGrande.STAMP_HIT, MenosGrande.STAMP);
                            m.bone("right_leg").y = -15 * up;
                            m.bone("right_leg").xRot = -0.55f * up;
                            m.bone("skirt").xRot = -0.13f * up;
                            root.zRot = -0.12f * up;
                            chest.xRot = -0.08f * up + 0.16f * (1 - up) * rest;
                            arms(m, -0.3f * up, 0.4f * up);
                        }
                        default -> { }
                    }
                }

                private void arms(SkinnedMesh m, float x, float out) {
                    m.bone("right_arm").xRot = m.bone("left_arm").xRot = x;
                    m.bone("right_arm").zRot = -out;
                    m.bone("left_arm").zRot = out;
                }
            }, 1.9f);
        }

        @Override
        protected int getBlockLightLevel(MenosGrande e, net.minecraft.core.BlockPos pos) {
            return Math.max(8, super.getBlockLightLevel(e, pos)); // never quite lost against the dark
        }

        @Override
        public boolean shouldRender(MenosGrande e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(6));
        }
    }

    static final class Quick extends Base<Adjuchas> {
        Quick(EntityRendererProvider.Context c) {
            super(c, new Body<>("adjuchas") {
                @Override
                void move(Adjuchas e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.6f, breath = Mth.sin(age * 0.1f), run = speed * speed;
                    Bone root = m.bone("root"), chest = m.bone("chest");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI, out = s == 0 ? 1 : -1;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.85f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.8f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(p) * 0.35f * speed;
                        m.bone(SIDES[s] + "_arm").xRot = -Mth.sin(p) * 0.35f * speed + 0.55f * run;
                        m.bone(SIDES[s] + "_arm").zRot = -out * (0.06f + breath * 0.02f + 0.18f * run);
                        m.bone(SIDES[s] + "_fore").xRot = 0.35f * run + breath * 0.03f;
                    }
                    root.xRot = 0.32f * run;
                    root.y = -Math.abs(Mth.sin(w)) * 1.5f * speed + breath * 0.15f;
                    chest.xRot = 0.05f + breath * 0.03f;
                    chest.yRot = Mth.sin(w) * 0.14f * speed;
                    m.bone("head").yRot = yaw * 0.8f - chest.yRot;
                    m.bone("head").xRot = pitch * 0.7f - root.xRot * 0.8f;
                    m.bone("jaw").xRot = 0.05f + (e.isAggressive() || e.getTarget() != null ? 0.12f : 0) + Math.max(0, breath) * 0.05f;
                    m.bone("tail").yRot = Mth.sin(age * 0.08f) * 0.25f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.08f - 0.9f) * 0.35f;
                    m.bone("tail3").yRot = Mth.sin(age * 0.08f - 1.8f) * 0.4f;
                    m.bone("tail").xRot = -0.1f - 0.25f * run;
                    switch (e.state()) {
                        case SLASH -> {
                            slash(m, "right", 1, t, 0, Adjuchas.SLASH_ONE);
                            slash(m, "left", -1, t, Adjuchas.SLASH_ONE + 1, Adjuchas.SLASH_TWO);
                            m.bone("jaw").xRot = 0.35f;
                        }
                        case BOLT -> {
                            float k = ease(t, 0, 9) * (1 - ease(t, Adjuchas.BOLT_THROW, Adjuchas.BOLT)), push = ease(t, Adjuchas.BOLT_THROW - 1, Adjuchas.BOLT_THROW + 3) * k;
                            m.bone("right_arm").xRot = -1.9f * k + 0.5f * push;
                            m.bone("right_arm").zRot = 0.25f * k;
                            m.bone("right_fore").xRot = -0.3f * k;
                            m.bone("left_arm").xRot = 0.5f * k;
                            chest.yRot = 0.35f * k - 0.6f * push;
                        }
                        case DODGE -> {
                            float k = Mth.sin(Mth.clamp(t / Adjuchas.DODGE, 0, 1) * Mth.PI);
                            root.xRot = 0.4f * k;
                            root.y = 4 * k;
                            root.zRot = 0.35f * k;
                            m.bone("right_arm").xRot = m.bone("left_arm").xRot = 0.8f * k;
                        }
                        default -> { }
                    }
                }

                private void slash(SkinnedMesh m, String side, float out, float t, float from, float hit) {
                    float up = ease(t, from, hit - 3), down = ease(t, hit - 3, hit + 1), k = up * (1 - ease(t, hit + 3, hit + 12));
                    m.bone(side + "_arm").xRot = Mth.lerp(k, m.bone(side + "_arm").xRot, -2.5f + 2.1f * down);
                    m.bone(side + "_arm").zRot = Mth.lerp(k, m.bone(side + "_arm").zRot, -out * (0.5f - 1.0f * down));
                    m.bone(side + "_fore").xRot = -0.25f * k;
                    m.bone("chest").yRot += out * k * (0.45f - 0.95f * down);
                    m.bone("chest").xRot += 0.22f * down * k;
                }
            }, 0.7f);
        }

        @Override
        protected int getBlockLightLevel(Adjuchas e, net.minecraft.core.BlockPos pos) {
            return Math.max(8, super.getBlockLightLevel(e, pos)); // never quite lost against the dark
        }

        @Override
        public boolean shouldRender(Adjuchas e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(1.5));
        }
    }

    static final class King extends Base<Shirotsuno> {
        King(EntityRendererProvider.Context c) {
            super(c, new Body<>("shirotsuno") {
                @Override
                void move(Shirotsuno e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.4f, breath = Mth.sin(age * 0.07f);
                    Shirotsuno.Move now = e.state();
                    boolean gallop = now == Shirotsuno.Move.CHARGE;
                    if (gallop) {
                        w = age * 0.62f;
                        speed = 1.25f;
                    }
                    Bone root = m.bone("root"), chest = m.bone("chest"), neck = m.bone("neck"), head = m.bone("head"), jaw = m.bone("jaw");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * (gallop ? 0.5f : Mth.PI), back = p + (gallop ? 2.6f : 2.2f);
                        m.bone(SIDES[s] + "_arm").xRot = Mth.sin(p) * 0.6f * speed;
                        m.bone(SIDES[s] + "_fore").xRot = -Math.max(0, Mth.cos(p)) * 0.8f * speed;
                        m.bone(SIDES[s] + "_hand").xRot = Math.max(0, Mth.cos(p)) * 0.7f * speed;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(back) * 0.55f * speed;
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(back)) * 0.6f * speed;
                        m.bone(SIDES[s] + "_foot").xRot = -Mth.sin(back) * 0.25f * speed;
                    }
                    root.y = -Math.abs(Mth.sin(w)) * (gallop ? 4 : 1.4f) * speed + breath * 0.3f;
                    root.xRot = gallop ? Mth.sin(w + 0.8f) * 0.13f : 0;
                    chest.xRot = breath * 0.015f;
                    neck.yRot = yaw * 0.35f;
                    head.yRot = yaw * 0.45f;
                    neck.xRot = Mth.sin(w * 2) * 0.03f * speed + breath * 0.02f;
                    head.xRot = pitch * 0.5f;
                    jaw.xRot = 0.05f + Math.max(0, breath) * 0.05f + (e.isAngry() ? 0.12f : 0);
                    m.bone("tail").yRot = Mth.sin(age * 0.06f) * 0.22f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.06f - 0.8f) * 0.3f;
                    m.bone("tail3").yRot = Mth.sin(age * 0.06f - 1.6f) * 0.36f;
                    m.bone("tail").xRot = gallop ? 0.35f : 0.05f;
                    switch (now) {
                        case CLAWS -> {
                            claw(m, "right", 1, t, 0, Shirotsuno.CLAW_ONE);
                            claw(m, "left", -1, t, Shirotsuno.CLAW_ONE + 1, Shirotsuno.CLAW_TWO);
                            jaw.xRot = 0.45f;
                        }
                        case PAW -> {
                            lower(m, ease(t, 0, 10));
                            m.bone("right_arm").xRot = Math.min(0, Mth.sin(t * 0.78f)) * 0.8f;
                            m.bone("right_fore").xRot = Math.min(0, Mth.sin(t * 0.78f)) * 0.7f;
                            root.z = 3 * ease(t, 0, 20);
                        }
                        case CHARGE -> lower(m, 1);
                        case DAZED -> {
                            float k = 1 - ease(t, Shirotsuno.DAZED - 10, Shirotsuno.DAZED);
                            lower(m, k * 0.9f);
                            root.y = 6 * k;
                            root.zRot = Mth.sin(age * 0.18f) * 0.05f * k;
                            head.zRot = Mth.sin(age * 0.22f) * 0.22f * k;
                            for (int s = 0; s < 2; s++) {
                                m.bone(SIDES[s] + "_arm").zRot = (s == 0 ? -1 : 1) * 0.28f * k;
                                m.bone(SIDES[s] + "_fore").xRot = -0.35f * k;
                                m.bone(SIDES[s] + "_arm").xRot = 0.15f * k;
                                m.bone(SIDES[s] + "_thigh").xRot = -0.25f * k;
                                m.bone(SIDES[s] + "_shin").xRot = 0.35f * k;
                            }
                        }
                        case REAR -> rear(m, ease(t, 0, 14) * (1 - ease(t, Shirotsuno.REAR_HIT - 5, Shirotsuno.REAR_HIT)), t);
                        case SPLIT -> {
                            float k = ease(t, 0, 10) * (1 - ease(t, Shirotsuno.SPLIT - 12, Shirotsuno.SPLIT));
                            neck.xRot = -0.45f * k;
                            head.xRot = -0.35f * k;
                            head.zRot = Mth.sin(age * 1.7f) * 0.05f * k;
                            jaw.xRot = 0.75f * k;
                            root.y = 3 * k;
                            m.bone("right_arm").zRot = -0.2f * k;
                            m.bone("left_arm").zRot = 0.2f * k;
                        }
                        case GATHER, FIRE -> {
                            float k = now == Shirotsuno.Move.FIRE ? 1 : ease(t, 0, 12);
                            neck.xRot = 0.22f * k;
                            head.xRot = 0.35f * k + pitch * 0.4f;
                            head.zRot = Mth.sin(age * 2.2f) * 0.015f * k;
                            root.y = 3.4f * k;
                            jaw.xRot = 0.3f * k;
                            m.bone("right_arm").zRot = -0.16f * k;
                            m.bone("left_arm").zRot = 0.16f * k;
                        }
                        case DYING -> {
                            float k = ease(e.deathTime + age - e.tickCount, 0, 30);
                            root.y = 17 * k;
                            root.xRot = 0.12f * k;
                            neck.xRot = 0.5f * k;
                            head.xRot = 0.3f * k;
                            for (int s = 0; s < 2; s++) {
                                m.bone(SIDES[s] + "_arm").xRot = -1.15f * k;
                                m.bone(SIDES[s] + "_fore").xRot = 2.2f * k;
                                m.bone(SIDES[s] + "_thigh").xRot = -0.8f * k;
                                m.bone(SIDES[s] + "_shin").xRot = 1.0f * k;
                            }
                        }
                        default -> { }
                    }
                }

                private void lower(SkinnedMesh m, float k) {
                    m.bone("chest").xRot = 0.16f * k;
                    m.bone("neck").xRot = 0.75f * k;
                    m.bone("neck").yRot *= 1 - k;
                    m.bone("head").yRot *= 1 - k;
                    m.bone("head").xRot = 0.35f * k;
                }

                private void rear(SkinnedMesh m, float k, float t) {
                    m.bone("root").xRot = -0.62f * k;
                    m.bone("root").y = -2 * k;
                    for (String s : SIDES) {
                        m.bone(s + "_thigh").xRot = 0.62f * k;
                        m.bone(s + "_arm").xRot = -0.9f * k;
                        m.bone(s + "_fore").xRot = -0.9f * k;
                    }
                    m.bone("neck").xRot = 0.3f * k;
                    m.bone("jaw").xRot = 0.6f * k;
                    float slam = ease(t, Shirotsuno.REAR_HIT - 2, Shirotsuno.REAR_HIT) * (1 - ease(t, Shirotsuno.REAR_HIT + 4, Shirotsuno.REAR));
                    m.bone("root").y += 5 * slam;
                    m.bone("neck").xRot += 0.4f * slam;
                }

                private void claw(SkinnedMesh m, String side, float out, float t, float from, float hit) {
                    float up = ease(t, from, hit - 3), down = ease(t, hit - 3, hit + 1), k = up * (1 - ease(t, hit + 2, hit + 11));
                    m.bone(side + "_arm").xRot = Mth.lerp(k, m.bone(side + "_arm").xRot, -1.5f + 0.7f * down);
                    m.bone(side + "_arm").yRot = out * k * (0.7f - 1.5f * down);
                    m.bone(side + "_fore").xRot = -0.5f * k * (1 - down);
                    m.bone("chest").yRot += out * k * (0.22f - 0.5f * down);
                    m.bone("root").y -= 1.5f * k;
                }
            }, 2.1f);
            // Cracks full of fire, once its hide has split.
            addLayer(new RenderLayer<>(this) {
                private final RenderType fire = RenderType.entityTranslucentEmissive(SsBleach.id("textures/entity/shirotsuno_wrath.png"));

                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Shirotsuno e, float a, float b, float c, float age, float f, float g) {
                    if (e.isAngry()) {
                        float k = (0.75f + 0.25f * Mth.sin(age * 0.18f)) * (e.state() == Shirotsuno.Move.SPLIT ? ease(e.moveTicks(), 0, 16) : 1) * (1 - Math.min(1, e.deathTime / 40f));
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(fire), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, k, k, k, 1);
                    }
                }
            });
        }

        @Override
        protected int getBlockLightLevel(Shirotsuno e, net.minecraft.core.BlockPos pos) {
            return Math.max(8, super.getBlockLightLevel(e, pos)); // never quite lost against the dark
        }

        @Override
        public boolean shouldRender(Shirotsuno e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(4));
        }

        @Override
        protected float getFlipDegrees(Shirotsuno e) {
            return 0;
        }
    }
}
