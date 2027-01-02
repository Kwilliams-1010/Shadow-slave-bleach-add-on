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
    private static final ResourceLocation SINKER = SsBleach.id("textures/entity/sinker.png"), SINKER_GLOW = SsBleach.id("textures/entity/sinker_glow.png"), CHAIN = SsBleach.id("textures/entity/chain.png");
    private static final ResourceLocation ICE = SsBleach.id("textures/entity/ice.png"), FROST = SsBleach.id("textures/entity/frost.png"),
            DRAGON = SsBleach.id("textures/entity/ice_dragon.png"), BEAM = SsBleach.id("textures/entity/beam.png"), GLOW = SsBleach.id("textures/particle/glow.png"), ANTLER = SsBleach.id("textures/entity/antler_burst.png"), NEEDLE = SsBleach.id("textures/entity/needle.png"), FIRE = SsBleach.id("textures/entity/fire.png"), EMBERS = SsBleach.id("textures/entity/embers.png"), RING = SsBleach.id("textures/entity/ring.png"), COFFIN = SsBleach.id("textures/entity/coffin.png"), COFFIN_GLOW = SsBleach.id("textures/entity/coffin_glow.png"), SLASH = SsBleach.id("textures/entity/slash.png"), DRAGON_GLOW = SsBleach.id("textures/entity/ice_dragon_glow.png");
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
        if (e.waits()) {
            return;
        }
        double seen = Quality.of(26, 44, 999);
        if (e.kind() == Conjured.Kind.ART && seen < 999 && e.distanceToSqr(entityRenderDispatcher.camera.getPosition()) > seen * seen) {
            return;
        }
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
            case FROST -> frost(e, age, partial, pose, buffers, light, FROST, false);
            case EMBERS, EMBERS_STILL -> frost(e, age, partial, pose, buffers, light, EMBERS, true);
            case SWORD_RING -> ring(e, age, pose, buffers);
            case WAVE -> wave(e, age, partial, pose, buffers);
            case SHAFT, BEAM -> beam(e, age, partial, pose, buffers);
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
                    draw(m, pose, buffers, Fine.skin(ANTLER), lit, 1);
                }
            }
            case WEAK -> { }
            case FLAMES -> {
                float h = e.tall() * presence(e, age, 8), w = e.size(), now = e.level().getGameTime() % 100000 + partial;
                pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                for (int l = -1; l <= 1; l++) { // three sheets, each a little out of step with the others
                    flame(pose, buffers, -w, l * 0.28f, w, l * 0.28f, h * (l == 0 ? 1 : 0.8f), now + l * 8.3f, 0.92f, l != 0 ^ (e.getId() & 1) == 0); // every other stretch mirrored: they still join, and it doesn't repeat
                }
            }
            case FLAME_RING -> on(e, partial, pose, who -> {
                boolean mine = who == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                float h = e.tall() * presence(e, age, 8) * (mine ? 0.45f : 1), r = e.size(), spin = age * 0.012f, now = e.level().getGameTime() % 100000 + partial;
                int n = 8;
                for (int i = 0; i < n; i++) {
                    float a = spin + Mth.TWO_PI * i / n, b = spin + Mth.TWO_PI * (i + 1) / n;
                    flame(pose, buffers, Mth.cos(a) * r, Mth.sin(a) * r, Mth.cos(b) * r, Mth.sin(b) * r, h, now, 0.85f, i % 2 == 0);
                }
            });
            case BLADE_FIRE -> on(e, partial, pose, who -> bladeFire(e, (LivingEntity) who, presence(e, age, 10), partial, pose, buffers));
            case RIPPLE -> {
                float t = Mth.clamp(age / e.life(), 0, 1), r = e.size() * (1 - (1 - t) * (1 - t));
                flat(pose, buffers, RING, r, 0.06f, age * 0.02f, e.edge(), 1 - t * t);
                flat(pose, buffers, RING, r * 0.62f, 0.05f, -age * 0.03f, e.edge(), 0.7f * (1 - t));
                Flourish.ground(pose, buffers, "fx/shock", Fine.Mode.LIGHT, r * 1.05f, 0.08f, 0, e.edge(), 0.9f * (1 - t));
            }
            case RIFT -> Rift.draw(e, age, partial, pose, buffers, entityRenderDispatcher.camera.getPosition());
            case NEEDLE -> {
                SkinnedMesh m = SkinnedMesh.get("needle");
                if (m != null) {
                    float k = Mth.clamp(age / 8f, 0, 1) * e.size();
                    m.rest();
                    m.bend();
                    pose.mulPose(Axis.YP.rotation(Mth.rotLerp(partial, e.turnO * Mth.RAD_TO_DEG, e.turn() * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD + Mth.PI));
                    pose.mulPose(Axis.XP.rotation(Mth.lerp(partial, e.tiltO, e.tilt())));
                    pose.scale(k, k, k);
                    draw(m, pose, buffers, Fine.skin(NEEDLE), LightTexture.FULL_BRIGHT, 1);
                    blob(pose, buffers, Vec3.ZERO, 0.34f, 0xFFCE70, 0.4f);
                }
            }
            case MARK -> { // where something is about to land: the outer ring closes on the inner one
                float t = Mth.clamp(age / e.life(), 0, 1);
                flat(pose, buffers, RING, e.size(), 0.05f, age * 0.03f, e.edge(), 0.85f);
                flat(pose, buffers, RING, e.size() * (2.1f - 1.1f * t), 0.07f, -age * 0.02f, e.edge(), 0.25f + 0.75f * t);
                Flourish.ground(pose, buffers, "fx/shock", Fine.Mode.LIGHT, e.size() * (2.1f - 1.1f * t), 0.08f, 0, e.edge(), 0.6f * t);
            }
            case SPOT -> { // the lamp's light on the ground
                flat(pose, buffers, GLOW, e.size() * 1.5f, 0.06f, 0, e.edge(), 0.85f);
                flat(pose, buffers, RING, e.size() * 1.12f, 0.08f, age * 0.01f, e.edge(), 0.8f);
            }
            case SINKER -> {
                SkinnedMesh m = SkinnedMesh.get("sinker");
                if (m != null) {
                    float k = e.size() * Mth.clamp(age / 3f, 0.2f, 1);
                    m.rest();
                    m.bend();
                    pose.mulPose(Axis.YP.rotation(e.getId() * 1.7f));
                    pose.scale(k, k, k);
                    draw(m, pose, buffers, Fine.skin(SINKER), light, 1);
                    draw(m, pose, buffers, Fine.lit(SINKER_GLOW), LightTexture.FULL_BRIGHT, 1);
                }
            }
            case SEAL -> Flourish.circle(e, age, pose, buffers);
            case STREAK -> Flourish.streak(e, age, pose, buffers);
            case ART -> {
                float k = SceneView.clear(e.getPosition(partial), e.size());
                if (k > 0.02f) {
                    pose.scale(k, k, k);
                    art(e, age, partial, pose, buffers, lit);
                }
            }
            case CHAIN -> links(e, partial, pose, buffers, light);
            case TREMOR -> { // a ring going out along the floor, with fire standing on it
                float r = Mth.lerp(partial, e.tallO, e.tall()), k = Mth.clamp((38 - r) / 8, 0, 1);
                int n = Math.max(12, (int) (r * 1.6f));
                for (int i = 0; i < n; i++) {
                    float a = i * Mth.TWO_PI / n, b = (i + 1) * Mth.TWO_PI / n;
                    flame(pose, buffers, Mth.cos(a) * r, Mth.sin(a) * r, Mth.cos(b) * r, Mth.sin(b) * r, 0.85f, age * 0.05f + i * 0.37f, k, (i & 1) == 0);
                }
                flat(pose, buffers, RING, r * 1.04f, 0.08f, age * 0.01f, e.edge(), k);
            }
            case RODS -> on(e, partial, pose, who -> {
                float w = who.getBbWidth(), h = who.getBbHeight(), far = 0.45f + w * 0.5f, long_ = 1.5f + w;
                Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(Mth.lerp(partial, who.xOld, who.getX()), Mth.lerp(partial, who.yOld, who.getY()), Mth.lerp(partial, who.zOld, who.getZ()));
                float out = Mth.clamp((e.life() - age) / 6, 0, 1);
                for (int i = 0; i < 6; i++) {
                    float in = Mth.clamp((age - i * 0.7f) / 4, 0, 1), a = Mth.TWO_PI * i / 6 + 0.4f, gap = far + (1 - in) * (1 - in) * 5;
                    if (in > 0) {
                        Vec3 way = new Vec3(Mth.cos(a), 0.10 * (i % 2 == 0 ? 1 : -1), Mth.sin(a)), mid = new Vec3(0, h * 0.58, 0);
                        strip(pose, buffers, mid.add(way.scale(gap - w * 0.35)), mid.add(way.scale(gap + long_)), eye, 0.15f, e.edge(), e.core(), out);
                    }
                }
            });
            case COFFIN -> coffin(e, age, pose, buffers);
            case HALO -> on(e, partial, pose, who -> halo(e, (LivingEntity) who, age, partial, pose, buffers));
            case HOST -> on(e, partial, pose, who -> host(e, age, pose, buffers));
            case THROWN -> {
                pose.mulPose(Axis.YP.rotation(Mth.rotLerp(partial, e.turnO * Mth.RAD_TO_DEG, e.turn() * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD));
                pose.mulPose(Axis.XP.rotation(Mth.HALF_PI - Mth.lerp(partial, e.tiltO, e.tilt())));
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(age * 34));
                copy(e, pose, buffers, 1.15f * e.size() * Mth.clamp(age / 3, 0.2f, 1));
                pose.popPose();
                pose.scale(e.size(), e.size(), e.size());
                Flourish.tail(pose, buffers, e.edge());
            }
            case GIANT -> on(e, partial, pose, who -> {
                float k = presence(e, age, 14), out = change(e, partial); // out: 1 at rest behind them, 0 while it's away
                if (out > 0.02f) {
                    pose.mulPose(Axis.YP.rotationDegrees(-((LivingEntity) who).yBodyRot));
                    pose.translate(-3.1f, 1.7f + 0.16f * Mth.sin(age * 0.07f) + (1 - k) * 3 + (1 - out) * 2.6f, -0.9f);
                    pose.mulPose(Axis.XP.rotationDegrees(-9));
                    pose.mulPose(Axis.ZP.rotationDegrees(13));
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    copy(e, pose, buffers, e.size() * k * out);
                    pose.popPose();
                    Flourish.shaft(pose, buffers, "fx/shaft", 1.1f * k * out, e.size() * 1.1f, e.edge(), 0.24f * k * out);
                }
            });
            case CLEAVE -> {
                float t = Mth.clamp(age / 9, 0, 1), swing = t * t * t, gone = Mth.clamp((e.life() - age) / 7, 0, 1);
                pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                if (age >= 9) {
                    Flourish.broken(pose, buffers, age - 9, e.life() - age, 1.7f, e.edge(), 0.4f);
                    Flourish.impact(pose, buffers, (age - 9) / 11, 1.6f, e.edge(), e.core(), 1);
                    Flourish.felt(e, 1.1f);
                }
                pose.mulPose(Axis.YP.rotationDegrees(34)); // from the side, so you can see it over your own shoulder
                pose.translate(0, 2.1f, -e.size() * 0.74f); // the hilt end; the point comes down on them and past
                pose.mulPose(Axis.XP.rotationDegrees(-70 + 176 * swing));
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(90));
                copy(e, pose, buffers, e.size() * Mth.clamp(age / 3, 0.3f, 1) * gone);
                pose.popPose();
            }
            case CREST -> on(e, partial, pose, who -> crest(e, (LivingEntity) who, age, partial, pose, buffers));
            case AURA -> on(e, partial, pose, who -> Flourish.aura(e, (LivingEntity) who, age, partial, pose, buffers));
            case GREAT_SWORD -> {
                float k = presence(e, age, 12);
                pose.translate(0, -e.size() * (0.24f + 0.85f * (1 - k)), 0); // buried to the guard
                pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                sword(pose, buffers, e, e.size(), true);
            }
        }
        pose.popPose();
    }

    /** Goes smoothly from one to the other when a piece's {@code tall} is set to 0 or 1. */
    private static float change(Conjured e, float partial) {
        float now = e.tickCount + partial, want = e.tall();
        float step = Mth.clamp((now - e.since) / 7, 0, 1);
        e.since = now;
        return e.before = Mth.clamp(e.before + Mth.clamp(want - e.before, -step * 2, step), 0, 1);
    }

    /** A copy of its owner's blade, standing on its pommel: s blocks from there to the point. */
    private static void copy(Conjured e, PoseStack pose, MultiBufferSource buffers, float s) {
        if (e.on() instanceof LivingEntity who && com.ssbleach.zanpakuto.ZanpakutoItem.of(who.getMainHandItem()) != null) {
            e.like = who.getMainHandItem();
        }
        if (e.like.isEmpty() || s <= 0.01f) {
            return;
        }
        pose.pushPose();
        float k = s / 1.3f; // the drawing's own length, corner to corner
        pose.scale(k, k, k);
        pose.translate(0, 0.65f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(45));
        if (Card.can(buffers)) {
            var model = Minecraft.getInstance().getItemRenderer().getModel(e.like, e.level(), null, e.getId()).applyTransform(ItemDisplayContext.NONE, pose, false);
            pose.translate(-0.5f, -0.5f, -0.5f);
            Card.copy(model, e.like, pose);
            pose.popPose();
            return;
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(e.like, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
    }

    /** As many copies as there are left, going round. */
    private static void host(Conjured e, float age, PoseStack pose, MultiBufferSource buffers) {
        int n = Math.max(0, Math.round(e.tall())), most = Math.max(7, n);
        boolean small = e.size() < 0.8f;
        float k = Mth.clamp(age / 10, 0, 1) * Mth.clamp((e.life() - age) / 8, 0, 1), r = small ? 2.1f : 1.75f;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / most + age * (small ? 0.16f : 0.07f);
            pose.pushPose();
            pose.translate(Mth.cos(a) * r * k, (small ? 0.9f : 1.25f) + 0.12f * Mth.sin(age * 0.11f + i * 1.7f), Mth.sin(a) * r * k);
            pose.mulPose(Axis.YP.rotation(-a));
            pose.mulPose(Axis.ZP.rotationDegrees(small ? -78 : -14));
            if (small) {
                pose.translate(0, -0.5f, 0);
            }
            copy(e, pose, buffers, (small ? 0.8f : 1.25f) * k);
            pose.popPose();
            if (Quality.low()) {
                continue;
            }
            Flourish.facing(pose, buffers, "fx/soft", Mth.cos(a) * r * k, small ? 0.9f : 1.7f, Mth.sin(a) * r * k, small ? 0.4f : 0.75f, 0, e.edge(), 0.22f * k);
        }
    }

    /** Its element's seal, standing behind their shoulders. */
    private static void crest(Conjured e, LivingEntity who, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (who == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson() && !SceneView.running()) {
            return;
        }
        float k = presence(e, age, 12), r = e.size() * (0.4f + 0.6f * k);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)));
        pose.translate(0, who.getBbHeight() * 0.86f, -0.62f);
        pose.mulPose(Axis.XP.rotationDegrees(90 - 8));
        Flourish.ground(pose, buffers, Flourish.seal((int) e.tall()), Fine.Mode.LIGHT, r, 0, age * 0.02f, e.edge(), 0.7f * k);
        Flourish.ground(pose, buffers, "fx/seal_plain", Fine.Mode.LIGHT, r * 1.32f, -0.05f, -age * 0.012f, e.core(), 0.25f * k);
        Flourish.ground(pose, buffers, "fx/soft", Fine.Mode.LIGHT, r * 1.4f, -0.02f, 0, e.edge(), 0.16f * k);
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

    /** What a zanpakutō brings up, down or round, in its owner's colour. */
    private static void art(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers, int lit) {
        String name = "art_" + Conjured.ARTS[Math.floorMod((int) e.turn(), Conjured.ARTS.length)];
        SkinnedMesh m = SkinnedMesh.get(name);
        if (m == null) {
            return;
        }
        int[] own = OWN.get(name);
        int how = (int) e.tilt(), rgb = own == null ? e.edge() : own[0], core = own == null ? e.core() : own[1];
        float s = e.size(), k = presence(e, age, how == Conjured.STRIKE ? 1.5f : 6), alpha = 1;
        if (s > 1.4f && how != Conjured.FLAT && how != Conjured.FALL) { // not when you'd be looking out from inside it
            var eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double up = eye.y - e.getY();
            if (Math.hypot(eye.x - e.getX(), eye.z - e.getZ()) < 0.85 * s && up > -0.5 && up < 2.3 * s) {
                return;
            }
        }
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        if (e.edge() != 0xFFFFFFFF && !Quality.low()) {
            Flourish.round(e, age, pose, buffers);
        }
        switch (how) {
            case Conjured.FALL -> { // it hangs there for a moment first
                float t = Mth.clamp(age / Math.max(1, e.life() - 10f), 0, 1), up = 1 - t * t * t;
                pose.translate(0, up * s * 9, 0);
                s *= Mth.clamp(age / 5, 0, 1) * Mth.clamp((e.life() - age) / 6, 0, 1);
            }
            case Conjured.LAND -> {
                float up = Math.max(0, 1 - age / Conjured.LANDS);
                pose.translate(up * Flourish.OVER, up * Flourish.HIGH, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(up * 200));
                s *= Mth.clamp(age / 2, 0, 1) * Mth.clamp((e.life() - age) / 8, 0, 1);
            }
            case Conjured.DROP -> { // straight down, and it stays where it stuck
                float up = Math.max(0, 1 - age / Conjured.DROPS);
                pose.translate(0, up * Flourish.HIGH * 0.6f - 0.12f * s, 0);
                s *= Mth.clamp((e.life() - age) / 6, 0, 1);
            }
            case Conjured.FLAT -> {
                s *= k;
                pose.mulPose(Axis.YP.rotationDegrees(age * 38));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.translate(0, -s, 0);
            }
            case Conjured.SPIN -> {
                pose.mulPose(Axis.YP.rotationDegrees(age * 24));
                pose.scale(k, k, k);
            }
            case Conjured.STRIKE -> alpha = k;
            default -> pose.translate(0, -2.6f * s * (1 - k), 0);
        }
        pose.scale(s, s, s);
        m.rest();
        m.bend();
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5f, 0);
        if (name.equals("art_storm")) { // light has no dark side
            m.draw(pose, buffers.getBuffer(Fine.light(SsBleach.id("textures/entity/art_storm_glow.png"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha);
            pose.popPose();
            return;
        }
        boolean bright = name.equals("art_flame") || name.equals("art_moon") || name.equals("art_wind");
        RenderType skin = how == Conjured.STRIKE || name.equals("art_wind") || name.equals("art_wail") ? Fine.sheer(SsBleach.id("textures/entity/" + name + ".png")) : Fine.skin(SsBleach.id("textures/entity/" + name + ".png"));
        m.draw(pose, buffers, skin, bright ? LightTexture.FULL_BRIGHT : lit, OverlayTexture.NO_OVERLAY, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, name.equals("art_wind") || name.equals("art_wail") ? 0.72f : alpha);
        if (LIT_ARTS.contains(name) && !Quality.low()) {
            m.draw(pose, buffers, Fine.lit(SsBleach.id("textures/entity/" + name + "_glow.png")), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (core >> 16 & 255) / 255f, (core >> 8 & 255) / 255f, (core & 255) / 255f, 1);
        }
        pose.popPose();
    }

    /** Things that are their own colour, whoever they belong to: what they're made of, and the light in them. */
    private static final java.util.Map<String, int[]> OWN = java.util.Map.ofEntries(
            java.util.Map.entry("art_star", new int[] {0x6E5B60, 0xFFC470}), java.util.Map.entry("art_guillotine", new int[] {0xFFFFFF, 0xFFFFFF}), java.util.Map.entry("art_boil", new int[] {0x69723A, 0xD2FF5A}),
            java.util.Map.entry("art_hole", new int[] {0x07060C, 0xFFA24A}), java.util.Map.entry("art_maw", new int[] {0x9A3568, 0xFF5AB4}), java.util.Map.entry("art_legs", new int[] {0x4A1A26, 0xFF4656}),
            java.util.Map.entry("art_web", new int[] {0x8E2434, 0xFF8088}), java.util.Map.entry("art_spikes", new int[] {0xFFFFFF, 0xFFFFFF}), java.util.Map.entry("art_sword", new int[] {0xFFFFFF, 0xFFFFFF}),
            java.util.Map.entry("art_serpents", new int[] {0x3C9068, 0xE6FF7A}), java.util.Map.entry("art_puppet", new int[] {0xE4B684, 0xFF9CB0}), java.util.Map.entry("art_ribs", new int[] {0xECE1C4, 0xFFB060}),
            java.util.Map.entry("art_bonehand", new int[] {0xECE1C4, 0xFFB060}), java.util.Map.entry("art_claw", new int[] {0x211E38, 0xB8C4FF}), java.util.Map.entry("art_eye", new int[] {0x2E2A50, 0xFFE08A}),
            java.util.Map.entry("art_chains", new int[] {0x5C5658, 0xFF8A3A}), java.util.Map.entry("art_plume", new int[] {0x34489A, 0xB4CCFF}),
            java.util.Map.entry("art_scythe", new int[] {0xFFFFFF, 0xFFFFFF}), java.util.Map.entry("art_tomb", new int[] {0xFFFFFF, 0xFFFFFF}), java.util.Map.entry("art_tentacles", new int[] {0x2F6072, 0xF09AB4}), java.util.Map.entry("art_fault", new int[] {0x6E5A4C, 0xFF8A3A}), java.util.Map.entry("art_mask", new int[] {0xFFFFFF, 0xFFFFFF}));
    private static final java.util.Set<String> LIT_ARTS = java.util.Set.of("art_flame", "art_moon", "art_stone", "art_ring", "art_lantern", "art_grave", "art_kite", "art_bell", "art_scales", "art_page", "art_star", "art_guillotine", "art_boil", "art_wail", "art_hole", "art_maw", "art_legs", "art_web", "art_spikes", "art_sword", "art_serpents", "art_puppet", "art_ribs", "art_bonehand", "art_claw", "art_eye", "art_chains", "art_plume", "art_scythe", "art_tomb", "art_tentacles", "art_fault", "art_mask");

    private static void mesh(String name, PoseStack pose, MultiBufferSource buffers, int light, float alpha) {
        SkinnedMesh m = SkinnedMesh.get(name);
        if (m != null) {
            m.rest();
            m.bend();
            draw(m, pose, buffers, Fine.sheer(ICE), light, alpha);
        }
    }

    /** Meshes hang upside down from 1.5 up, the way the game's own models do. */
    private static void draw(SkinnedMesh m, PoseStack pose, MultiBufferSource buffers, RenderType type, int light, float alpha) {
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5f, 0);
        m.draw(pose, buffers, type, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, alpha);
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
            draw(m, pose, buffers, Fine.sheer(ICE), light, 0.45f + 0.5f * Mth.sqrt(left));
        });
    }

    /** A crescent with a bright front edge: three sheets that open towards the back, so it has a body from every side. */
    private void wave(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        float w = e.size(), fade = Mth.clamp((e.life() - age) / 6f, 0, 1) * Mth.clamp(age / 1.5f, 0.2f, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, e.xRotO, e.getXRot())));
        if (e.turn() > 0.5f) { // a front of standing flames, following the same curve
            float now = e.level().getGameTime() % 100000 + partial, h = (1.2f + e.tall()) * fade;
            int n = 2 * Math.max(2, Math.round(w * 0.9f));
            pose.pushPose();
            pose.translate(0, -0.55f * h, 0);
            for (int back = 1; back >= 0; back--) {
                for (int i = 0; i < n; i++) {
                    float a = -1 + 2f * i / n, b = -1 + 2f * (i + 1) / n, d = back * 0.55f;
                    flame(pose, buffers, a * w, -a * a * w * 0.7f - d, b * w, -b * b * w * 0.7f - d, h * (back == 0 ? 1 : 1.35f) * (1 - 0.35f * Math.max(a * a, b * b)), now * 1.6f + back * 7, 0.95f * fade, i % 2 == 0);
                }
            }
            pose.popPose();
        }
        VertexConsumer out = buffers.getBuffer(Fine.lit(SLASH));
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
        Flourish.wave(pose, buffers, w * 1.02f, deep, tall, e.edge(), e.core(), 0.85f * fade, age);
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

    /** One sheet of fire standing between two points on the ground. The picture has sixteen frames and runs on into its neighbours. */
    private static void flame(PoseStack pose, MultiBufferSource buffers, float x1, float z1, float x2, float z2, float h, float time, float alpha, boolean mirrored) {
        VertexConsumer out = buffers.getBuffer(Fine.lit(FIRE));
        float t = Math.max(0, time) * 0.62f, mix = t - Mth.floor(t);
        for (int k = 0; k < 2; k++) { // two frames, one fading into the next
            int f = (Mth.floor(t) + k) & 15;
            float a = alpha * (k == 0 ? 1 - mix * mix : 1 - (1 - mix) * (1 - mix)), u0 = (f % 4) / 4f + 0.001f, u1 = u0 + 0.248f, v0 = (f / 4) / 4f + 0.001f, v1 = v0 + 0.248f;
            for (int c = 0; c < 4; c++) {
                boolean right = c == 1 || c == 2, top = c >= 2;
                out.vertex(pose.last().pose(), right ? x2 : x1, top ? h : 0, right ? z2 : z1).color(255, 255, 255, (int) (255 * a)).uv(right != mirrored ? u1 : u0, top ? v0 : v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
        }
    }

    /** A picture lying on the ground. */
    private static void flat(PoseStack pose, MultiBufferSource buffers, ResourceLocation tex, float r, float y, float turn, int rgb, float alpha) {
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.mulPose(Axis.YP.rotation(turn));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        square(pose, buffers.getBuffer(Fine.lit(tex)), r, rgb, alpha);
        pose.popPose();
    }

    private static void square(PoseStack pose, VertexConsumer out, float r, int rgb, float alpha) {
        for (int c = 0; c < 4; c++) {
            float x = c == 1 || c == 2 ? 1 : -1, y = c >= 2 ? 1 : -1;
            out.vertex(pose.last().pose(), x * r, y * r, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(alpha, 0, 1) * 255)).uv(x / 2 + 0.5f, 0.5f - y / 2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
    }

    /** A bar of light from one point to another, turned to face you. */
    private void strip(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, Vec3 eye, float w, int edge, int core, float alpha) {
        VertexConsumer out = buffers.getBuffer(Fine.lit(BEAM));
        Vec3 dir = to.subtract(from).normalize();
        float[][] layers = {{2.4f, 0.55f}, {1.2f, 1}, {0.6f, 1}};
        for (int l = 0; l < 3; l++) {
            int rgb = l == 2 ? core : edge;
            for (int c = 0; c < 4; c++) {
                Vec3 p = c == 1 || c == 2 ? to : from, v = p.add(dir.cross(eye.subtract(p)).normalize().scale((c >= 2 ? 1 : -1) * w * layers[l][0])).add(eye.subtract(p).normalize().scale(0.03 * l));
                out.vertex(pose.last().pose(), (float) v.x, (float) v.y, (float) v.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * layers[l][1] * alpha)).uv(c == 1 || c == 2 ? 1 : 0, c >= 2 ? 1 : 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
        }
        blob(pose, buffers, from, w * 3, edge, 0.8f * alpha);
    }

    /** Fire licking along a sword held at the side. Your own arm would be in the way, so it isn't drawn when you look through your own eyes. */
    private void bladeFire(Conjured e, LivingEntity who, float k, float partial, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (who == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float now = e.level().getGameTime() % 100000 + partial, swing = Mth.sin(Mth.sqrt(who.getAttackAnim(partial)) * Mth.PI);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)));
        pose.translate(-0.37, 0.80 + swing * 0.55, 0.30 + swing * 0.35);
        pose.mulPose(Axis.XP.rotationDegrees(68 - swing * 60));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(45 + i * 90));
            flame(pose, buffers, -0.30f, 0, 0.30f, 0, 1.75f * k, now + i * 6.5f, 0.75f, i == 1);
            pose.popPose();
        }
    }

    /** Four walls and a lid rise, shut, and fold in on whatever is inside. */
    private void coffin(Conjured e, float age, PoseStack pose, MultiBufferSource buffers) {
        float up = Mth.clamp(age / com.ssbleach.captain.Aizen.BOX_SHUT, 0, 1), in = Mth.clamp((age - com.ssbleach.captain.Aizen.BOX_CRUSH + 3) / 5, 0, 1), gone = Mth.clamp((e.life() - age) / 7, 0, 1);
        up = up * up * (3 - 2 * up);
        float r = e.size() * (1 - in * in * 0.86f), h = e.tall() * up * (1 - 0.25f * in);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffers.getBuffer(pass == 0 ? Fine.sheer(COFFIN) : Fine.lit(COFFIN_GLOW));
            float s = r + pass * 0.02f, a = (pass == 0 ? 1 : 0.8f + 0.2f * Mth.sin(age * 0.5f)) * gone;
            float[][] c = {{-s, -s}, {s, -s}, {s, s}, {-s, s}};
            for (int i = 0; i < 4; i++) {
                float[] p = c[i], q = c[(i + 1) % 4];
                face(pose, out, a, p[0], 0, p[1], q[0], 0, q[1], q[0], h, q[1], p[0], h, p[1], up);
            }
            if (up >= 1) {
                face(pose, out, a, -s, h, -s, s, h, -s, s, h, s, -s, h, s, 1);
            }
        }
    }

    private static void face(PoseStack pose, VertexConsumer out, float alpha, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float shown) {
        float[][] p = {{ax, ay, az, 0, shown}, {bx, by, bz, 1, shown}, {cx, cy, cz, 1, 0}, {dx, dy, dz, 0, 0}};
        for (float[] v : p) {
            out.vertex(pose.last().pose(), v[0], v[1], v[2]).color(1, 1, 1, alpha).uv(v[3], v[4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
    }

    /** A light at the breastbone, and behind the back one more ring for each time it has grown. */
    private void halo(Conjured e, LivingEntity who, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (who == mc.player && mc.options.getCameraType().isFirstPerson() && mc.screen == null) {
            return;
        }
        float k = presence(e, age, 12), down = who.isCrouching() ? 0.25f : 0;
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)));
        for (int i = 0; i <= Math.round(e.tall()); i++) {
            pose.pushPose();
            pose.translate(0, 1.35 - down, 0.42 + i * 0.06);
            pose.mulPose(Axis.ZP.rotation(age * (i % 2 == 0 ? 0.02f : -0.026f) / (1 + i * 0.3f)));
            square(pose, buffers.getBuffer(Fine.lit(RING)), k * (0.52f + i * 0.30f), e.edge(), 0.9f * k);
            pose.popPose();
        }
        pose.translate(0, 1.22 - down, -0.24);
        pose.mulPose(Axis.YP.rotationDegrees(180 + Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot)));
        float beat = 1 + 0.12f * Mth.sin(age * 0.15f);
        blob(pose, buffers, Vec3.ZERO, 0.30f * k * beat, e.edge(), 0.9f);
        blob(pose, buffers, Vec3.ZERO, 0.13f * k * beat, e.core(), 1);
    }

    /** A soft point of light that always faces you. */
    private void blob(PoseStack pose, MultiBufferSource buffers, Vec3 at, float r, int rgb, float alpha) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer out = buffers.getBuffer(Fine.lit(GLOW));
        for (int c = 0; c < 4; c++) {
            float x = c == 1 || c == 2 ? 1 : -1, y = c >= 2 ? 1 : -1;
            out.vertex(pose.last().pose(), x * r, y * r, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (alpha * 255)).uv(x / 2 + 0.5f, 0.5f - y / 2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
        pose.popPose();
    }

    /** A Cero: strips of light along the line, each turned to face you, with a flare at both ends. */
    /** Real iron links between two places, as two flat strips that cross. */
    private void links(Conjured e, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float turn = e.turnO + Mth.wrapDegrees((e.turn() - e.turnO) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * partial, tilt = Mth.lerp(partial, e.tiltO, e.tilt()), far = Mth.lerp(partial, e.tallO, e.tall()), w = e.size();
        Vec3 dir = new Vec3(Mth.sin(turn) * Mth.cos(tilt), Mth.sin(tilt), Mth.cos(turn) * Mth.cos(tilt)), one = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize(), two = dir.cross(one);
        VertexConsumer out = buffers.getBuffer(Fine.skin(CHAIN));
        int lit = Math.max(LightTexture.block(light), 9) << 4 | light & 0xF00000;
        float whole = w * 8; // one picture is two links
        for (float at = 0; at < far; at += whole) {
            float end = Math.min(far, at + whole), sag0 = sag(at, far), sag1 = sag(end, far);
            for (int s = 0; s < 2; s++) {
                Vec3 side = (s == 0 ? one : two).scale(w);
                for (int c = 0; c < 4; c++) {
                    boolean last = c == 1 || c == 2;
                    Vec3 v = dir.scale(last ? end : at).add(side.scale(c >= 2 ? 1 : -1)).add(0, last ? sag1 : sag0, 0);
                    out.vertex(pose.last().pose(), (float) v.x, (float) v.y, (float) v.z).color(255, 255, 255, 255).uv((last ? (end - at) / whole : 0), (c >= 2 ? 0.5f : 0) + s * 0.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lit).normal(pose.last().normal(), 0, 1, 0).endVertex();
                }
            }
        }
    }

    private static float sag(float at, float far) {
        return -Math.min(0.5f, far * 0.03f) * 4 * at * (far - at) / Math.max(0.01f, far * far);
    }

    private void beam(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        float turn = e.turnO + Mth.wrapDegrees((e.turn() - e.turnO) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * partial, tilt = Mth.lerp(partial, e.tiltO, e.tilt()), far = Mth.lerp(partial, e.tallO, e.tall());
        Vec3 dir = new Vec3(Mth.sin(turn) * Mth.cos(tilt), Mth.sin(tilt), Mth.cos(turn) * Mth.cos(tilt)), to = dir.scale(far);
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ()));
        float k = Mth.clamp(age / 3, 0, 1) * Mth.clamp((e.life() - age) / 6f, 0, 1), throb = 1 + 0.07f * Mth.sin(age * 1.9f), w = e.size() * k * throb;
        VertexConsumer out = buffers.getBuffer(Fine.lit(BEAM));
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
        draw(m, pose, buffers, Fine.sheer(DRAGON), LightTexture.FULL_BRIGHT, 0.95f);
        draw(m, pose, buffers, Fine.lit(DRAGON_GLOW), LightTexture.FULL_BRIGHT, 1);
    }

    /** Lies on whatever ground is there, block by block. */
    private void frost(Conjured e, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light, ResourceLocation tex, boolean hot) {
        float r = e.size(), grow = Mth.clamp(age / 12, 0, 1), a = presence(e, age, 6) * 0.95f;
        r *= 1 - (1 - grow) * (1 - grow);
        if (r < 0.1f) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(hot ? Fine.lit(tex) : Fine.sheer(tex));
        Matrix4f m = pose.last().pose();
        double ex = Mth.lerp(partial, e.xOld, e.getX()), ey = Mth.lerp(partial, e.yOld, e.getY()), ez = Mth.lerp(partial, e.zOld, e.getZ());
        if (hot) {
            a *= 0.88f + 0.12f * Mth.sin(age * 0.13f);
        }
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
