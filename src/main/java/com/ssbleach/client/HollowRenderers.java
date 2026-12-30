package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.SsBleach;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.hollow.GrandFisher;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.WingedHollow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** How the Hollows move and look. */
final class HollowRenderers {
    private static final float RAD = Mth.DEG_TO_RAD;

    private HollowRenderers() {
    }

    abstract static class Body<T extends Hollow> extends EntityModel<T> implements Drawn {
        private final String name;

        private String now;

        Body(String name) {
            super(Fine::skin);
            this.name = now = name;
        }

        /** The mesh and picture for this one: most kinds have only one. */
        String look(T e) {
            return name;
        }

        @Override
        public final SkinnedMesh mesh() {
            return SkinnedMesh.get(now);
        }

        @Override
        public final void setupAnim(T e, float walk, float speed, float age, float headYaw, float headPitch) {
            now = look(e);
            SkinnedMesh m = mesh();
            if (m != null) {
                m.rest();
                move(e, m, walk, Math.min(1, speed), age, Mth.clamp(Mth.wrapDegrees(headYaw), -60, 60) * RAD, headPitch * RAD);
                m.bend();
            }
        }

        abstract void move(T e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch);

        @Override
        public final void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
            SkinnedMesh m = mesh();
            if (m != null) {
                m.draw(pose, out, light, overlay, r, g, b, a);
            }
        }
    }

    /** Has one of our meshes for a body. */
    interface Drawn {
        SkinnedMesh mesh();
    }

    static boolean byCard(LivingEntity e, boolean visible, boolean outlined) {
        return visible && !outlined && !e.isInvisible() && Card.can(null);
    }

    /** The body itself, when the card draws it: the game only hands out a place to write corners to. */
    static final class Skin<T extends LivingEntity, M extends EntityModel<T> & Drawn> extends RenderLayer<T, M> {
        private final java.util.function.Function<T, RenderType> type;

        Skin(RenderLayerParent<T, M> parent, java.util.function.Function<T, RenderType> type) {
            super(parent);
            this.type = type;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float a, float b, float c, float d, float f, float g) {
            if (byCard(e, true, net.minecraft.client.Minecraft.getInstance().shouldEntityAppearGlowing(e))) {
                SkinnedMesh m = getParentModel().mesh();
                if (m != null) {
                    m.draw(pose, buffers, type.apply(e), light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(e, 0), 1, 1, 1, 1);
                }
            }
        }
    }

    /** What it carries: a thing of its own, and not part of the arm. */
    static final class Held<T extends LivingEntity, M extends EntityModel<T> & Drawn> extends RenderLayer<T, M> {
        private final java.util.function.Function<T, String> what;

        Held(RenderLayerParent<T, M> parent, java.util.function.Function<T, String> what) {
            super(parent);
            this.what = what;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float a, float b, float c, float d, float f, float g) {
            String name = "held_" + what.apply(e);
            SkinnedMesh m = getParentModel().mesh(), held = e.isInvisible() ? null : SkinnedMesh.get(name);
            if (m != null && held != null) {
                held.bendLike(m);
                held.draw(pose, buffers, Fine.skin(SsBleach.id("textures/entity/" + name + ".png")), light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(e, 0), 1, 1, 1, 1);
            }
        }
    }

    /** Eyes and the lure shine in the dark. */
    static final class Glow<T extends Hollow> extends RenderLayer<T, Body<T>> {
        Glow(RenderLayerParent<T, Body<T>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float a, float b, float c, float d, float f, float g) {
            if (!e.isInvisible()) {
                SkinnedMesh m = getParentModel().mesh();
                if (m != null) {
                    m.draw(pose, buffers, Fine.lit(SsBleach.id("textures/entity/" + getParentModel().look(e) + "_glow.png")), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                }
            }
        }
    }

    abstract static class Base<T extends Hollow> extends MobRenderer<T, Body<T>> {
        private final Body<T> body;

        Base(EntityRendererProvider.Context c, Body<T> body, float shadow) {
            super(c, body, shadow);
            this.body = body;
            addLayer(new Skin<>(this, e -> Fine.skin(getTextureLocation(e))));
            addLayer(new Held<>(this, e -> body.name));
            addLayer(new Glow<>(this));
        }

        @Override
        protected RenderType getRenderType(T e, boolean visible, boolean ghost, boolean outlined) {
            return byCard(e, visible, outlined) ? null : super.getRenderType(e, visible, ghost, outlined);
        }

        @Override
        public ResourceLocation getTextureLocation(T e) {
            return SsBleach.id("textures/entity/" + body.look(e) + ".png");
        }
    }

    /** 0 to 1 and back over an attack, quick to strike and slow to recover. */
    static float strike(float t) {
        return t <= 0 ? 0 : t < 0.35f ? Mth.sin(t / 0.35f * Mth.HALF_PI) : Mth.cos((t - 0.35f) / 0.65f * Mth.HALF_PI);
    }

    /** One of a kind's three faces. */
    static String of(String kind, Hollow e) {
        int n = e.face(3);
        return n == 0 ? kind : kind + "_" + n;
    }

    static final class Lesser extends Base<Hollow> {
        Lesser(EntityRendererProvider.Context c) {
            super(c, new Body<>("lesser_hollow") {
                @Override
                String look(Hollow e) {
                    return of("lesser_hollow", e);
                }

                @Override
                void move(Hollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float breath = Mth.sin(age * 0.09f), w = walk * 0.62f;
                    for (int s = 0; s < 2; s++) {
                        String side = s == 0 ? "right" : "left";
                        float p = w + s * Mth.PI, front = Mth.sin(p), back = Mth.sin(p + Mth.PI * 0.85f), out = s == 0 ? 1 : -1;
                        Bone arm = m.bone(side + "_arm"), fore = m.bone(side + "_fore"), hand = m.bone(side + "_hand");
                        arm.xRot = front * 0.62f * speed;
                        arm.zRot = out * breath * 0.02f;
                        fore.xRot = -Math.max(0, Mth.cos(p)) * 0.75f * speed;
                        hand.xRot = -arm.xRot * 0.5f + Math.max(0, Mth.cos(p)) * 0.7f * speed;
                        m.bone(side + "_thigh").xRot = back * 0.6f * speed;
                        m.bone(side + "_shin").xRot = Math.max(0, Mth.cos(p + Mth.PI * 0.85f)) * 0.75f * speed;
                        m.bone(side + "_foot").xRot = -back * 0.3f * speed;
                    }
                    m.bone("root").y = Math.abs(Mth.sin(w)) * -0.9f * speed + breath * 0.12f;
                    m.bone("root").zRot = Mth.sin(w) * 0.05f * speed;
                    m.bone("chest").xRot = breath * 0.025f + Mth.cos(w * 2) * 0.05f * speed;
                    m.bone("head").yRot = yaw * 0.8f;
                    m.bone("head").xRot = pitch * 0.7f - breath * 0.03f;
                    m.bone("jaw").xRot = 0.1f + Math.max(0, breath) * 0.08f + (e.isAggressive() ? 0.2f : 0);
                    m.bone("tail").yRot = Mth.sin(age * 0.07f) * 0.18f + Mth.sin(w) * 0.2f * speed;
                    m.bone("tail2").yRot = Mth.sin(age * 0.07f - 0.8f) * 0.28f;
                    float hit = strike(attackTime);
                    if (hit > 0) {
                        // Rears back on its legs and brings the right claw down across the front.
                        m.bone("chest").xRot -= hit * 0.35f;
                        m.bone("right_arm").xRot = -hit * 1.9f;
                        m.bone("right_arm").zRot = -hit * 0.5f;
                        m.bone("right_fore").xRot = -hit * 0.5f;
                        m.bone("jaw").xRot += hit * 0.5f;
                    }
                }
            }, 0.7f);
        }
    }

    static final class Winged extends Base<Hollow> {
        Winged(EntityRendererProvider.Context c) {
            super(c, new Body<>("winged_hollow") {
                @Override
                String look(Hollow e) {
                    return of("winged_hollow", e);
                }

                @Override
                void move(Hollow e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    boolean dive = e instanceof WingedHollow w && w.isDiving();
                    float beat = age * (dive ? 0.15f : 0.42f), up = Mth.sin(beat), late = Mth.sin(beat - 0.9f), later = Mth.sin(beat - 1.7f);
                    for (int s = 0; s < 2; s++) {
                        String side = s == 0 ? "right" : "left";
                        float out = s == 0 ? 1 : -1;
                        m.bone(side + "_wing").zRot = out * (dive ? -0.3f + up * 0.05f : up * 0.62f);
                        m.bone(side + "_wing").yRot = out * (dive ? 0.75f : 0);
                        m.bone(side + "_wing2").zRot = out * (dive ? -0.1f : late * 0.5f);
                        m.bone(side + "_wing2").yRot = out * (dive ? 0.55f : 0);
                        m.bone(side + "_wing3").zRot = out * (dive ? 0 : later * 0.45f);
                        m.bone(side + "_leg").xRot = dive ? -1.1f : 0.5f + late * 0.08f;
                    }
                    m.bone("body").y = dive ? 0 : up * 1.2f;
                    m.bone("body").xRot = dive ? 0.5f : -0.12f;
                    m.bone("neck").xRot = dive ? -0.25f : 0.1f + late * 0.05f;
                    m.bone("neck").yRot = yaw * 0.4f;
                    m.bone("head").yRot = yaw * 0.5f;
                    m.bone("head").xRot = pitch * 0.6f;
                    m.bone("jaw").xRot = dive ? 0.5f : 0.08f;
                    m.bone("tail").xRot = late * 0.14f;
                    m.bone("tail2").xRot = later * 0.2f;
                    m.bone("tail3").xRot = Mth.sin(beat - 2.4f) * 0.26f;
                    m.bone("tail").yRot = Mth.sin(age * 0.06f) * 0.12f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.06f - 0.7f) * 0.18f;
                }
            }, 0.6f);
        }
    }

    static final class Fisher extends Base<GrandFisher> {
        Fisher(EntityRendererProvider.Context c) {
            super(c, new Body<>("grand_fisher") {
                @Override
                void move(GrandFisher e, SkinnedMesh m, float walk, float speed, float age, float yaw, float pitch) {
                    float w = walk * 0.34f, breath = Mth.sin(age * 0.06f), partial = age - e.tickCount, t = e.stateTicks() + partial;
                    Bone root = m.bone("root");
                    for (int s = 0; s < 2; s++) {
                        String side = s == 0 ? "right" : "left";
                        float p = w + s * Mth.PI, lift = Math.max(0, Mth.cos(p)), liftBack = Math.max(0, Mth.cos(p + 2.6f));
                        m.bone(side + "_arm").xRot = Mth.sin(p) * 0.5f * speed;
                        m.bone(side + "_fore").xRot = -lift * 0.6f * speed;
                        m.bone(side + "_hand").xRot = lift * 0.6f * speed;
                        m.bone(side + "_thigh").xRot = Mth.sin(p + 2.6f) * 0.45f * speed;
                        m.bone(side + "_shin").xRot = liftBack * 0.55f * speed;
                    }
                    root.y = breath * 0.5f - Math.abs(Mth.sin(w)) * 1.4f * speed;
                    root.zRot = Mth.sin(w) * 0.045f * speed;
                    m.bone("chest").xRot = breath * 0.02f;
                    m.bone("head").yRot = yaw * 0.6f;
                    m.bone("head").xRot = pitch * 0.4f;
                    m.bone("jaw").xRot = 0.05f + Math.max(0, breath) * 0.06f;
                    m.bone("tail").yRot = Mth.sin(age * 0.05f) * 0.2f;
                    m.bone("tail2").yRot = Mth.sin(age * 0.05f - 0.8f) * 0.3f;
                    String[] lure = {"lure", "lure2", "lure3", "lure4"};
                    for (int i = 0; i < 4; i++) {
                        m.bone(lure[i]).xRot = Mth.sin(age * 0.07f - i * 0.7f) * 0.06f;
                        m.bone(lure[i]).zRot = Mth.sin(age * 0.045f - i * 0.6f) * 0.09f;
                    }
                    switch (e.state()) {
                        case BURIED, UNDER -> {
                            // Only the light shows, swaying above the sand where a lantern might hang.
                            root.y = e.state() == GrandFisher.State.UNDER ? 95 : 57;
                            m.bone("lure").y = -24;
                            root.zRot = root.xRot = 0;
                            m.bone("lure").xRot = -0.12f + Mth.sin(age * 0.05f) * 0.08f;
                            m.bone("lure2").xRot = 0.3f;
                        }
                        case RISING -> {
                            float k = Math.min(1, t / 12);
                            root.y = 57 * (1 - k) * (1 - k);
                            root.xRot = -Mth.sin(k * Mth.PI) * 0.55f;
                            m.bone("jaw").xRot = 0.75f * Mth.sin(Math.min(1, t / 20) * Mth.PI);
                            m.bone("head").xRot = -0.3f * Mth.sin(k * Mth.PI);
                            arms(m, -1.5f * Mth.sin(k * Mth.PI), 0.3f);
                        }
                        case SWIPE -> {
                            float back = Math.min(1, t / GrandFisher.SWIPE_HIT), hit = Mth.clamp((t - GrandFisher.SWIPE_HIT) / 5, 0, 1), rest = 1 - Mth.clamp((t - GrandFisher.SWIPE_HIT - 6) / 8, 0, 1);
                            String side = e.swipesLeft() ? "left" : "right";
                            float out = e.swipesLeft() ? -1 : 1;
                            m.bone(side + "_arm").xRot = (-1.25f * back + 0.5f * hit) * rest;
                            m.bone(side + "_arm").yRot = out * (0.75f * back - 1.75f * hit) * rest;
                            m.bone(side + "_fore").xRot = -0.55f * back * rest;
                            m.bone("chest").yRot = out * (0.3f * back - 0.65f * hit) * rest;
                            m.bone("jaw").xRot = 0.4f * back * rest;
                        }
                        case LEAP -> {
                            boolean air = t > GrandFisher.LEAP_JUMP;
                            float crouch = Math.min(1, t / GrandFisher.LEAP_JUMP);
                            root.y = air ? 0 : 7 * crouch;
                            root.xRot = air ? -0.3f : 0.12f * crouch;
                            arms(m, air ? -1.3f : 0.35f * crouch, air ? 0.35f : 0);
                            m.bone("right_thigh").xRot = m.bone("left_thigh").xRot = air ? 0.7f : -0.4f * crouch;
                            m.bone("jaw").xRot = air ? 0.65f : 0.1f;
                        }
                        case DIGGING -> {
                            float k = Math.min(1, t / GrandFisher.DIG);
                            root.y = 90 * k * k;
                            root.xRot = 0.5f * Mth.sin(k * Mth.HALF_PI);
                            m.bone("right_arm").xRot = -0.6f + Mth.sin(t * 1.3f) * 0.7f;
                            m.bone("left_arm").xRot = -0.6f - Mth.sin(t * 1.3f) * 0.7f;
                        }
                        case ROAR -> {
                            float k = Mth.sin(Mth.clamp(t / GrandFisher.ROAR, 0, 1) * Mth.PI);
                            m.bone("head").xRot = -0.45f * k;
                            m.bone("jaw").xRot = 0.8f * k;
                            m.bone("chest").xRot = -0.18f * k;
                            m.bone("head").zRot = Mth.sin(age * 1.7f) * 0.04f * k;
                        }
                        default -> {
                        }
                    }
                }

                private void arms(SkinnedMesh m, float x, float out) {
                    m.bone("right_arm").xRot = m.bone("left_arm").xRot = x;
                    m.bone("right_arm").zRot = -out;
                    m.bone("left_arm").zRot = out;
                }
            }, 2.2f);
        }

        @Override
        public void render(GrandFisher e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            shadowRadius = e.isHidden() ? 0 : 2.2f;
            super.render(e, yaw, partial, pose, buffers, light);
        }

        @Override
        public boolean shouldRender(GrandFisher e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
            // Its lure reaches well outside its own box.
            return f.isVisible(e.getBoundingBox().inflate(3));
        }

        @Override
        protected float getFlipDegrees(GrandFisher e) {
            return 0;
        }

        @Override
        protected void setupRotations(GrandFisher e, PoseStack pose, float age, float yaw, float partial) {
            super.setupRotations(e, pose, age, yaw, partial);
            if (e.deathTime > 0) {
                pose.translate(0, -Math.min(1, (e.deathTime + partial) / 40f) * 2.6f, 0); // sinks back into the sand
            }
        }
    }
}
