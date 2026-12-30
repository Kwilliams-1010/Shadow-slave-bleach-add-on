package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ssbleach.zanpakuto.Heft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** How somebody stands with a weapon, and how they swing it: from outside, and through their own eyes. */
final class Stance {
    private Stance() {
    }

    /** x, y and z of the arm with the weapon, and how the body's turned: at rest, drawn back, and at the end of the swing. */
    private record Moves(float[] rest, float[] back, float[] end) {
    }

    private static final java.util.Map<Heft.Swing, Moves> MOVES = new java.util.EnumMap<>(java.util.Map.of(
            Heft.Swing.PAIR, new Moves(new float[] {-0.55f, 0.10f, 0.12f, 0.12f}, new float[] {-2.30f, 0.55f, 0.45f, 0.40f}, new float[] {-0.45f, -0.90f, -0.15f, -0.35f}),
            Heft.Swing.CUT, new Moves(new float[] {-0.62f, -0.42f, 0.05f, 0.06f}, new float[] {-2.45f, 0.25f, 0.25f, 0.45f}, new float[] {-0.25f, -0.95f, -0.10f, -0.45f}),
            Heft.Swing.SWEEP, new Moves(new float[] {-0.70f, -0.40f, 0.10f, 0.16f}, new float[] {-0.78f, 1.05f, 0.35f, 0.80f}, new float[] {-0.62f, -1.15f, -0.20f, -0.80f}),
            Heft.Swing.HEAVY, new Moves(new float[] {-0.80f, -0.45f, 0, 0.10f}, new float[] {-2.60f, 0.45f, 0.20f, 0.55f}, new float[] {-0.40f, -0.85f, 0, -0.45f}),
            Heft.Swing.SLAM, new Moves(new float[] {-0.62f, -0.45f, 0, 0.12f}, new float[] {-3.05f, -0.15f, 0, 0.12f}, new float[] {-0.15f, -0.35f, 0, -0.10f}),
            Heft.Swing.SPIN, new Moves(new float[] {-0.95f, -0.55f, 0, 0.05f}, new float[] {-0.95f, 0.95f, 0.80f, 0.85f}, new float[] {-0.60f, -1.20f, -0.75f, -0.85f}),
            Heft.Swing.THRUST, new Moves(new float[] {-0.50f, -0.15f, 0.05f, 0.22f}, new float[] {0.15f, 0.10f, 0.15f, 0.55f}, new float[] {-0.98f, -0.20f, 0, -0.65f}),
            Heft.Swing.LIGHT, new Moves(new float[] {-0.42f, -0.10f, 0.08f, 0.10f}, new float[] {-1.60f, 0.80f, 0.35f, 0.40f}, new float[] {-0.80f, -0.85f, 0, -0.45f})));

    /** How far through the swing it is: back a little, through quickly, and home again. Below 0 is back, 1 is the end of it. */
    private static float[] at(Moves m, float t) {
        if (t <= 0) {
            return m.rest;
        }
        float[] a, b;
        float k;
        if (t < 0.22f) {
            a = m.rest;
            b = m.back;
            k = SceneView.ease(0, 0.22f, t);
        } else if (t < 0.62f) {
            a = m.back;
            b = m.end;
            k = (t - 0.22f) / 0.40f;
            k = 1 - (1 - k) * (1 - k);
        } else {
            a = m.end;
            b = m.rest;
            k = SceneView.ease(0.62f, 1, t);
        }
        float[] out = new float[4];
        for (int i = 0; i < 4; i++) {
            out[i] = Mth.lerp(k, a[i], b[i]);
        }
        return out;
    }

    private static final HumanoidModel.ArmPose ONE = HumanoidModel.ArmPose.create("SSBLEACH_ONE", false, Stance::stand), BOTH = HumanoidModel.ArmPose.create("SSBLEACH_BOTH", true, Stance::stand);

    /** The game counts the ways an arm can be held the first time it draws anybody, and any that come after that would stop it. So these are made while it starts. */
    static void early() {
    }

    static HumanoidModel.ArmPose pose(LivingEntity who, ItemStack s) {
        Heft h = Heft.of(s);
        if (h == null || h == Heft.BOW || who.isUsingItem() || who.isSwimming() || who.isFallFlying()) {
            return null;
        }
        return h.swing.both && who.getOffhandItem().isEmpty() ? BOTH : ONE;
    }

    private static void stand(HumanoidModel<?> model, LivingEntity who, HumanoidArm side) {
        Heft h = Heft.of(who.getMainHandItem());
        if (h == null) {
            return;
        }
        boolean right = side == HumanoidArm.RIGHT, both = h.swing.both && who.getOffhandItem().isEmpty();
        float o = right ? 1 : -1, t = who.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND ? 0 : model.attackTime;
        ModelPart arm = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
        float[] v = at(MOVES.get(h.swing), t);
        float walk = arm.xRot, turn = v[3] * o; // what walking had made of it
        model.body.yRot = turn;
        for (ModelPart p : new ModelPart[] {model.rightArm, model.leftArm}) { // the shoulders go round with the chest
            float s = p == model.rightArm ? -1 : 1;
            p.x = s * Mth.cos(turn) * 5;
            p.z = -s * Mth.sin(turn) * 5;
        }
        float look = Mth.clamp(model.head.xRot, -0.9f, 0.7f) * (t > 0 ? 0.6f : 0.25f);
        arm.xRot = v[0] + look + (t > 0 ? 0 : walk * 0.12f);
        arm.yRot = v[1] * o + turn;
        arm.zRot = v[2] * o;
        if (h.pair() && who.getOffhandItem().isEmpty()) { // the other sword a moment behind the first, from the other side
            float[] u = at(MOVES.get(h.swing), Math.max(0, (t - 0.16f) / 0.84f));
            other.xRot = u[0] + look + (t > 0 ? 0 : 0.12f);
            other.yRot = -u[1] * o + turn;
            other.zRot = -u[2] * o;
        } else if (both) { // the other hand follows it, a little lower on the grip
            other.xRot = v[0] + look - 0.12f;
            other.yRot = -(v[1] * -0.35f - 0.78f) * o + turn + (v[1] + 0.42f) * 0.55f * o;
            other.zRot = v[2] * o * 0.4f;
        } else if (t > 0) {
            other.yRot += turn;
            other.xRot += turn * o * 0.6f;
        }
        if (model.attackTime > 0 && who.swingingArm != net.minecraft.world.InteractionHand.OFF_HAND) {
            model.attackTime = 0; // the game's own swing would go on top of this one
        }
    }

    /** Through their own eyes. @return false to leave it to the game */
    static boolean own(PoseStack pose, LocalPlayer who, HumanoidArm side, ItemStack s, float equip, float swing) {
        Heft h = Heft.of(s);
        if (h == null || h == Heft.BOW || who.isUsingItem() || side != who.getMainArm() && !Pair.isMate(s)) {
            return false;
        }
        float o = side == HumanoidArm.RIGHT ? 1 : -1, back = SceneView.ease(0, 0.2f, swing) * (1 - SceneView.ease(0.2f, 0.55f, swing)), cut = SceneView.ease(0.18f, 0.55f, swing) * (1 - SceneView.ease(0.6f, 1, swing));
        pose.translate(o * 0.56f, -0.52f - equip * 0.6f, -0.72f);
        switch (h.swing) {
            case SLAM, HEAVY -> { // up, and down through the middle
                pose.translate(-o * 0.42f * cut, 0.30f * back - 0.10f * cut, -0.18f * cut);
                pose.mulPose(Axis.XP.rotationDegrees(38 * back - 82 * cut));
                pose.mulPose(Axis.ZP.rotationDegrees(o * (h.swing == Heft.Swing.SLAM ? 6 : 26) * cut));
            }
            case SWEEP, SPIN -> { // across, from one side to the other
                pose.translate(o * (0.20f * back - 0.95f * cut), 0.05f * cut, -0.10f * cut);
                pose.mulPose(Axis.YP.rotationDegrees(o * (-34 * back + 78 * cut)));
                pose.mulPose(Axis.ZP.rotationDegrees(o * (h.swing == Heft.Swing.SPIN ? 120 : 62) * cut));
                pose.mulPose(Axis.XP.rotationDegrees(-26 * cut));
            }
            case THRUST -> {
                pose.translate(-o * 0.30f * cut, 0.12f * cut, 0.22f * back - 0.75f * cut);
                pose.mulPose(Axis.XP.rotationDegrees(-34 * cut));
                pose.mulPose(Axis.YP.rotationDegrees(o * 10 * cut));
            }
            default -> { // down across the body
                pose.translate(-o * 0.62f * cut, 0.16f * back - 0.06f * cut, -0.12f * cut);
                pose.mulPose(Axis.YP.rotationDegrees(o * (-16 * back + 40 * cut)));
                pose.mulPose(Axis.XP.rotationDegrees(26 * back - 66 * cut));
                pose.mulPose(Axis.ZP.rotationDegrees(o * 40 * cut));
            }
        }
        return true;
    }

    /** How the light it leaves is tilted: flat for a sweep, upright for something that comes straight down. */
    static float tilt(ItemStack s) {
        Heft h = Heft.of(s);
        return h == null ? 24 : switch (h.swing) {
            case SLAM -> 82;
            case HEAVY -> 58;
            case SWEEP, SPIN -> 8;
            case THRUST -> 70;
            default -> 36;
        };
    }
}
