package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.client.Loft.Ring;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** The robes as worn. The skeleton is a normal humanoid's; the cloth on it is smooth and is drawn here. */
public final class RobeModel extends HumanoidModel<LivingEntity> {
    enum Piece { ROBE, HAKAMA, HAORI }

    // Places on the sheets that tools/mesh.py paints.
    private static final int[] BODY = {0, 0, 512, 512}, SLEEVE = {512, 0, 512, 512}, SASH = {0, 512, 512, 96}, KNOT = {512, 512, 128, 128}, INSIDE = {640, 512, 64, 64},
            FOOT = {0, 640, 512, 256}, SOLE = {512, 640, 512, 128}, WAIST = {0, 0, 512, 256}, LEG = {0, 256, 512, 768}, BOW = {512, 0, 128, 256}, LEG_INSIDE = {640, 0, 64, 64},
            SKIRT = {512, 768, 512, 256}, COAT = {0, 640, 512, 384}, COAT_INSIDE = {640, 512, 64, 64};

    /** Cloth hangs in soft corners. The arms are closer to the arm's own box, so the sleeve can sit right on it. */
    private static final float SOFT = 4.5f, TIGHT = 11;

    // Loose on the chest, gathered by the sash, then open again down over the legs.
    private static final Loft ROBE_BODY = new Loft(40, SOFT, 0, 11, 0.16f, BODY, ring(-0.6f, 2.4f, 1.9f), ring(-0.35f, 4.1f, 2.35f), ring(1, 4.6f, 2.65f), ring(4, 4.85f, 2.95f), ring(7.4f, 5.05f, 3.15f), ring(8.7f, 4.9f, 2.95f), ring(9.2f, 4.5f, 2.6f));
    private static final Loft SASH_BAND = new Loft(28, SOFT, 0, SASH, ring(8.8f, 4.5f, 2.6f), ring(9, 4.86f, 2.92f), ring(10, 4.94f, 3), ring(11, 4.86f, 2.92f), ring(11.2f, 4.5f, 2.6f));
    private static final Loft ROBE_SKIRT = new Loft(64, SOFT, 0.012f, 12, 0.6f, SKIRT, ring(10.8f, 4.65f, 2.75f), ring(12.5f, 5, 3.1f), ring(15, 5.4f, 3.55f), ring(17.5f, 5.8f, 4), ring(20, 6.15f, 4.4f));
    private static final Loft SKIRT_LINING = new Loft(64, SOFT, 0.012f, 12, 0.6f, INSIDE, ring(10.8f, 4.58f, 2.68f), ring(12.5f, 4.93f, 3.03f), ring(15, 5.33f, 3.48f), ring(17.5f, 5.73f, 3.93f), ring(20, 6.08f, 4.33f));
    private static final Loft BACK_KNOT = new Loft(12, SOFT, 0, KNOT, new Ring(8.4f, 0, 3.1f, 0.2f, 0.1f), new Ring(8.8f, 0, 3.25f, 1.8f, 0.5f), new Ring(10, 0, 3.3f, 0.85f, 0.75f), new Ring(11.3f, 0, 3.25f, 1.8f, 0.5f), new Ring(11.7f, 0, 3.1f, 0.2f, 0.1f));
    private static final Loft FEET = new Loft(20, SOFT, 0, FOOT, ring(7.6f, 2.25f, 2.25f), ring(9.4f, 2.3f, 2.3f), new Ring(11, 0, -0.1f, 2.36f, 2.5f), new Ring(11.7f, 0, -0.15f, 2.34f, 2.55f));
    private static final Loft SOLES = new Loft(20, SOFT, 0, SOLE, new Ring(11.5f, 0, -0.2f, 2.4f, 2.7f), new Ring(11.65f, 0, -0.2f, 2.55f, 2.95f), new Ring(12.05f, 0, -0.2f, 2.55f, 2.95f), new Ring(12.12f, 0, -0.2f, 0.1f, 0.1f));
    // The hakama: wide, and long enough to rest on the feet.
    private static final Loft HAKAMA_WAIST = new Loft(28, SOFT, 0, WAIST, ring(7.4f, 4.4f, 2.45f), ring(9.5f, 4.55f, 2.62f), ring(12.9f, 4.5f, 2.85f));
    private static final Loft HAKAMA_LEG = new Loft(48, SOFT, 0, 9, 0.5f, LEG, ring(-0.6f, 2.34f, 2.5f), ring(2, 2.62f, 2.85f), ring(5, 2.85f, 3.2f), ring(8, 3.15f, 3.6f), ring(11.4f, 3.5f, 4.05f));
    private static final Loft HAKAMA_HEM = new Loft(48, SOFT, 0, 9, 0.5f, LEG_INSIDE, ring(-0.6f, 2.27f, 2.43f), ring(2, 2.55f, 2.78f), ring(5, 2.78f, 3.13f), ring(8, 3.08f, 3.53f), ring(11.4f, 3.43f, 3.98f));
    private static final Loft[] BOW_ENDS = {
            new Loft(10, SOFT, 0, BOW, new Ring(10.4f, 0.1f, -3, 0.5f, 0.2f), new Ring(11.4f, 0.35f, -3.2f, 0.5f, 0.22f), new Ring(14.8f, 0.8f, -3.8f, 0.75f, 0.16f)),
            new Loft(10, SOFT, 0, BOW, new Ring(10.4f, -0.1f, -3, 0.5f, 0.2f), new Ring(11.4f, -0.35f, -3.2f, 0.5f, 0.22f), new Ring(13.9f, -0.75f, -3.7f, 0.72f, 0.16f)),
            new Loft(12, SOFT, 0, BOW, new Ring(9.4f, 0, -2.95f, 0.3f, 0.1f), new Ring(9.7f, 0, -3.1f, 1, 0.42f), new Ring(10.6f, 0, -3.1f, 1, 0.42f), new Ring(10.9f, 0, -2.95f, 0.3f, 0.1f))};
    private static final Loft COAT_CLOTH = coat(COAT, 0), COAT_LINING = coat(COAT_INSIDE, -0.07f);

    /** Under the coat a Bankai brings, the robes lie close and have no skirts of their own. */
    boolean under;
    private final Piece piece;
    private final Loft[] sleeves, cuffs;

    RobeModel(ModelPart humanoid, Piece piece) {
        super(humanoid);
        this.piece = piece;
        float loose = piece == Piece.HAORI ? 0.14f : 0;
        sleeves = new Loft[]{sleeve(-1, loose), sleeve(1, loose)};
        cuffs = new Loft[]{cuff(-1, loose), cuff(1, loose)};
    }

    private static Ring ring(float y, float rx, float rz) {
        return new Ring(y, 0, 0, rx, rz);
    }

    /** Follows the arm all the way to the wrist. {@code d} is the thickness of a coat over it. */
    private static Loft sleeve(float x, float d) {
        return new Loft(24, TIGHT, 0, SLEEVE, new Ring(-2.85f - d, x * 0.8f, 0, 0.05f, 0.05f), new Ring(-2.78f - d, x * 0.9f, 0, 1.3f + d, 1.3f + d), new Ring(-2.55f - d, x, 0, 2.1f + d, 2.1f + d), new Ring(-2.2f, x, 0, 2.42f + d, 2.42f + d), new Ring(-1, x, 0, 2.43f + d, 2.43f + d), new Ring(2, x, 0, 2.43f + d, 2.43f + d),
                new Ring(6, x, 0, 2.42f + d, 2.42f + d), new Ring(9.1f, x, 0, 2.42f + d, 2.42f + d), new Ring(9.3f, x, 0, 2.5f + d, 2.5f + d), new Ring(9.7f, x, 0, 2.5f + d, 2.5f + d));
    }

    private static Loft cuff(float x, float d) {
        return new Loft(24, TIGHT, 0, INSIDE, new Ring(9.7f, x, 0, 2.5f + d, 2.5f + d), new Ring(9.72f, x, 0, 2.1f, 2.1f));
    }

    private static Loft coat(int[] uv, float d) {
        return new Loft(72, SOFT, 0.085f, 11, 0.75f, uv, ring(-0.8f, 2.7f + d, 2.3f + d), ring(-0.55f, 4.4f + d, 2.8f + d), ring(1, 5 + d, 3.1f + d), ring(6, 5.3f + d, 3.45f + d), ring(11, 5.45f + d, 3.6f + d), ring(16, 6.1f + d, 4.35f + d), ring(22.6f, 6.95f + d, 5.2f + d));
    }

    private void on(ModelPart part, PoseStack pose, Consumer<PoseStack> draw) {
        if (part.visible) {
            pose.pushPose();
            part.translateAndRotate(pose);
            draw.accept(pose);
            pose.popPose();
        }
    }

    /** Below the hips the coat is carried by the legs: pushed out by whichever one swings into it. */
    private Loft.Sway legs() {
        float left = leftLeg.xRot, right = rightLeg.xRot;
        // However far the body leans, cloth still hangs straight down.
        float hang = -body.xRot;
        return (p, front) -> {
            float below = p.y - 11;
            if (below <= 0) {
                return;
            }
            float side = Math.max(0, Math.min(1, p.x / 6 + 0.5f));
            float leg = right + (left - right) * side;
            float push = front > 0 ? Math.min(0, leg) * Math.min(1, front * 1.6f) : Math.max(0, leg) * Math.min(1, -front * 1.6f);
            // It bends away from the hip instead of swinging like a board.
            float bend = Math.min(1, below / 7);
            push = Math.max(-1.35f, Math.min(1.1f, push * 0.95f)) * bend * (2 - bend) + hang;
            // Crouching sets the legs further back than the hips: leave them room.
            p.z += (float) Math.sin(push) * below + (crouching && front < 0 ? 1.5f * -front * Math.min(1, below / 3) : 0);
            p.y -= (1 - (float) Math.cos(push)) * below;
        };
    }

    @Override
    public void setupAnim(LivingEntity e, float a, float b, float c, float d, float f) {
        if (!(e instanceof ArmorStand)) {
            super.setupAnim(e, a, b, c, d, f);
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
        pose.pushPose();
        if (young) {
            pose.scale(0.5f, 0.5f, 0.5f);
            pose.translate(0, 1.5f, 0);
        }
        class Pen {
            void draw(PoseStack at, Loft.Sway sway, Loft... cloth) {
                for (Loft l : cloth) {
                    l.draw(at, out, light, overlay, r, g, b, a, sway);
                }
            }
        }
        Pen pen = new Pen();
        if (under) {
            on(body, pose, p -> {
                p.scale(0.85f, 1, 0.86f);
                if (piece == Piece.HAKAMA) {
                    pen.draw(p, null, HAKAMA_WAIST);
                } else {
                    pen.draw(p, null, ROBE_BODY, SASH_BAND);
                }
            });
            if (piece == Piece.HAKAMA) {
                for (ModelPart leg : new ModelPart[] {rightLeg, leftLeg}) {
                    on(leg, pose, p -> {
                        p.scale(0.88f, 1, 0.8f);
                        pen.draw(p, null, HAKAMA_LEG, HAKAMA_HEM);
                    });
                }
            }
        } else switch (piece) {
            case ROBE -> on(body, pose, p -> {
                pen.draw(p, null, ROBE_BODY, SASH_BAND, BACK_KNOT);
                pen.draw(p, legs(), ROBE_SKIRT, SKIRT_LINING);
            });
            case HAKAMA -> {
                on(body, pose, p -> {
                    pen.draw(p, null, HAKAMA_WAIST);
                    pen.draw(p, legs(), BOW_ENDS);
                });
                on(rightLeg, pose, p -> pen.draw(p, null, HAKAMA_LEG, HAKAMA_HEM));
                on(leftLeg, pose, p -> pen.draw(p, null, HAKAMA_LEG, HAKAMA_HEM));
            }
            case HAORI -> on(body, pose, p -> {
                pen.draw(p, null, ROBE_BODY, SASH_BAND);
                pen.draw(p, legs(), ROBE_SKIRT, SKIRT_LINING, COAT_LINING, COAT_CLOTH);
            });
        }
        if (piece != Piece.HAKAMA) {
            on(rightArm, pose, p -> pen.draw(p, null, sleeves[0], cuffs[0]));
            on(leftArm, pose, p -> pen.draw(p, null, sleeves[1], cuffs[1]));
        }
        if (piece == Piece.ROBE && !body.visible) {
            on(rightLeg, pose, p -> pen.draw(p, null, FEET, SOLES));
            on(leftLeg, pose, p -> pen.draw(p, null, FEET, SOLES));
        }
        pose.popPose();
    }
}
