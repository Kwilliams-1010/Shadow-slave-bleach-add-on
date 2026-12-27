package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.kin.Within;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** You, gone dark, with your own face covered. */
final class WithinRenderer extends LivingEntityRenderer<Within, PlayerModel<Within>> {
    private static final float DARK = 0.30f;
    private final PlayerModel<Within> wide, slim;

    WithinRenderer(EntityRendererProvider.Context c) {
        super(c, new Shade(c.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        wide = model;
        slim = new Shade(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ItemInHandLayer<>(this, c.getItemInHandRenderer()));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, Within e, float walk, float speed, float partial, float age, float yaw, float pitch) {
                int[] k = ClientKin.of(e.owner()).clone(); // whatever they are, seen from the other side
                k[0] = (e.shape() > 0 ? com.ssbleach.kin.Kin.HOLLOW : com.ssbleach.kin.Kin.BEARER).ordinal();
                k[1] = e.shape() > 0 ? e.shape() : e.masked() ? 1 : 0;
                KinLayer.draw(k, getParentModel(), pose, buffers, light, getOverlayCoords(e, 0), walk, speed, age, e.shape() > 0 ? 1 - 0.18f * e.cracks() : 0.8f);
            }
        });
    }

    private static final class Shade extends PlayerModel<Within> {
        Shade(ModelPart root, boolean slim) {
            super(root, slim);
        }

        private static float ease(float t, float from, float to) {
            float k = Mth.clamp((t - from) / (to - from), 0, 1);
            return k * k * (3 - 2 * k);
        }

        private static float cut(float t, float hit) {
            float k = Mth.clamp((t - hit + 4) / 5, 0, 1);
            return k * k * k;
        }

        @Override
        public void setupAnim(Within e, float walk, float speed, float age, float yaw, float pitch) {
            super.setupAnim(e, walk, speed, age, yaw, pitch);
            float t = e.moveTicks() + age - e.tickCount;
            switch (e.state()) {
                case CUTS -> {
                    boolean third = t > Within.CUT_TWO + 3, two = t > Within.CUT_ONE + 3;
                    float k = cut(t, third ? Within.CUT_THREE : two ? Within.CUT_TWO : Within.CUT_ONE), way = two ? -1 : 1;
                    if (third && e.masked()) {
                        rightArm.xRot = leftArm.xRot = Mth.lerp(k, -2.9f * ease(t, Within.CUT_TWO + 3, Within.CUT_THREE - 4), -0.5f);
                        body.xRot = -0.15f + 0.5f * k;
                    } else if (t < (e.masked() ? Within.LONG_CUTS : Within.CUTS) - 6) {
                        rightArm.xRot = -1.35f;
                        rightArm.yRot = way * Mth.lerp(k, 1.0f, -1.0f);
                        body.yRot = way * Mth.lerp(k, 0.45f, -0.45f);
                    }
                }
                case LUNGE -> {
                    float back = ease(t, 0, Within.LUNGE_GO - 2), go = cut(t, Within.LUNGE_GO + 1), k = 1 - ease(t, Within.LUNGE - 8, Within.LUNGE);
                    rightArm.xRot = Mth.lerp(k, rightArm.xRot, Mth.lerp(go, 0.8f * back, -1.55f));
                    body.yRot = k * Mth.lerp(go, 0.5f * back, -0.4f);
                    leftArm.xRot = Mth.lerp(k, leftArm.xRot, 0.7f * go);
                }
                case HOWL, CRACK, UP -> {
                    float k = ease(t, 0, 10) * (1 - ease(t, 32, 42));
                    head.xRot = Mth.lerp(k, head.xRot, -0.7f);
                    rightArm.zRot = Mth.lerp(k, rightArm.zRot, 1.0f);
                    leftArm.zRot = Mth.lerp(k, leftArm.zRot, -1.0f);
                    rightArm.xRot = Mth.lerp(k, rightArm.xRot, 0.3f);
                    leftArm.xRot = Mth.lerp(k, leftArm.xRot, 0.3f);
                }
                case EMERGE -> {
                    float k = cut(t, Within.EMERGE_HIT), off = ease(t, Within.EMERGE - 10, Within.EMERGE);
                    rightArm.xRot = Mth.lerp(off, Mth.lerp(k, -2.8f, -0.4f), rightArm.xRot);
                }
                case KNEEL, FADE -> { // on one knee, head down
                    float k = e.state() == Within.Move.FADE ? 1 : ease(t, 0, 14);
                    for (ModelPart p : new ModelPart[] {head, body, rightArm, leftArm, rightLeg, leftLeg}) {
                        p.y += 6 * k;
                    }
                    rightLeg.xRot = 1.35f * k;
                    leftLeg.xRot = -1.35f * k;
                    leftLeg.y -= 0.5f * k;
                    rightLeg.y -= 3.5f * k;
                    head.xRot = 0.55f * k;
                    rightArm.xRot = -0.55f * k;
                    leftArm.xRot = -0.75f * k;
                }
                default -> { }
            }
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
            super.renderToBuffer(pose, out, light, overlay, r * DARK, g * DARK, b * DARK * 1.25f, a);
        }
    }

    private static PlayerInfo info(Within e) {
        var net = Minecraft.getInstance().getConnection();
        return net == null || e.owner() == null ? null : net.getPlayerInfo(e.owner());
    }

    @Override
    public void render(Within e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        PlayerInfo i = info(e);
        model = (i != null ? i.getModelName() : e.owner() == null ? "default" : DefaultPlayerSkin.getSkinModelName(e.owner())).equals("slim") ? slim : wide;
        model.setAllVisible(true);
        model.crouching = false;
        model.rightArmPose = e.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        float t = e.moveTicks() + partial, down = switch (e.state()) {
            case RISE -> 1 - Shade.ease(t, 4, 26);
            case SINK -> Shade.ease(t, 0, Within.SINK - 2);
            case EMERGE -> 1 - Shade.ease(t, 0, 7);
            case FADE -> 0.9f * Shade.ease(t, 20, Within.FADE);
            default -> 0;
        };
        pose.pushPose();
        pose.translate(0, -2.3 * down, 0);
        super.render(e, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void scale(Within e, PoseStack pose, float partial) {
        pose.scale(0.9375f, 0.9375f, 0.9375f);
    }

    @Override
    protected boolean shouldShowName(Within e) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(Within e) {
        PlayerInfo i = info(e);
        return i != null ? i.getSkinLocation() : e.owner() == null ? DefaultPlayerSkin.getDefaultSkin() : DefaultPlayerSkin.getDefaultSkin(e.owner());
    }
}
