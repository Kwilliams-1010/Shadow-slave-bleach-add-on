package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ssbleach.client.HollowRenderers.Base;
import com.ssbleach.client.HollowRenderers.Body;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.Murmur;
import com.ssbleach.hollow.Reflection;
import com.ssbleach.hollow.Toi;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** How the Falling Palace's creatures move. */
final class PalaceRenderers {
    private static final String[] SIDES = {"right", "left"};

    private PalaceRenderers() {
    }

    private static float ease(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static float drop(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * k;
    }

    static final class Whisper extends Base<Murmur> {
        Whisper(EntityRendererProvider.Context c) {
            super(c, new Body<>("murmur") {
                @Override
                void move(Murmur e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, slow = age * 0.07f + e.getId();
                    Bone root = m.bone("root"), head = m.bone("head"), tail = m.bone("tail"), tail2 = m.bone("tail2"), ra = m.bone("right_arm"), la = m.bone("left_arm");
                    root.y = -1.2f + Mth.sin(slow) * 0.9f;
                    root.xRot = 0.22f * speed;
                    root.zRot = Mth.sin(slow * 0.7f) * 0.04f;
                    head.yRot = yaw * 0.7f;
                    head.xRot = pitch * 0.6f + 0.06f - 0.2f * speed;
                    tail.xRot = 0.10f + 0.42f * speed + Mth.sin(slow - 0.8f) * 0.10f;
                    tail2.xRot = 0.14f + 0.40f * speed + Mth.sin(slow - 1.7f) * 0.18f;
                    tail.zRot = Mth.sin(slow * 0.8f) * 0.06f;
                    tail2.zRot = Mth.sin(slow * 0.8f - 0.9f) * 0.12f;
                    ra.xRot = 0.15f * speed + Mth.sin(slow - 0.5f) * 0.07f;
                    la.xRot = 0.15f * speed + Mth.sin(slow - 0.9f) * 0.07f;
                    ra.zRot = 0.06f;
                    la.zRot = -0.06f;
                    switch (e.state()) {
                        case CLAW -> {
                            float up = ease(t, 0, Murmur.CLAW_HIT - 3), down = drop(t, Murmur.CLAW_HIT - 3, Murmur.CLAW_HIT), k = up * (1 - ease(t, Murmur.CLAW_HIT + 4, Murmur.CLAW));
                            ra.xRot = Mth.lerp(k, ra.xRot, Mth.lerp(down, -2.4f, -0.3f));
                            la.xRot = Mth.lerp(k, la.xRot, Mth.lerp(down, -2.4f, -0.3f));
                            root.xRot += k * (-0.2f + 0.6f * down);
                        }
                        case WAIL -> { // arms out, head back
                            float k = ease(t, 0, 14) * (1 - ease(t, Murmur.WAIL_HIT + 8, Murmur.WAIL)), out = ease(t, Murmur.WAIL_HIT - 3, Murmur.WAIL_HIT + 1) * k;
                            ra.zRot = Mth.lerp(k, ra.zRot, 0.5f + 1.0f * out);
                            la.zRot = Mth.lerp(k, la.zRot, -0.5f - 1.0f * out);
                            head.xRot = Mth.lerp(k, head.xRot, -0.55f);
                            root.xRot -= 0.2f * k;
                            root.y -= 2.5f * k;
                            head.zRot = Mth.sin(age * 1.4f) * 0.05f * out;
                        }
                        case RUSH -> {
                            float back = ease(t, 0, Murmur.RUSH_GO - 2), go = drop(t, Murmur.RUSH_GO - 2, Murmur.RUSH_GO + 1), k = 1 - ease(t, Murmur.RUSH_END + 2, Murmur.RUSH);
                            root.xRot = k * Mth.lerp(go, -0.35f * back, 0.95f);
                            ra.xRot = la.xRot = k * Mth.lerp(go, 0.5f * back, -1.7f);
                            tail.xRot += 0.5f * go * k;
                            tail2.xRot += 0.4f * go * k;
                            head.xRot -= 0.7f * go * k;
                        }
                        case FORMING -> {
                            float k = 1 - ease(t, 0, Murmur.FORMING);
                            root.y += 14 * k;
                            root.yRot = 5 * k;
                        }
                        default -> { }
                    }
                }
            }, 0.4f);
        }

        @Override
        protected void scale(Murmur e, PoseStack pose, float partial) {
            float k = e.big() * 0.98f;
            pose.scale(k, k, k);
        }

        @Override
        protected int getBlockLightLevel(Murmur e, BlockPos pos) {
            return Math.max(10, super.getBlockLightLevel(e, pos));
        }

        @Override
        public boolean shouldRender(Murmur e, Frustum f, double x, double y, double z) {
            return f.isVisible(e.getBoundingBox().inflate(1.5));
        }
    }

    /** Somebody made of gold and porcelain, with your weapon in their hand. */
    static final class Mirror extends Base<Reflection> {
        Mirror(EntityRendererProvider.Context c) {
            super(c, new Body<>("reflection") {
                @Override
                void move(Reflection e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, w = walk * 0.7f, breath = Mth.sin(age * 0.07f);
                    Bone root = m.bone("root"), chest = m.bone("chest"), head = m.bone("head"), ra = m.bone("right_arm"), la = m.bone("left_arm"), rf = m.bone("right_fore"), lf = m.bone("left_fore");
                    for (int s = 0; s < 2; s++) {
                        float p = w + s * Mth.PI;
                        m.bone(SIDES[s] + "_thigh").xRot = Mth.sin(p) * 0.7f * speed + (s == 0 ? 0.18f : -0.22f) * (1 - speed);
                        m.bone(SIDES[s] + "_shin").xRot = Math.max(0, Mth.cos(p)) * 0.8f * speed + 0.12f * (1 - speed);
                    }
                    chest.xRot = 0.06f + 0.12f * speed + breath * 0.012f;
                    head.xRot = pitch * 0.7f;
                    head.yRot = yaw * 0.7f;
                    ra.xRot = -0.55f + breath * 0.02f; // the point towards you
                    ra.yRot = -0.15f;
                    rf.xRot = -0.55f;
                    la.xRot = -0.35f;
                    lf.xRot = -0.75f;
                    la.yRot = 0.3f;
                    switch (e.state()) {
                        case CUTS -> {
                            float a = cut(t, 0, Reflection.CUT_ONE), b = cut(t, Reflection.CUT_ONE + 2, Reflection.CUT_TWO), c3 = cut(t, Reflection.CUT_TWO + 2, Reflection.CUT_THREE), off = ease(t, Reflection.CUT_THREE + 6, Reflection.CUTS);
                            boolean third = t > Reflection.CUT_TWO + 2, two = t > Reflection.CUT_ONE + 2;
                            float k = third ? c3 : two ? b : a, up = third ? ease(t, Reflection.CUT_TWO + 2, Reflection.CUT_THREE - 4) : 1;
                            if (third) { // over the head
                                ra.xRot = Mth.lerp(off, Mth.lerp(k, -2.8f * up, -0.35f), ra.xRot);
                                rf.xRot = Mth.lerp(off, -0.5f + 0.4f * k, rf.xRot);
                                chest.xRot = Mth.lerp(off, -0.2f + 0.65f * k, chest.xRot);
                            } else { // side to side
                                float way = two ? -1 : 1;
                                ra.xRot = -1.35f;
                                ra.yRot = way * Mth.lerp(k, 1.0f, -1.0f);
                                rf.xRot = -0.25f;
                                chest.yRot = way * Mth.lerp(k, 0.55f, -0.5f);
                            }
                        }
                        case THRUST -> {
                            float back = ease(t, 0, Reflection.THRUST_GO - 2), go = drop(t, Reflection.THRUST_GO - 2, Reflection.THRUST_GO + 1), k = 1 - ease(t, Reflection.THRUST - 10, Reflection.THRUST);
                            ra.xRot = Mth.lerp(k, ra.xRot, Mth.lerp(go, 0.7f * back - 0.55f, -1.5f));
                            rf.xRot = Mth.lerp(k, rf.xRot, Mth.lerp(go, -1.7f * back, -0.05f));
                            chest.yRot = k * Mth.lerp(go, 0.6f * back, -0.45f);
                            chest.xRot += 0.35f * go * k;
                            m.bone("left_thigh").xRot = -0.8f * go * k;
                            m.bone("right_thigh").xRot = 0.6f * go * k;
                        }
                        case GUARD -> {
                            float k = ease(t, 0, 5) * (1 - ease(t, Reflection.GUARD - 6, Reflection.GUARD));
                            ra.xRot = Mth.lerp(k, ra.xRot, -1.25f);
                            ra.yRot = Mth.lerp(k, ra.yRot, -0.75f);
                            rf.xRot = Mth.lerp(k, rf.xRot, -1.1f);
                            la.xRot = Mth.lerp(k, la.xRot, -1.1f);
                            lf.xRot = Mth.lerp(k, lf.xRot, -1.0f);
                            root.y = 1.2f * k;
                        }
                        case RIPOSTE -> {
                            float k = drop(t, 0, Reflection.RIPOSTE_HIT), off = ease(t, Reflection.RIPOSTE_HIT + 5, Reflection.RIPOSTE);
                            ra.xRot = Mth.lerp(off, -1.4f, ra.xRot);
                            ra.yRot = Mth.lerp(off, Mth.lerp(k, -0.9f, 1.0f), ra.yRot);
                            chest.yRot = (1 - off) * Mth.lerp(k, -0.4f, 0.5f);
                        }
                        case STEP -> {
                            root.xRot = -0.25f * Mth.sin(Mth.clamp(t / Reflection.STEP, 0, 1) * Mth.PI);
                        }
                        default -> { }
                    }
                }

                private float cut(float t, float from, float hit) {
                    return drop(t, hit - 4, hit + 1);
                }
            }, 0.5f);
            addLayer(new InHand(this, c));
        }

        private static final class InHand extends RenderLayer<Reflection, Body<Reflection>> {
            private final net.minecraft.client.renderer.ItemInHandRenderer items;

            InHand(RenderLayerParent<Reflection, Body<Reflection>> parent, EntityRendererProvider.Context c) {
                super(parent);
                items = c.getItemInHandRenderer();
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, Reflection e, float a, float b, float c, float d, float f, float g) {
                ItemStack s = e.getMainHandItem();
                SkinnedMesh m = getParentModel().mesh();
                if (s.isEmpty() || m == null) {
                    return;
                }
                pose.pushPose();
                m.follow("right_fore", pose, 0, 6.0f, -0.2f);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate(0, 0.02, -0.12);
                items.renderItem(e, s, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers, light);
                pose.popPose();
            }
        }
    }

    static final class Asker extends Base<Toi> {
        private static final float BIG = 1.76f;

        Asker(EntityRendererProvider.Context c) {
            super(c, new Body<>("toi") {
                @Override
                void move(Toi e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float t = e.moveTicks() + age - e.tickCount, slow = age * 0.045f;
                    Bone root = m.bone("root"), chest = m.bone("chest"), face = m.bone("face"), crown = m.bone("crown"), halo = m.bone("halo"), s1 = m.bone("skirt"), s2 = m.bone("skirt2"), heart = m.bone("heart");
                    root.y = -3 + Mth.sin(slow) * 1.3f;
                    chest.xRot = 0.05f + Mth.sin(slow - 0.5f) * 0.02f;
                    face.y = Mth.sin(slow - 0.9f) * 0.6f;
                    face.xRot = pitch * 0.5f;
                    face.yRot = yaw * 0.5f;
                    crown.y = Mth.sin(slow - 1.5f) * 0.9f;
                    crown.yRot = age * 0.012f;
                    halo.zRot = age * 0.010f;
                    s1.xRot = Mth.sin(slow - 1) * 0.04f;
                    s2.xRot = 0.05f + Mth.sin(slow - 1.8f) * 0.07f;
                    s2.zRot = Mth.sin(slow * 0.8f) * 0.04f;
                    heart.scale = 1 + 0.08f * Mth.sin(age * 0.16f);
                    for (int q = 0; q < 4; q++) {
                        Bone h = hand(m, q);
                        float out = q % 2 == 0 ? 1 : -1;
                        h.y = Mth.sin(slow + q * 1.3f) * 1.6f;
                        h.x = out * Mth.sin(slow * 0.9f + q) * 0.8f;
                        h.zRot = out * 0.10f;
                        h.xRot = -0.15f + Mth.sin(slow + q) * 0.06f;
                    }
                    switch (e.state()) {
                        case ARRIVE -> { // puts itself together out of nothing
                            float k = 1 - ease(t, 0, Toi.ARRIVE - 14);
                            root.y -= 22 * k;
                            crown.y -= 26 * k;
                            halo.scale = 1 - 0.9f * k;
                            for (int q = 0; q < 4; q++) {
                                hand(m, q).y -= (18 + 12 * q) * k;
                                hand(m, q).yRot = 4 * k;
                            }
                        }
                        case HANDS -> {
                            for (int q = 0; q < 4; q++) {
                                float at = (t - 12 - q * 13) % 52, k = t < 12 ? 0 : ease(at, 0, 9) * (1 - ease(at, 26, 40)), down = drop(at, 14, 21);
                                Bone h = hand(m, q);
                                h.y += k * Mth.lerp(down, -16, 14);
                                h.z -= 9 * k;
                                h.xRot = Mth.lerp(k, h.xRot, Mth.lerp(down, -1.2f, 0.4f));
                            }
                            chest.xRot += 0.08f;
                        }
                        case LINE -> { // one finger, drawn across the room
                            float k = ease(t, 0, 16) * (1 - ease(t, Toi.LINE_TO + 2, Toi.LINE)), a = Toi.swing(t) * Mth.DEG_TO_RAD;
                            for (int q = 0; q < 2; q++) {
                                Bone h = hand(m, q);
                                h.z -= 15 * k;
                                h.x += (q == 0 ? -11 : 11) * k;
                                h.xRot = Mth.lerp(k, h.xRot, -1.5f);
                            }
                            chest.yRot = a * 0.25f * k;
                            chest.xRot += 0.1f * k;
                        }
                        case RINGS -> {
                            float down = 0, up = 0;
                            for (int hit : Toi.BEATS) {
                                if (t > hit - 20 && t < hit + 3) {
                                    up = ease(t, hit - 18, hit - 6);
                                    down = drop(t, hit - 5, hit);
                                } else if (t >= hit + 3 && t < hit + 9) {
                                    up = down = 1 - ease(t, hit + 3, hit + 9);
                                }
                            }
                            crown.y += Mth.lerp(down, -14, 56) * up;
                            crown.scale = 1 + 0.9f * up;
                            chest.xRot += 0.14f * down;
                        }
                        case SILENCE -> { // a finger to where its lips are
                            float k = ease(t, 0, 16) * (1 - ease(t, Toi.SILENCE_HIT + 4, Toi.SILENCE)), burst = ease(t, Toi.SILENCE_HIT - 3, Toi.SILENCE_HIT + 1) * k;
                            Bone h = hand(m, 0);
                            h.x += -21 * k * (1 - burst);
                            h.y += -14 * k;
                            h.z -= 9 * k;
                            h.xRot = Mth.lerp(k, h.xRot, -2.9f);
                            for (int q = 1; q < 4; q++) {
                                hand(m, q).zRot += (q % 2 == 0 ? 1 : -1) * 0.9f * burst;
                            }
                            halo.scale = 1 + 0.4f * burst;
                        }
                        case TAKE -> {
                            float k = ease(t, 0, Toi.TAKE_AT - 4) * (1 - ease(t, Toi.TAKE - 16, Toi.TAKE)), hold = ease(t, Toi.TAKE_AT - 4, Toi.TAKE_AT + 6) * k;
                            for (int q = 0; q < 4; q++) { // all four round whatever it is
                                Bone h = hand(m, q);
                                h.x += (q % 2 == 0 ? -1 : 1) * 12 * k;
                                h.y += (q < 2 ? 7 : 1) * k;
                                h.z -= 22 * k;
                                h.xRot = Mth.lerp(k, h.xRot, q < 2 ? -0.5f : -2.4f);
                                h.zRot = (q % 2 == 0 ? 1 : -1) * 0.35f * hold;
                            }
                            chest.xRot += 0.2f * k;
                            face.xRot += 0.25f * k;
                        }
                        case VOLLEY -> {
                            float k = ease(t, 0, 12) * (1 - ease(t, 62, Toi.VOLLEY));
                            for (int q = 0; q < 4; q++) {
                                Bone h = hand(m, q);
                                float beat = Mth.sin(t * 0.5f + q * 1.57f);
                                h.zRot = Mth.lerp(k, h.zRot, (q % 2 == 0 ? 1 : -1) * (1.7f + 0.2f * beat));
                                h.y += (-6 + 3 * beat) * k;
                                h.z -= 5 * k;
                            }
                            halo.zRot += t * 0.05f * k;
                        }
                        case DOWN, KNEEL, DYING -> {
                            boolean end = e.state() != Toi.Move.DOWN, going = e.state() == Toi.Move.DYING;
                            float k = going ? 1 : ease(t, 0, 14) * (end ? 1 : 1 - ease(t, Toi.DOWN - 18, Toi.DOWN));
                            root.y = Mth.lerp(k, root.y, 15);
                            s1.xRot = Mth.lerp(k, s1.xRot, 0.62f);
                            s2.xRot = Mth.lerp(k, s2.xRot, 0.85f);
                            chest.xRot = Mth.lerp(k, chest.xRot, end ? 0.16f : 0.4f);
                            face.xRot = Mth.lerp(k, face.xRot, end ? 0.1f : 0.5f);
                            halo.scale = 1 - 0.35f * k;
                            for (int q = 0; q < 4; q++) {
                                Bone h = hand(m, q);
                                float out = q % 2 == 0 ? 1 : -1;
                                h.y = Mth.lerp(k, h.y, q < 2 ? 2 : -6); // up off the floor
                                h.x = Mth.lerp(k, h.x, end && q < 2 ? -13 * out : -3 * out);
                                h.z = Mth.lerp(k, h.z, end && q < 2 ? -9 : 0);
                                h.xRot = Mth.lerp(k, h.xRot, end && q < 2 ? -1.5f : 0.2f);
                                h.zRot = Mth.lerp(k, h.zRot, end && q < 2 ? out * 1.4f : 0.1f * out); // open, palms up
                            }
                            crown.y = Mth.lerp(k, crown.y, end ? 3 : 1);
                            if (going) {
                                float up = ease(t, 10, Toi.DYING - 10);
                                crown.y -= 70 * up * up;
                                halo.y = -30 * up;
                                halo.scale = Math.max(0.01f, (1 - up) * 0.65f);
                                heart.scale = 1 + 0.8f * up;
                                for (int q = 0; q < 4; q++) {
                                    hand(m, q).y -= (20 + 8 * q) * up;
                                    hand(m, q).scale = Math.max(0.01f, 1 - ease(t, 30 + 14 * q, 70 + 14 * q));
                                }
                                face.scale = Math.max(0.01f, 1 - ease(t, 70, 104));
                                s2.scale = Math.max(0.01f, 1 - ease(t, 60, 110));
                                s1.scale = Math.max(0.01f, 1 - ease(t, 80, 122));
                                chest.scale = Math.max(0.01f, 1 - ease(t, 96, 128));
                            }
                        }
                        default -> { }
                    }
                }

                private Bone hand(SkinnedMesh m, int q) {
                    return m.bone(SIDES[q % 2] + "_hand" + (q < 2 ? "" : "2"));
                }
            }, 1.4f);
        }

        @Override
        protected void scale(Toi e, PoseStack pose, float partial) {
            pose.scale(BIG, BIG, BIG);
        }

        /** It goes out like a light: no red flash. */
        @Override
        public void render(Toi e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int was = e.deathTime;
            e.deathTime = 0;
            super.render(e, yaw, partial, pose, buffers, light);
            e.deathTime = was;
        }

        @Override
        protected float getFlipDegrees(Toi e) {
            return 0;
        }

        @Override
        protected int getBlockLightLevel(Toi e, BlockPos pos) {
            return 14;
        }

        @Override
        public boolean shouldRender(Toi e, Frustum f, double x, double y, double z) {
            return true;
        }
    }
}
