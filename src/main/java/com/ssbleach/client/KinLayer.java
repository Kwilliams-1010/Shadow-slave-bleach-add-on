package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.kin.Kin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Masks, horns, plates and tails: what a kin adds to a player, over whatever they're wearing. */
final class KinLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private KinLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static void add(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer r) {
                r.addLayer(new KinLayer(r));
            }
        }
    }

    private static String mesh(int[] k) {
        return switch (Kin.at(k[0])) {
            case HOLLOW -> "kin_hollow_" + Mth.clamp(k[1], 1, 3);
            case UNMASKED -> new String[] {"kin_unmasked", "kin_unmasked_open", "kin_broken", "kin_broken_open"}[k[1] & 3];
            case BEARER -> k[1] == 1 ? "kin_bearer" : "kin_bearer_hip";
            case WAKEFUL -> "kin_wakeful";
            case KEEPSAKER -> k[1] == 1 ? "kin_keepsaker" : null;
            default -> null;
        };
    }

    /** Our bone goes wherever the player's own part has gone. */
    private static void follow(SkinnedMesh m, String name, ModelPart p) {
        Bone b = m.bone(name);
        var home = p.getInitialPose();
        b.x = p.x - home.x;
        b.y = p.y - home.y;
        b.z = p.z - home.z;
        b.xRot = p.xRot;
        b.yRot = p.yRot;
        b.zRot = p.zRot;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer who, float walk, float speed, float partial, float age, float yaw, float pitch) {
        String name = who.isInvisible() ? null : mesh(ClientKin.of(who.getUUID()));
        if (name != null) {
            draw(name, getParentModel(), pose, buffers, light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(who, 0), walk, speed, age, 1);
        }
    }

    /** One of these on any body shaped like a player. */
    static void draw(String name, PlayerModel<?> body, PoseStack pose, MultiBufferSource buffers, int light, int over, float walk, float speed, float age, float shade) {
        SkinnedMesh m = SkinnedMesh.get(name);
        if (m == null) {
            return;
        }
        m.rest();
        follow(m, "head", body.head);
        follow(m, "body", body.body);
        follow(m, "right_arm", body.rightArm);
        follow(m, "left_arm", body.leftArm);
        for (int i = 1; i <= 3; i++) { // a tail, if it has one
            Bone t = m.bone("tail" + i);
            t.xRot = 0.10f * i * 0.5f + 0.25f * Math.min(1, speed) + Mth.sin(age * 0.06f - i * 0.7f) * 0.05f;
            t.yRot = Mth.sin(age * 0.05f - i * 0.8f) * 0.16f + Mth.sin(walk * 0.6f - i) * 0.14f * Math.min(1, speed);
        }
        m.bend();
        m.draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SsBleach.id("textures/entity/" + name + ".png"))), light, over, shade, shade, shade, 1);
        if (Minecraft.getInstance().getResourceManager().getResource(SsBleach.id("textures/entity/" + name + "_glow.png")).isPresent()) {
            m.draw(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(SsBleach.id("textures/entity/" + name + "_glow.png"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
