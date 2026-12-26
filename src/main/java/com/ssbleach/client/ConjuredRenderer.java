package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

/** Draws everything a power can bring into the world. */
final class ConjuredRenderer extends EntityRenderer<Conjured> {
    private static final ResourceLocation ICE = SsBleach.id("textures/entity/ice.png"), FROST = SsBleach.id("textures/entity/frost.png"),
            DRAGON = SsBleach.id("textures/entity/ice_dragon.png"), BEAM = SsBleach.id("textures/entity/beam.png"), GLOW = SsBleach.id("textures/particle/glow.png"), ANTLER = SsBleach.id("textures/entity/antler_burst.png"), SLASH = SsBleach.id("textures/entity/slash.png"), DRAGON_GLOW = SsBleach.id("textures/entity/ice_dragon_glow.png");
    private final ItemStack blade = new ItemStack(ModItems.SENBONZAKURA.get());

    ConjuredRenderer(EntityRendererProvider.Context c) {
        super(c);
    }

    @Override
    public ResourceLocation getTextureLocation(Conjured e) {
        return ICE;
    }

    /** Springs up when it comes, sinks away when it goes. */
    private static float presence(Conjured e, float age, float in) {
        float up = Mth.clamp(age / in, 0, 1), down = Mth.clamp((e.life() - age) / 8f, 0, 1);
        return (1 - (1 - up) * (1 - up) * (1 - up)) * down;
    }

    @Override
    public void render(Conjured e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + partial;
        int lit = LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light));
        pose.pushPose();
        switch (e.kind()) {
            case PILLAR -> {
                float k = presence(e, age, 5);
                pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot() + Math.floorMod(e.getId() * 67, 50) - 25));
                pose.scale(1, Math.max(0.01f, k), 1);
                mesh("ice_pillar", pose, buffers, lit, 0.9f);
            }
            case CASE, FLOWER -> on(e, partial, pose, who -> {
                float k = presence(e, age, 4), w = Math.max(0.7f, who.getBbWidth()), h = who.getBbHeight();
                pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(e.getId() * 53, 360)));
                if (e.kind() == Conjured.Kind.CASE) {
                    pose.scale(k * w * 1.05f, k * h * 0.72f, k * w * 1.05f);
                    mesh("ice_case", pose, buffers, lit, 0.72f);
                } else {
                    float s = k * (1.1f + w * 1.4f);
                    pose.scale(s, s, s);
                    mesh("ice_flower", pose, buffers, LightTexture.FULL_BRIGHT, 0.9f);
                }
            });
            case WINGS -> wings(e, age, partial, pose, buffers, lit);
            case DRAGON -> dragon(e, age, partial, pose, buffers);
            case FROST -> frost(e, age, partial, pose, buffers, light);
            case SWORD_RING -> ring(e, age, pose, buffers);
            case WAVE -> wave(e, age, partial, pose, buffers);
            case BEAM -> beam(e, age, partial, pose, buffers);
            case ORB -> {
                blob(pose, buffers, Vec3.ZERO, e.size() * 2.6f, e.edge(), 0.9f);
                blob(pose, buffers, Vec3.ZERO, e.size() * 1.3f, e.core(), 1);
            }
            case ANTLER -> {
                float k = Mth.clamp((age - e.edge()) / 2.5f, 0, 1), down = Mth.clamp((e.life() - age) / 7f, 0, 1);
                SkinnedMesh m = SkinnedMesh.get("antler_burst");
                if (k > 0 && m != null) {
                    m.rest();
                    m.bend();
                    pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                    pose.scale(e.size(), e.size(), e.size());
                    pose.translate(0, -2.8f * (1 - k * down), 0);
                    draw(m, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ANTLER)), lit, 1);
                }
            }
            case WEAK -> { }
            case GREAT_SWORD -> {
                float k = presence(e, age, 12);
                pose.translate(0, -e.size() * (0.24f + 0.85f * (1 - k)), 0); // buried to the guard
                pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                sword(pose, buffers, e, e.size(), true);
            }
        }
        pose.popPose();
    }

    private interface Around {
        void draw(Entity who);
    }

    /** Moves to where the one it follows is drawn, which is a little ahead of where this entity is. */
    private void on(Conjured e, float partial, PoseStack pose, Around what) {
        Entity who = e.on();
        if (who != null) {
            pose.translate(Mth.lerp(partial, who.xOld, who.getX()) - Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, who.yOld, who.getY()) - Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, who.zOld, who.getZ()) - Mth.lerp(partial, e.zOld, e.getZ()));
            what.draw(who);
        }
    }

    private static void mesh(String name, PoseStack pose, MultiBufferSource buffers, int light, float alpha) {
        SkinnedMesh m = SkinnedMesh.get(name);
        if (m != null) {
            m.rest();
            m.bend();
            draw(m, pose, buffers.getBuffer(RenderType.entityTranslucent(ICE)), light, alpha);
        }
    }

    /** Meshes hang upside down from 1.5 up, the way the game's own models do. */
    private static void draw(SkinnedMesh m, PoseStack pose, VertexConsumer out, int light, float alpha) {
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5f, 0);
        m.draw(pose, out, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, alpha);
        pose.popPose();
    }

    private void wings(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        SkinnedMesh m = SkinnedMesh.get("ice_wings");
        if (m == null || e.on() == mc.player && mc.options.getCameraType().isFirstPerson() && mc.screen == null) {
            return;
        }
        on(e, partial, pose, who -> {
            LivingEntity body = (LivingEntity) who;
            float k = presence(e, age, 14), left = Mth.clamp((e.life() - age) / Math.max(1, e.life()), 0, 1);
            m.rest();
            boolean air = !who.onGround() && !(who instanceof Player p && p.onClimbable());
            float beat = Mth.sin(age * (air ? 0.32f : 0.07f)) * (air ? 0.3f : 0.07f), fold = (1 - k) * 1.1f + (air ? 0 : 0.18f);
            for (int s = 0; s < 2; s++) {
                String side = s == 0 ? "right" : "left";
                float o = s == 0 ? 1 : -1;
                m.bone(side + "_wing").zRot = o * (beat + fold * 0.5f);
                m.bone(side + "_wing").yRot = -o * (0.22f + fold * 0.6f);
                m.bone(side + "_wing2").zRot = o * (beat * 0.6f + fold * 0.3f);
                m.bone(side + "_wing2").yRot = -o * fold * 0.4f;
                m.bone(side + "_wing3").zRot = o * beat * 0.5f;
            }
            m.bone("tail").yRot = Mth.sin(age * 0.09f) * 0.2f;
            m.bone("tail2").yRot = Mth.sin(age * 0.09f - 1) * 0.3f;
            m.bone("root").xRot = who.isCrouching() ? 0.45f : 0;
            m.bend();
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, body.yBodyRotO, body.yBodyRot)));
            float s = 0.9375f * (0.3f + 0.7f * k);
            pose.translate(0, 1.35f * (1 - s / 0.9375f), 0);
            pose.scale(s, s, s);
            // They grow clearer as they run out.
            draw(m, pose, buffers.getBuffer(RenderType.entityTranslucent(ICE)), light, 0.45f + 0.5f * Mth.sqrt(left));
        });
    }

    /** A crescent with a bright front edge: three sheets that open towards the back, so it has a body from every side. */
    private void wave(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        float w = e.size(), fade = Mth.clamp((e.life() - age) / 6f, 0, 1) * Mth.clamp(age / 1.5f, 0.2f, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, e.xRotO, e.getXRot())));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(SLASH));
        float deep = 0.7f + w * 0.55f, tall = e.tall() * 0.55f;
        for (int sheet = -1; sheet <= 1; sheet++) {
            sheet(out, pose, w, deep, sheet * tall, e.edge(), 0.9f * fade);
        }
        for (int sheet = -1; sheet <= 1; sheet += 2) { // seen from behind, which is where its owner stands
            sheet(out, pose, w, 0.25f, sheet * tall * 2.2f, e.edge(), 0.85f * fade);
            sheet(out, pose, w * 0.92f, 0.1f, sheet * tall * 0.9f, e.core(), 0.9f * fade);
        }
        for (int sheet = -1; sheet <= 1; sheet += 2) {
            sheet(out, pose, w * 0.9f, deep * 0.5f, sheet * tall * 0.3f, e.core(), fade);
        }
    }

    private static void sheet(VertexConsumer out, PoseStack pose, float w, float deep, float high, int rgb, float alpha) {
        int n = 28;
        for (int i = 0; i < n; i++) {
            for (int c = 0; c < 4; c++) {
                float u = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) n, t = u * 2 - 1, v = c >= 2 ? 1 : 0, body = Mth.sqrt(Math.max(0, 1 - t * t));
                out.vertex(pose.last().pose(), t * w, v * high * body, -t * t * w * 0.7f - v * deep * body).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (alpha * 255)).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
        }
    }

    /** A soft point of light that always faces you. */
    private void blob(PoseStack pose, MultiBufferSource buffers, Vec3 at, float r, int rgb, float alpha) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW));
        for (int c = 0; c < 4; c++) {
            float x = c == 1 || c == 2 ? 1 : -1, y = c >= 2 ? 1 : -1;
            out.vertex(pose.last().pose(), x * r, y * r, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (alpha * 255)).uv(x / 2 + 0.5f, 0.5f - y / 2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
        pose.popPose();
    }

    /** A Cero: strips of light along the line, each turned to face you, with a flare at both ends. */
    private void beam(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        float turn = e.turnO + Mth.wrapDegrees((e.turn() - e.turnO) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * partial, tilt = Mth.lerp(partial, e.tiltO, e.tilt()), far = Mth.lerp(partial, e.tallO, e.tall());
        Vec3 dir = new Vec3(Mth.sin(turn) * Mth.cos(tilt), Mth.sin(tilt), Mth.cos(turn) * Mth.cos(tilt)), to = dir.scale(far);
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ()));
        float k = Mth.clamp(age / 3, 0, 1) * Mth.clamp((e.life() - age) / 6f, 0, 1), throb = 1 + 0.07f * Mth.sin(age * 1.9f), w = e.size() * k * throb;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(BEAM));
        int parts = Math.max(1, (int) (far / 4));
        float[][] layers = {{2.5f, 0.6f}, {1.45f, 0.95f}, {0.8f, 1}};
        for (int l = 0; l < 3; l++) {
            int rgb = l == 2 ? e.core() : e.edge();
            for (int i = 0; i < parts; i++) { // short pieces, so each can face you even when you stand beside it
                Vec3[] end = {to.scale(i / (double) parts), to.scale((i + 1) / (double) parts)};
                for (int c = 0; c < 4; c++) {
                    Vec3 p = end[c == 1 || c == 2 ? 1 : 0], side = dir.cross(eye.subtract(p)).normalize().scale((c >= 2 ? 1 : -1) * w * layers[l][0]), v = p.add(side).add(eye.subtract(p).normalize().scale(0.12 * l)); // the core in front, whatever the order
                    out.vertex(pose.last().pose(), (float) v.x, (float) v.y, (float) v.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * layers[l][1] * k)).uv(c == 1 || c == 2 ? 1 : 0, c >= 2 ? 1 : 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
                }
            }
        }
        for (Vec3 at : new Vec3[] {Vec3.ZERO, to.scale((far - 0.3) / far)}) {
            blob(pose, buffers, at, w * 3.6f, e.edge(), 0.9f * k);
            blob(pose, buffers, at, w * 1.9f, e.core(), k);
        }
    }

    private void dragon(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        SkinnedMesh m = SkinnedMesh.get("ice_dragon");
        if (m == null) {
            return;
        }
        m.rest();
        for (int i = 0; i < 9; i++) { // it swims: each part turns against the one in front of it
            m.bone("seg" + i).yRot = Mth.sin(age * 0.55f - i * 0.85f) * (i == 0 ? 0.1f : 0.24f);
            m.bone("seg" + i).xRot = Mth.cos(age * 0.4f - i * 0.7f) * (i == 0 ? 0.03f : 0.05f);
        }
        m.bone("head").yRot = -Mth.sin(age * 0.55f) * 0.12f;
        m.bone("jaw").xRot = 0.34f + 0.1f * Mth.sin(age * 0.8f);
        m.bend();
        float k = Mth.clamp(age / 12, 0.12f, 1) * Mth.clamp((e.life() - age) / 8f, 0, 1), s = e.size() * k; // it grows out of the sword as it leaves
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        pose.scale(s, s, s);
        pose.translate(0, -1, 1.4f);
        draw(m, pose, buffers.getBuffer(RenderType.entityTranslucent(DRAGON)), LightTexture.FULL_BRIGHT, 0.95f);
        draw(m, pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(DRAGON_GLOW)), LightTexture.FULL_BRIGHT, 1);
    }

    /** Lies on whatever ground is there, block by block. */
    private void frost(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float r = e.size(), grow = Mth.clamp(age / 12, 0, 1), a = presence(e, age, 6) * 0.95f;
        r *= 1 - (1 - grow) * (1 - grow);
        if (r < 0.1f) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(FROST));
        Matrix4f m = pose.last().pose();
        double ex = e.getX(), ey = e.getY(), ez = e.getZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(ex - r); x <= Mth.floor(ex + r); x++) {
            for (int z = Mth.floor(ez - r); z <= Mth.floor(ez + r); z++) {
                for (int y = Mth.floor(ey) + 2; y >= Mth.floor(ey) - 3; y--) {
                    VoxelShape top = e.level().getBlockState(p.set(x, y, z)).getCollisionShape(e.level(), p);
                    if (top.isEmpty()) {
                        continue;
                    }
                    if (!e.level().getBlockState(p.set(x, y + 1, z)).isCollisionShapeFullBlock(e.level(), p)) {
                        float h = (float) (y + top.max(net.minecraft.core.Direction.Axis.Y) - ey) + 0.025f;
                        int bright = net.minecraft.client.renderer.LevelRenderer.getLightColor(e.level(), p);
                        for (int c = 0; c < 4; c++) {
                            float cx = (float) (x + (c == 1 || c == 2 ? 1 : 0) - ex), cz = (float) (z + (c >= 2 ? 1 : 0) - ez);
                            cx = Mth.clamp(cx, -r, r);
                            cz = Mth.clamp(cz, -r, r);
                            out.vertex(m, cx, h, cz).color(1, 1, 1, a).uv(0.5f + cx / r / 2, 0.5f + cz / r / 2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(bright).normal(pose.last().normal(), 0, 1, 0).endVertex();
                        }
                    }
                    break;
                }
            }
        }
    }

    private void ring(Conjured e, float age, PoseStack pose, MultiBufferSource buffers) {
        int rows = 2, each = 18;
        float k = presence(e, age, 14);
        for (int row = 0; row < rows; row++) {
            for (int i = 0; i < each; i++) {
                float a = Mth.TWO_PI * (i + row * 0.5f) / each + age * 0.012f * (row == 0 ? 1 : -1), r = e.size() + row * 0.7f;
                float in = Mth.clamp(k * 1.6f - i / (float) each * 0.6f, 0, 1);
                if (in <= 0) {
                    continue;
                }
                pose.pushPose();
                pose.translate(Mth.cos(a) * r, 0.25f + row * 2.1f + Mth.sin(age * 0.08f + i) * 0.08f + (1 - in) * 3, Mth.sin(a) * r);
                pose.mulPose(Axis.YP.rotation(-a));
                sword(pose, buffers, e, 1.9f * in, false);
                pose.popPose();
            }
        }
    }

    /** One of Senbonzakura's blades, upright. Swords in a ring point down; the great ones stand point up. */
    private void sword(PoseStack pose, MultiBufferSource buffers, Conjured e, float size, boolean up) {
        pose.pushPose();
        pose.translate(0, size * 0.62f, 0);
        pose.scale(size, size, size);
        // The drawing runs from its lower left corner to its upper right.
        pose.mulPose(Axis.ZP.rotationDegrees(up ? 45 : 225));
        Minecraft.getInstance().getItemRenderer().renderStatic(blade, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
    }
}
