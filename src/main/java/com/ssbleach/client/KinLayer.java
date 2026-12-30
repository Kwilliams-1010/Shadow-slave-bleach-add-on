package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import com.ssbleach.client.SkinnedMesh.Bone;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.Kindred;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Masks, horns, plates and tails: what a kin adds to a player, over whatever they're wearing. */
final class KinLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private KinLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    static void add(EntityRenderersEvent.AddLayers e) {
        Pair.add(e);
        for (String skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer r) {
                r.addLayer(new KinLayer(r));
            }
        }
    }

    private static final String[] ELEMENTS = {"flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone"}, STYLES = {"fang", "bloom", "step", "ward"};
    private static final int WHITE = 0xFFFFFF;

    /** One thing they wear: its colour, the colour of its light, and for a crest how big it has grown. */
    record Piece(String mesh, int tint, int glow, float size) {
    }

    private static int soft(int color, float k) {
        return FastColor.ARGB32.lerp(k, 0xFFFFFFFF, 0xFF000000 | color);
    }

    /** As bright as that colour goes. */
    private static int bright(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, m = Math.max(1, Math.max(r, Math.max(g, b)));
        return soft((r * 255 / m) << 16 | (g * 255 / m) << 8 | b * 255 / m, 0.8f);
    }

    /** What they look like with nothing held back. */
    private static int all(int kin, int look) {
        return switch (Kin.at(kin)) {
            case HOLLOW -> 3;
            case UNMASKED -> 3;
            case KEEPSAKER -> 2;
            case WAKEFUL, BEARER -> 1;
            default -> look;
        };
    }

    /** Everything somebody of this kin has on, all of it following from their own blade. */
    static List<Piece> pieces(int[] k) {
        List<Piece> out = new ArrayList<>();
        boolean bankai = (k[1] & Kindred.BANKAI) != 0, ace = (k[1] & Kindred.ACE) != 0;
        int look = ace ? all(k[0], k[1] & 15) : k[1] & 15, eyes = bright(k[4]), own = soft(k[4], ace ? 0.5f : 0.82f);
        String style = STYLES[Math.floorMod(k[3], 4)], element = ELEMENTS[Math.floorMod(k[2], 8)];
        float crest = 0;
        int part = ace ? 0 : Math.min(2, k[1] / Kindred.PART & 7);
        String much = part == 0 ? "" : part == 1 ? "_half" : "_bit"; // a mask grows as its owner gets used to it
        float grown = part == 0 ? 1 : part == 1 ? 0.72f : 0.45f;
        boolean back = bankai;
        switch (Kin.at(k[0])) {
            case HOLLOW -> {
                out.add(new Piece("mask_" + style + (look <= 1 ? "_1" : "_2"), WHITE, eyes, 1));
                if (look >= 2) {
                    out.add(new Piece("growth_" + Math.min(3, look), WHITE, eyes, 1));
                }
                crest = look <= 1 ? 0.56f : look == 2 ? 0.8f : 1;
            }
            case UNMASKED -> {
                out.add(new Piece("piece_" + style, WHITE, eyes, 1));
                crest = 0.5f;
                if ((look & 1) != 0) {
                    out.add(new Piece("form_unmasked", own, eyes, 1));
                    crest = 0.85f;
                    back = true;
                }
                if ((look & 2) != 0) {
                    out.add(new Piece("splinters", WHITE, eyes, 1));
                }
            }
            case BEARER -> {
                if (look == 1) {
                    out.add(new Piece("bearer_" + style + much, WHITE, eyes, 1));
                }
                crest = look == 1 ? grown : 0;
            }
            case REAPER -> {
                if (bankai) {
                    out.add(new Piece("form_reaper", WHITE, eyes, 1));
                }
            }
            case WAKEFUL -> {
                out.add(new Piece("kin_wakeful", WHITE, WHITE, 1));
                if (look == 1) {
                    out.add(new Piece("form_wakeful", soft(k[4], 0.25f), eyes, 1));
                    back = true;
                }
            }
            case KEEPSAKER -> {
                if (look == 1) {
                    out.add(new Piece("kin_keepsaker", WHITE, WHITE, 1));
                } else if (look == 2) {
                    out.add(new Piece("form_keepsaker", WHITE, eyes, 1));
                    back = true;
                }
            }
            default -> back = false;
        }
        if ((k[1] & Kindred.FACE) != 0 && Kin.at(k[0]) != Kin.HOLLOW) { // Ichigo's goes over whatever's there
            out.removeIf(p -> p.mesh().startsWith("piece_") || p.mesh().startsWith("bearer_"));
            out.add(new Piece("mask_" + style + "_2" + much, WHITE, 0xFFC23A, 1));
        }
        if (ace) { // all of it at once, and more of it
            crest = crest == 0 ? 1 : 1.3f;
            back = true;
        }
        int world = Kindred.world(k[1]);
        String form = Shed.form(k);
        if (form != null) { // nothing over them: this is them
            out.removeIf(p -> !Shed.OPEN.contains(form) || com.ssbleach.zanpakuto.Forms.named(form).once() || p.mesh().startsWith("form_") || p.mesh().startsWith("growth_"));
            int light = bright(com.ssbleach.zanpakuto.Scenes.color(world));
            out.add(new Piece("garb_" + form, WHITE, light, 1));
            out.add(new Piece("garb_" + form + "_limbs", WHITE, light, 1));
            crest = 0;
            back = false;
        } else if (world > 0) { // an Aspect's, and nothing else
            out.removeIf(p -> p.mesh().startsWith("form_") || p.mesh().startsWith("growth_"));
            out.add(new Piece("garb_" + Domain.ELEMENTS[7 + world], WHITE, bright(com.ssbleach.zanpakuto.Scenes.color(world)), 1));
            crest = 0;
            back = false;
        } else if (bankai) { // the sword's own idea of what they should be wearing, over all of that
            out.removeIf(p -> p.mesh().startsWith("form_") || p.mesh().startsWith("growth_"));
            out.add(new Piece("garb_" + element, WHITE, eyes, 1));
            crest = Math.max(crest, 0.9f);
        }
        int evolved = k[1] / Kindred.EVOLVED;
        if (evolved > 0 && form == null && world == 0 && !bankai) { // what the stone left
            out.add(new Piece("evolved_" + Math.min(3, evolved), soft(Kin.at(k[0]).color, 0.9f), bright(Kin.at(k[0]).color), 1));
        }
        if (crest > 0) {
            out.add(new Piece("crest_" + element, own, eyes, crest));
        }
        if (back) {
            out.add(new Piece("back_" + element, own, eyes, 1));
        }
        return out;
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

    /** Cloth over one leg. The leg pushes whatever's on the side it swings to; the rest hangs straight down, however far they lean. */
    private static void cloth(SkinnedMesh m, String side, ModelPart leg, ModelPart body, float speed, float flow, float age) {
        float hang = -body.xRot, stir = flow + Mth.sin(age * 0.11f) * 0.015f;
        Bone front = m.bone("cloth_" + side + "f"), back = m.bone("cloth_" + side + "b");
        front.xRot = Mth.clamp(leg.xRot, -1.5f, 0) * 0.98f + Math.max(0, leg.xRot) * 0.12f + hang + stir;
        back.xRot = Mth.clamp(leg.xRot, 0, 1.2f) * 0.98f + 0.08f * speed + hang + stir;
        front.zRot = back.zRot = leg.zRot;
        front.yRot = back.yRot = leg.yRot * 0.6f;
        float set = body.xRot > 0.2f ? leg.z - 12 * Mth.sin(body.xRot) : 0; // crouching, the legs stand further back than the hips
        front.z = back.z = set;
    }

    /** One arm of what they are now, for their own eyes. */
    static void hand(int[] kin, PlayerModel<?> body, boolean left, PoseStack pose, MultiBufferSource buffers, int light) {
        SkinnedMesh m = SkinnedMesh.get("garb_" + Shed.form(kin) + "_limbs");
        if (m == null) {
            return;
        }
        m.rest();
        for (String n : new String[] {"head", "mane", "right_leg", "left_leg", left ? "right_arm" : "left_arm"}) {
            m.bone(n).scale = 0;
        }
        Bone b = m.bone(left ? "left_arm" : "right_arm");
        b.zRot = left ? -0.05f : 0.05f;
        m.bend();
        String n = "garb_" + Shed.form(kin) + "_limbs";
        m.draw(pose, buffers, Fine.skin(SsBleach.id("textures/entity/" + n + ".png")), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer who, float walk, float speed, float partial, float age, float yaw, float pitch) {
        if (!who.isInvisible()) {
            int over = net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(who, 0);
            ClientKin.Change c = ClientKin.changing(who.getUUID());
            if (c != null) {
                change(c, ClientKin.of(who.getUUID()), getParentModel(), pose, buffers, light, over, walk, speed, age, partial);
            } else {
                draw(ClientKin.of(who.getUUID()), getParentModel(), pose, buffers, light, over, walk, speed, age, 1);
            }
        }
    }

    /** How far into it the cocoon's finished, and when it opens. */
    static final float SPUN = 0.16f, OUT = 0.9f;

    /** All of it, on any body shaped like a player. */
    static void draw(int[] kin, PlayerModel<?> body, PoseStack pose, MultiBufferSource buffers, int light, int over, float walk, float speed, float age, float shade) {
        for (Piece p : pieces(kin)) {
            draw(p, body, pose, buffers, light, over, walk, Math.min(1, speed), age, shade, 1);
        }
    }

    /** Somebody whose mask is on its way: what's new grows, and what's gone rots. */
    private static void change(ClientKin.Change c, int[] kin, PlayerModel<?> body, PoseStack pose, MultiBufferSource buffers, int light, int over, float walk, float speed, float age, float partial) {
        List<Piece> was = pieces(c.was()), is = pieces(kin);
        float far = c.far(partial);
        if ("cho".equals(Shed.form(kin))) { // it spins something round itself first, and comes out of that
            Piece shell = new Piece("garb_cho_cocoon", WHITE, bright(com.ssbleach.zanpakuto.Scenes.color(Kindred.world(kin[1]))), 1);
            float beat = far < OUT ? 1 : 0;
            pose.pushPose();
            if (beat > 0 && far > SPUN) {
                float throb = Math.max(0, Mth.sin(age * 0.26f)) * 0.03f + (far - SPUN) * 0.03f;
                pose.translate(0, 1.5, 0); // about where it stands
                pose.scale(1 + throb, 1 - throb * 0.5f, 1 + throb);
                pose.mulPose(com.mojang.math.Axis.ZP.rotation(Mth.sin(age * 1.7f) * 0.03f * Mth.clamp((far - 0.55f) / 0.3f, 0, 1)));
                pose.translate(0, -1.5, 0);
            }
            draw(shell, body, pose, buffers, light, over, walk, 0, age, 1, far < SPUN ? far / SPUN : far < OUT ? 1 : 1 - (far - OUT) / (1 - OUT));
            pose.popPose();
            if (far < SPUN) {
                was.forEach(p -> draw(p, body, pose, buffers, light, over, walk, Math.min(1, speed), age, 1, 1));
            } else if (far >= OUT) {
                is.forEach(p -> draw(p, body, pose, buffers, light, over, walk, Math.min(1, speed), age, 1, 1));
            }
            return;
        }
        for (Piece p : is) {
            draw(p, body, pose, buffers, light, over, walk, Math.min(1, speed), age, 1, was.stream().anyMatch(o -> o.mesh.equals(p.mesh)) ? 1 : far);
        }
        for (Piece p : was) {
            if (is.stream().noneMatch(o -> o.mesh.equals(p.mesh))) {
                draw(p, body, pose, buffers, light, over, walk, Math.min(1, speed), age, 1, 1 - far);
            }
        }
    }

    private static void draw(Piece p, PlayerModel<?> body, PoseStack pose, MultiBufferSource buffers, int light, int over, float walk, float speed, float age, float shade, float left) {
        SkinnedMesh m = SkinnedMesh.get(p.mesh);
        if (m == null || left <= 0) {
            return;
        }
        m.rest();
        pose.pushPose();
        follow(m, "head", body.head);
        follow(m, "body", body.body);
        follow(m, "right_arm", body.rightArm);
        follow(m, "left_arm", body.leftArm);
        follow(m, "right_leg", body.rightLeg);
        follow(m, "left_leg", body.leftLeg);
        if (p.size != 1) { // smaller, but still sitting on the head
            Bone h = m.bone("head");
            h.scale = p.size;
            h.y -= 6 * (1 - p.size);
        }
        for (int i = 1; i <= 3; i++) { // a tail, if it has one
            Bone t = m.bone("tail" + i);
            t.xRot = 0.10f * i * 0.5f + 0.25f * speed + Mth.sin(age * 0.06f - i * 0.7f) * 0.05f;
            t.yRot = Mth.sin(age * 0.05f - i * 0.8f) * 0.16f + Mth.sin(walk * 0.6f - i) * 0.14f * speed;
        }
        float flow = Mth.sin(age * 0.07f) * 0.03f;
        m.bone("coat_l").xRot = body.leftLeg.xRot * 0.55f + 0.12f * speed + flow;
        m.bone("coat_r").xRot = body.rightLeg.xRot * 0.55f + 0.12f * speed + flow;
        m.bone("coat_b").xRot = Mth.clamp(Math.max(body.leftLeg.xRot, body.rightLeg.xRot), 0, 1.1f) * 0.9f + 0.1f * speed + flow - body.body.xRot;
        cloth(m, "l", body.leftLeg, body.body, speed, flow, age);
        cloth(m, "r", body.rightLeg, body.body, speed, flow, age + 40);
        Bone mane = m.bone("mane"); // hair hangs down, wherever they look
        mane.xRot = Mth.clamp(-body.head.xRot, -0.5f, 1.1f) + 0.3f * speed + 0.03f + Mth.sin(age * 0.05f) * 0.03f;
        mane.zRot = Mth.sin(walk * 0.6662f) * 0.06f * speed + Mth.sin(age * 0.037f) * 0.02f;
        float slow = p.mesh.equals("garb_cho") ? 3 : 1; // broad ones go further, all in one piece
        float beat = slow * Mth.sin(age * (slow > 1 ? 0.13f : 0.09f)) * 0.07f + Mth.sin(walk * 0.4f) * 0.06f * speed, fold = 0.22f * speed;
        m.bone("wing_l").yRot = -beat - fold;
        m.bone("wing_r").yRot = beat + fold;
        m.bone("wing_l").zRot = beat * 0.7f;
        m.bone("wing_r").zRot = -beat * 0.7f;
        if (p.mesh.startsWith("back_")) { // it breathes
            m.bone("body").xRot += Mth.sin(age * 0.05f) * 0.02f;
            m.bone("body").y += Mth.sin(age * 0.06f) * 0.35f;
        }
        m.bend();
        var skin = Fine.skin(SsBleach.id("textures/entity/" + p.mesh + ".png"));
        float r = shade * (p.tint >> 16 & 255) / 255f, g = shade * (p.tint >> 8 & 255) / 255f, b = shade * (p.tint & 255) / 255f;
        if (left < 1) {
            m.drawRotten(pose, buffers.getBuffer(skin), light, over, r, g, b, left, false);
        } else {
            m.draw(pose, buffers, skin, light, over, r, g, b, 1);
        }
        if ((!Quality.low() || p.mesh.startsWith("garb_")) && GLOWS.computeIfAbsent(p.mesh, n -> Minecraft.getInstance().getResourceManager().getResource(SsBleach.id("textures/entity/" + n + "_glow.png")).isPresent())) {
            var lit = Fine.lit(SsBleach.id("textures/entity/" + p.mesh + "_glow.png"));
            r = (p.glow >> 16 & 255) / 255f;
            g = (p.glow >> 8 & 255) / 255f;
            b = (p.glow & 255) / 255f;
            if (left < 1) {
                m.drawRotten(pose, buffers.getBuffer(lit), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, left, true);
            } else {
                m.draw(pose, buffers, lit, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, 1);
            }
        }
        pose.popPose();
    }

    private static final Map<String, Boolean> GLOWS = new HashMap<>();
}
