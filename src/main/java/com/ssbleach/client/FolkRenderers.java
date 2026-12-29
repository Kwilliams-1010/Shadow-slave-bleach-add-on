package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.SsBleach;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.StrawDummy;
import com.ssbleach.seireitei.Townsfolk;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** The people of the Seireitei, and the dummies in its yard. */
final class FolkRenderers {
    private static final float RAD = Mth.DEG_TO_RAD;

    private FolkRenderers() {
    }

    private static final class Body<T extends LivingEntity> extends EntityModel<T> implements HollowRenderers.Drawn {
        private SkinnedMesh mesh;

        @Override
        public SkinnedMesh mesh() {
            return mesh;
        }

        Body() {
            super(RenderType::entityCutoutNoCull);
        }

        @Override
        public void setupAnim(T e, float walk, float speed, float age, float headYaw, float headPitch) {
            mesh = SkinnedMesh.get(e instanceof Townsfolk t ? t.role().body : Role.DUMMY.body);
            if (mesh == null) {
                return;
            }
            mesh.rest();
            if (e instanceof Townsfolk t) {
                folk(t, walk, Math.min(1, speed), age, Mth.clamp(Mth.wrapDegrees(headYaw), -65, 65) * RAD, headPitch * RAD);
            } else if (e instanceof StrawDummy d) {
                float hit = d.hurtTime > 0 ? d.hurtTime / 10f : 0;
                mesh.bone("body").xRot = -Mth.sin(hit * Mth.PI) * 0.34f * d.sway();
                mesh.bone("body").zRot = Mth.sin(hit * Mth.TWO_PI) * 0.1f * d.sway();
            }
            mesh.bend();
        }

        private void folk(Townsfolk e, float walk, float speed, float age, float yaw, float pitch) {
            float breath = Mth.sin(age * 0.055f + e.getId()), w = walk * 0.75f;
            mesh.bone("head").yRot = yaw * 0.85f;
            mesh.bone("head").xRot = pitch * 0.8f + breath * 0.012f;
            mesh.bone("chest").xRot = breath * 0.012f;
            mesh.bone("chest").yRot = yaw * 0.12f;
            boolean kimono = e.role() == Role.ARCHIVIST || e.role() == Role.TOWNSWOMAN || e.role() == Role.SPRINGS || e.role() == Role.LOOM || e.role() == Role.QUIET;
            float step = kimono ? 0.22f : 0.6f;
            for (int s = 0; s < 2; s++) {
                String side = s == 0 ? "right" : "left";
                float out = s == 0 ? 1 : -1, swing = Mth.sin(w + s * Mth.PI);
                mesh.bone(side + "_thigh").xRot = swing * step * speed;
                mesh.bone(side + "_shin").xRot = Math.max(0, Mth.cos(w + s * Mth.PI)) * step * 0.7f * speed;
                mesh.bone(side + "_arm").xRot = -swing * 0.45f * speed;
                mesh.bone(side + "_arm").zRot = out * (0.05f + breath * 0.012f);
                mesh.bone(side + "_fore").xRot = -0.12f - 0.2f * speed;
            }
            if (e instanceof com.ssbleach.squad.Comrade && e.role() == Role.GUARD) { // the spear comes up, and goes in
                float hit = attackTime > 0 ? Mth.sin(Mth.sqrt(attackTime) * Mth.PI) : 0;
                mesh.bone("right_arm").xRot = -0.25f - 1.25f * hit;
                mesh.bone("right_fore").xRot = -0.2f - 0.5f * hit;
                mesh.bone("chest").yRot = yaw * 0.12f - 0.4f * hit;
                return;
            }
            switch (e.role()) {
                case CAPTAIN -> { // a hand on her sword
                    mesh.bone("left_fore").xRot = -0.55f;
                    mesh.bone("left_arm").xRot = 0.16f;
                }
                case ARCHIVIST, ELEVENTH -> {
                    mesh.bone("left_arm").xRot = -0.28f;
                    mesh.bone("left_fore").xRot = -0.75f;
                }
                case SMITH, FORGE -> {
                    // Raises the hammer now and then, and brings it down when he works for you.
                    float hit = attackTime > 0 ? Mth.sin(Mth.sqrt(attackTime) * Mth.PI) : 0;
                    mesh.bone("right_arm").xRot = -0.35f - 1.5f * hit;
                    mesh.bone("right_fore").xRot = -0.5f - 0.5f * hit;
                }
                case GUARD, GATEKEEPER -> { // the spear stays planted
                    mesh.bone("right_arm").xRot = 0;
                    mesh.bone("right_arm").zRot = 0;
                    mesh.bone("right_fore").xRot = 0;
                    mesh.bone("chest").xRot = 0;
                    mesh.bone("chest").yRot = 0;
                }
                case TRADER -> {
                    mesh.bone("right_fore").xRot = -0.5f + breath * 0.06f;
                    mesh.bone("left_fore").xRot = -0.5f - breath * 0.06f;
                }
                default -> {
                }
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
            if (mesh != null) {
                mesh.draw(pose, out, light, overlay, r, g, b, a);
            }
        }
    }

    static final class Folk extends MobRenderer<Townsfolk, Body<Townsfolk>> {
        private final Map<Role, ResourceLocation> skins = new EnumMap<>(Role.class);

        Folk(EntityRendererProvider.Context c) {
            super(c, new Body<>(), 0.4f);
            addLayer(new HollowRenderers.Skin<>(this, e -> RenderType.entityCutoutNoCull(getTextureLocation(e))));
            addLayer(new HollowRenderers.Held<>(this, e -> e.role().body));
            for (Role r : Role.values()) {
                skins.put(r, SsBleach.id("textures/entity/" + r.body + ".png"));
            }
        }

        @Override
        protected RenderType getRenderType(Townsfolk e, boolean visible, boolean ghost, boolean outlined) {
            return HollowRenderers.byCard(e, visible, outlined) ? null : super.getRenderType(e, visible, ghost, outlined);
        }

        @Override
        public ResourceLocation getTextureLocation(Townsfolk e) {
            return skins.get(e.role());
        }

        @Override
        protected void scale(Townsfolk e, PoseStack pose, float partial) {
            float s = switch (e.role()) {
                case SMITH, TRADER -> 0.96f;
                case ARCHIVIST -> 0.84f;
                case TOWNSWOMAN -> 0.88f;
                default -> 0.92f;
            };
            pose.scale(s, s, s);
        }

        /** Their name shows when you're close enough to talk. */
        @Override
        protected boolean shouldShowName(Townsfolk e) {
            return entityRenderDispatcher.distanceToSqr(e) < 36 && net.minecraft.client.Minecraft.getInstance().screen == null;
        }
    }

    static final class Dummy extends MobRenderer<StrawDummy, Body<StrawDummy>> {
        private static final ResourceLocation SKIN = SsBleach.id("textures/entity/straw_dummy.png");

        Dummy(EntityRendererProvider.Context c) {
            super(c, new Body<>(), 0.5f);
            addLayer(new HollowRenderers.Skin<>(this, e -> RenderType.entityCutoutNoCull(SKIN)));
        }

        @Override
        protected RenderType getRenderType(StrawDummy e, boolean visible, boolean ghost, boolean outlined) {
            return HollowRenderers.byCard(e, visible, outlined) ? null : super.getRenderType(e, visible, ghost, outlined);
        }

        @Override
        public ResourceLocation getTextureLocation(StrawDummy e) {
            return SKIN;
        }
    }
}
