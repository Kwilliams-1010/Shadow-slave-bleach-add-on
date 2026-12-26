package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.captain.Decoy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** Draws a decoy as the player it copies: same skin, same clothes, same sword. */
final class DecoyRenderer extends LivingEntityRenderer<Decoy, PlayerModel<Decoy>> {
    private final PlayerModel<Decoy> wide, slim;

    DecoyRenderer(EntityRendererProvider.Context c) {
        super(c, new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        wide = model;
        slim = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidArmorModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, c.getItemInHandRenderer()));
    }

    private static PlayerInfo info(Decoy d) {
        var net = Minecraft.getInstance().getConnection();
        return net == null || d.getOwnerUUID() == null ? null : net.getPlayerInfo(d.getOwnerUUID());
    }

    @Override
    public void render(Decoy d, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        PlayerInfo i = info(d);
        model = (i != null ? i.getModelName() : d.getOwnerUUID() == null ? "default" : DefaultPlayerSkin.getSkinModelName(d.getOwnerUUID())).equals("slim") ? slim : wide;
        model.setAllVisible(true);
        model.crouching = false;
        model.rightArmPose = d.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(d, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(Decoy d, PoseStack pose, float partial) {
        pose.scale(0.9375f, 0.9375f, 0.9375f);
    }

    @Override
    protected boolean shouldShowName(Decoy d) {
        // Yours has no name over it, as you don't. Everyone else sees one, as they would over you.
        var me = Minecraft.getInstance().player;
        return me != null && !me.getUUID().equals(d.getOwnerUUID()) && super.shouldShowName(d);
    }

    @Override
    public ResourceLocation getTextureLocation(Decoy d) {
        PlayerInfo i = info(d);
        return i != null ? i.getSkinLocation() : d.getOwnerUUID() == null ? DefaultPlayerSkin.getDefaultSkin() : DefaultPlayerSkin.getDefaultSkin(d.getOwnerUUID());
    }
}
