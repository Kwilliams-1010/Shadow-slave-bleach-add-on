package com.ssbleach.client;

import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kindred;
import com.ssbleach.zanpakuto.Scenes;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Somebody in a form past Bankai has another body. Theirs, and whatever they had on, isn't drawn under it, so nothing of it can stick out. */
@Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT)
final class Shed {
    private Shed() {
    }

    /** Which form somebody who looks like this is in, or null. */
    static String form(int[] k) {
        int world = Kindred.world(k[1]);
        return world > Scenes.CALLINGS.length && world <= Scenes.WORLDS.length ? Scenes.WORLDS[world - 1] : null;
    }

    /** In these their own face still shows. In the rest there's something else where it was. */
    static final java.util.Set<String> OPEN = java.util.Set.of("hell", "segunda", "hakuyoku", "cho");

    /** Their new body, read before it's needed. @return whether it's all there */
    static boolean ready(String form) {
        boolean all = true;
        if (SkinnedMesh.get("garb_" + form + "_limbs") != null) {
            for (String n : new String[] {"garb_" + form, "garb_" + form + "_limbs"}) {
                all &= Fine.here(SsBleach.id("textures/entity/" + n + ".png"));
            }
        }
        return all && (!form.equals("cho") || Fine.here(SsBleach.id("textures/entity/garb_cho_cocoon.png")));
    }

    /** Whether the new body has taken over: a little after it starts growing, and until it has nearly rotted away. */
    private static String is(UUID who, float partial) {
        String now = form(ClientKin.of(who));
        ClientKin.Change c = ClientKin.changing(who);
        String was = c == null ? now : form(c.was());
        if (now != null && !ready(now)) { // on a slow computer, better their old one than none
            return null;
        }
        return java.util.Objects.equals(now, was) ? now : now != null ? c.far(partial) > (now.equals("cho") ? KinLayer.SPUN : 0.62f) ? now : null : c.far(partial) < 0.3f ? was : null;
    }

    /** Whether they have a coat of their own Bankai's on, and their robes ought to lie flat. */
    static boolean coat(UUID who) {
        int look = ClientKin.of(who)[1];
        return (look & Kindred.BANKAI) != 0 || Kindred.world(look) > 0;
    }

    /** What was taken off for one player, until they've been drawn. */
    private static final List<RenderLayer<?, ?>> OFF = new ArrayList<>();
    private static final List<Integer> AT = new ArrayList<>();
    private static List<RenderLayer<?, ?>> from;
    private static boolean broken;

    private static void back() {
        for (int i = OFF.size() - 1; i >= 0; i--) {
            from.add(Math.min(AT.get(i), from.size()), OFF.get(i));
        }
        OFF.clear();
        AT.clear();
        from = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderPlayerEvent.Pre e) {
        back();
        String form = is(e.getEntity().getUUID(), e.getPartialTick());
        if (form == null) {
            return;
        }
        PlayerModel<AbstractClientPlayer> m = e.getRenderer().getModel();
        ClientKin.Change c = ClientKin.changing(e.getEntity().getUUID());
        boolean shut = c != null && form.equals("cho") && c.far(e.getPartialTick()) < KinLayer.OUT; // still in there
        boolean face = !shut && OPEN.contains(form) && m.head.visible;
        m.setAllVisible(false);
        m.head.visible = face;
        m.hat.visible = face;
        PlayerRenderer r = e.getRenderer();
        if (broken) {
            return;
        }
        try {
            from = ObfuscationReflectionHelper.getPrivateValue(LivingEntityRenderer.class, r, "f_115291_");
            for (int i = from.size() - 1; i >= 0; i--) {
                if (from.get(i) instanceof HumanoidArmorLayer || from.get(i) instanceof ElytraLayer) {
                    AT.add(i);
                    OFF.add(from.remove(i));
                }
            }
        } catch (RuntimeException x) { // then their armor shows, and that's all
            broken = true;
            SsBleach.LOG.warn("Can't take armor off somebody in a form", x);
        }
    }

    @SubscribeEvent
    public static void after(RenderPlayerEvent.Post e) {
        back();
    }

    @SubscribeEvent
    public static void hand(RenderArmEvent e) {
        var who = e.getPlayer();
        if (is(who.getUUID(), 0) != null && form(ClientKin.of(who.getUUID())) != null && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(who) instanceof PlayerRenderer r) {
            KinLayer.hand(ClientKin.of(who.getUUID()), r.getModel(), e.getArm() == net.minecraft.world.entity.HumanoidArm.LEFT, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
            e.setCanceled(true);
        }
    }
}
