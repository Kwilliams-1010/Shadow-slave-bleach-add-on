package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.client.SceneView;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Rarity;
import com.ssbleach.zanpakuto.Release;
import com.ssbleach.zanpakuto.Scenes;
import com.ssbleach.zanpakuto.Style;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Rare blades show themselves, one of each element, and the camera is given back. Left out of the jar. */
final class SceneShots {
    private static final Object[][] ACTS = {{Element.FLAME, Style.FANG, Rarity.RADIANT}, {Element.ICE, Style.WARD, Rarity.AGELESS}, {Element.STORM, Style.STEP, Rarity.RADIANT}, {Element.WIND, Style.BLOOM, Rarity.AGELESS},
            {Element.SHADOW, Style.STEP, Rarity.RADIANT}, {Element.MOON, Style.BLOOM, Rarity.AGELESS}, {Element.BLOOD, Style.FANG, Rarity.RADIANT}, {Element.STONE, Style.WARD, Rarity.AGELESS}};
    private static int act = -1, t;
    private static int blows;

    static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }

    static void tick(Minecraft mc, int now) {
        if (now == 5) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) -> blows += e.getEntity() instanceof ServerPlayer hit && Scenes.in(hit) ? 1 : 0);
        }
        if (now == 10) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                com.ssbleach.realm.Ladder.grant(sp, 7);
                Scenes.want(sp, true);
                sp.serverLevel().setDayTime(13400);
                sp.serverLevel().getChunk(56, 56);
                sp.connection.teleport(900.5, sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 20, 0);
            });
        }
        if (now < 80) {
            return;
        }
        if (act < 0 || t > 40 && !SceneView.running()) {
            if (act >= 0) {
                String n = ((Element) ACTS[act][0]).name();
                say(n + ": the camera comes back", mc.getCameraEntity() == mc.player && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK, mc.getCameraEntity());
                server(mc, sp -> {
                    say(n + ": it ends in Bankai", Release.inBankai(sp), "");
                    say(n + ": and nothing hurt them", blows == 0, blows);
                    sp.hurt(sp.damageSources().generic(), 1);
                    say(n + ": but now it can", sp.getHealth() < sp.getMaxHealth(), sp.getHealth());
                });
            }
            act++;
            t = 0;
            if (act >= ACTS.length) {
                Later.go(mc);
                act = ACTS.length;
                return;
            }
        }
        if (act >= ACTS.length) {
            return;
        }
        t++;
        Object[] a = ACTS[act];
        if (t == 1) {
            server(mc, sp -> {
                DevAccess.release(sp, 0);
                DevAccess.restBankai(sp);
                sp.serverLevel().getEntitiesOfClass(com.ssbleach.fx.Conjured.class, sp.getBoundingBox().inflate(40)).forEach(e -> e.discard());
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.rareBlade(sp, (Element) a[0], (Style) a[1], (Rarity) a[2], 5 + act));
                PlayerSoulApi.setEssence(sp, 500);
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(60)).forEach(e -> e.discard());
                sp.setHealth(sp.getMaxHealth());
                blows = 0;
            });
        }
        if (t == 14) {
            server(mc, sp -> say(a[0] + ": Bankai starts a scene", DevAccess.bankai(sp, ZanpakutoItem.of(sp.getMainHandItem())) && Scenes.in(sp) && !Release.inBankai(sp), ""));
        }
        if (t == 30) {
            server(mc, sp -> sp.hurt(sp.damageSources().generic(), 5));
        }
        int long_ = ((Rarity) a[2]).scene;
        float[] when = {0.17f, 0.5f, 0.68f, 0.9f};
        for (int i = 0; i < 4; i++) {
            if (t == 14 + Math.round(long_ * when[i])) {
                ScreenShots.shot(mc, "s_" + act + "_" + i);
            }
        }
    }

    /** Skipping, turning it off, and only looking. */
    private static final class Later {
        private static int k;

        static void go(Minecraft mc) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
                if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) {
                    step(mc, k++);
                }
            });
        }

        private static void step(Minecraft mc, int k) {
            switch (k) {
                case 2 -> server(mc, sp -> {
                    DevAccess.release(sp, 0);
                    DevAccess.restBankai(sp);
                    PlayerSoulApi.setEssence(sp, 500);
                    DevAccess.bankai(sp, ZanpakutoItem.of(sp.getMainHandItem()));
                });
                case 24 -> mc.options.keyShift.setDown(true);
                case 30 -> {
                    mc.options.keyShift.setDown(false);
                    say("sneak skips it", !SceneView.running() && mc.getCameraEntity() == mc.player, "");
                    server(mc, sp -> say("skipping still gives Bankai", Release.inBankai(sp) && !Scenes.in(sp), ""));
                }
                case 34 -> server(mc, sp -> {
                    DevAccess.release(sp, 0);
                    DevAccess.restBankai(sp);
                    PlayerSoulApi.setEssence(sp, 500);
                    Scenes.want(sp, false);
                    say("turned off, Bankai is at once", DevAccess.bankai(sp, ZanpakutoItem.of(sp.getMainHandItem())) && Release.inBankai(sp) && !Scenes.in(sp), "");
                    DevAccess.release(sp, 0);
                    Scenes.want(sp, true);
                    say("a look at your own scene", DevAccess.showScene(sp) == null && Scenes.in(sp), "");
                });
                case 60 -> server(mc, sp -> {
                    sp.invulnerableTime = 0;
                    sp.hurt(sp.damageSources().generic(), 1);
                    say("a blow ends it, and it gave nothing", !Scenes.in(sp) && !Release.inBankai(sp), "");
                    DevAccess.showScene(sp);
                });
                case 80 -> server(mc, sp -> sp.kill());
                case 90 -> say("dying gives the camera back", !SceneView.running() && mc.getCameraEntity() == mc.player, mc.getCameraEntity());
                case 100 -> mc.stop();
                default -> {
                }
            }
        }
    }
}
