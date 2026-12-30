package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ssbleach.zanpakuto.Heft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;

/** One zanpakutō that's two swords. The second is only there to be seen: it's in the other hand whenever that hand is empty, and it's part of the first in every other way. */
final class Pair {
    private static final String MATE = "mate";
    private static ItemStack first = ItemStack.EMPTY, second = ItemStack.EMPTY;

    private Pair() {
    }

    static boolean isMate(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean(MATE);
    }

    /** The short sword for somebody's other hand, or nothing. */
    static ItemStack of(LivingEntity who) {
        ItemStack s = who.getMainHandItem();
        Heft h = Heft.of(s);
        if (h == null || !h.pair() || !who.getOffhandItem().isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (first != s || !ItemStack.isSameItemSameTags(strip(second), s)) {
            second = s.copy();
            second.getOrCreateTag().putBoolean(MATE, true);
            first = s;
        }
        return second;
    }

    private static ItemStack strip(ItemStack s) {
        if (!isMate(s)) {
            return s;
        }
        ItemStack out = s.copy();
        out.getTag().remove(MATE);
        return out;
    }

    static void add(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r = e.getSkin(skin);
            if (r != null) {
                r.addLayer(new InHand(r));
            }
        }
    }

    private static final class InHand extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        InHand(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer who, float a, float b, float c, float d, float f, float g) {
            ItemStack s = of(who);
            if (s.isEmpty() || who.isInvisible()) {
                return;
            }
            HumanoidArm side = who.getMainArm().getOpposite();
            boolean left = side == HumanoidArm.LEFT;
            pose.pushPose();
            getParentModel().translateToHand(side, pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((left ? -1 : 1) / 16f, 0.125f, -0.625f);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(who, s, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, light);
            pose.popPose();
        }
    }

    /** Through their own eyes, where an empty other hand isn't drawn at all. */
    static void onHand(RenderHandEvent e) {
        LocalPlayer who = Minecraft.getInstance().player;
        if (who == null || e.getHand() != InteractionHand.OFF_HAND || e.isCanceled() || who.isInvisible()) {
            return;
        }
        ItemStack s = of(who);
        if (s.isEmpty()) {
            return;
        }
        HumanoidArm side = who.getMainArm().getOpposite();
        boolean left = side == HumanoidArm.LEFT;
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        float t = who.swingingArm == InteractionHand.MAIN_HAND || who.swingingArm == null ? who.getAttackAnim(e.getPartialTick()) : 0;
        if (Stance.own(pose, who, side, s, 0, Math.max(0, (t - 0.16f) / 0.84f))) {
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(who, s, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left, pose, e.getMultiBufferSource(), e.getPackedLight());
        }
        pose.popPose();
    }
}
