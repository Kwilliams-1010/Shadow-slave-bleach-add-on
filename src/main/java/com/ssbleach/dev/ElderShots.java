package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Aizen;
import com.ssbleach.captain.Decoy;
import com.ssbleach.captain.Yamamoto;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.fx.Conjured;
import com.ssbleach.item.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pictures of Yamamoto's and Aizen's powers. Left out of the jar. */
final class ElderShots {
    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "e_" + n);
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void view(Minecraft mc, CameraType c) {
        mc.options.setCameraType(c);
    }

    static void tick(Minecraft mc, int t) {
        if (mc.player != null && mc.player.isDeadOrDying() && t < 40) {
            mc.player.respawn();
        }
        if (mc.screen != null && t < 1500) {
            mc.setScreen(null);
        }
        ResourceLocation ya = Yamamoto.ASPECT, ai = Aizen.ASPECT;
        Item ryu = ModItems.RYUJIN_JAKKA.get(), kyo = ModItems.KYOKA_SUIGETSU.get();
        switch (t) {
            case 40 -> PowerShots.run(mc, sp -> {
                if (sp.level().dimension() != Level.OVERWORLD) {
                    com.ssbleach.realm.Realms.goHome(sp);
                }
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                sp.server.overworld().setDayTime(12700);
                sp.serverLevel().setWeatherParameters(99999, 0, false, false);
                sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            });
            case 60 -> {
                mc.options.renderDistance().set(8);
                mc.options.hideGui = true;
                view(mc, CameraType.THIRD_PERSON_BACK);
                PowerShots.scene(mc, ya, ryu, 0, 9, 3, 9);
            }
            case 260 -> PowerShots.use(mc, 0);
            case 284 -> shot(mc, "slash");
            case 287 -> shot(mc, "slash2");
            case 320 -> PowerShots.scene(mc, ya, ryu, 0, 4, 2, 6);
            case 330 -> PowerShots.use(mc, 2);
            case 360 -> shot(mc, "wall");
            case 380 -> PowerShots.scene(mc, ya, ryu, 3, 2);
            case 390 -> PowerShots.use(mc, 3);
            case 425 -> shot(mc, "aura");
            case 440 -> {
                PowerShots.scene(mc, ya, ryu, 0, 12, 2, 13);
                PowerShots.run(mc, sp -> sp.setXRot(2));
            }
            case 450 -> PowerShots.use(mc, 4);
            case 500 -> shot(mc, "cage");
            case 631 -> shot(mc, "cage_falls");
            case 650 -> {
                PowerShots.scene(mc, ya, ryu);
                view(mc, CameraType.THIRD_PERSON_FRONT);
            }
            case 660 -> PowerShots.run(mc, sp -> TransformationApi.start(sp, Yamamoto.BANKAI));
            case 668 -> shot(mc, "zanka_in");
            case 720 -> shot(mc, "zanka");
            case 721 -> view(mc, CameraType.THIRD_PERSON_BACK);
            case 735 -> shot(mc, "zanka_back");
            // Aizen
            case 760 -> {
                view(mc, CameraType.THIRD_PERSON_BACK);
                PowerShots.scene(mc, ai, kyo, -3, 12, 3, 12);
                PowerShots.run(mc, sp -> sp.serverLevel().getEntitiesOfClass(Husk.class, sp.getBoundingBox().inflate(40)).forEach(h -> {
                    h.setNoAi(false);
                    h.setTarget(sp);
                }));
            }
            case 768 -> PowerShots.use(mc, 0);
            case 806 -> PowerShots.run(mc, sp -> sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot() + 24, 12));
            case 812 -> {
                shot(mc, "decoy");
                PowerShots.run(mc, sp -> {
                    var d = sp.serverLevel().getEntitiesOfClass(Decoy.class, sp.getBoundingBox().inflate(30));
                    var h = sp.serverLevel().getEntitiesOfClass(Husk.class, sp.getBoundingBox().inflate(40));
                    say("a copy walks out", d.size() == 1, d);
                    say("and they go for it", !h.isEmpty() && h.stream().allMatch(x -> x.getTarget() instanceof Decoy), h.stream().map(x -> x.getTarget()).toList());
                    say("so he hits harder", Aizen.open(sp), "");
                    if (!d.isEmpty()) {
                        d.get(0).hurt(sp.damageSources().generic(), 1000);
                    }
                });
            }
            case 815 -> shot(mc, "decoy_shatters");
            case 830 -> {
                PowerShots.scene(mc, ai, kyo, -2, 7, 2, 7, 0, 9);
                PowerShots.run(mc, sp -> sp.serverLevel().getEntitiesOfClass(Husk.class, sp.getBoundingBox().inflate(40)).forEach(h -> {
                    h.setNoAi(false);
                    h.setTarget(sp);
                }));
            }
            case 838 -> PowerShots.use(mc, 2);
            case 846 -> shot(mc, "kyoka");
            case 900 -> {
                shot(mc, "kyoka2");
                PowerShots.run(mc, sp -> {
                    var h = sp.serverLevel().getEntitiesOfClass(Husk.class, sp.getBoundingBox().inflate(40));
                    say("they turn on each other", h.stream().anyMatch(x -> x.getHealth() < x.getMaxHealth()) && h.stream().noneMatch(x -> x.getTarget() == sp), h.stream().map(x -> x.getHealth()).toList());
                });
            }
            case 920 -> PowerShots.scene(mc, ai, kyo, 0, 6);
            case 930 -> PowerShots.use(mc, 3);
            case 955 -> shot(mc, "bakudo");
            case 970 -> PowerShots.scene(mc, ai, kyo, 0, 11, 1, 12);
            case 980 -> PowerShots.use(mc, 4);
            case 1018 -> shot(mc, "box_rises");
            case 1035 -> shot(mc, "box");
            case 1049 -> shot(mc, "box_crush");
            case 1070 -> {
                PowerShots.scene(mc, ai, kyo);
                PowerShots.run(mc, sp -> sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.ROBE.get())));
            }
            case 1080 -> PowerShots.run(mc, sp -> TransformationApi.start(sp, Aizen.BANKAI));
            case 1110 -> shot(mc, "hogyoku");
            case 1340 -> shot(mc, "hogyoku1");
            case 1341 -> view(mc, CameraType.THIRD_PERSON_FRONT);
            case 1360 -> shot(mc, "hogyoku_front");
            case 1361 -> {
                view(mc, CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                PowerShots.scene(mc, ya, ryu, 0, 6);
            }
            case 1390 -> shot(mc, "hand_ryu");
            case 1391 -> PowerShots.run(mc, sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(kyo)));
            case 1420 -> shot(mc, "hand_kyo");
            case 1430 -> PowerShots.run(mc, sp -> {
                PlayerSoulApi.setAspect(sp, com.ssbleach.ichigo.Ichigo.ASPECT);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
            });
            case 1520 -> ClientQuiz.openAsauchi();
            case 1530 -> mc.screen.children().stream().filter(AbstractButton.class::isInstance).skip(3).findFirst().ifPresent(x -> ((AbstractButton) x).onPress());
            case 1540 -> shot(mc, "asauchi");
            case 1545 -> ((AbstractButton) mc.screen.children().stream().filter(Button.class::isInstance).findFirst().get()).onPress();
            case 1565 -> PowerShots.run(mc, sp -> say("choosing Yamamoto on the screen works", ya.equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp)));
            case 1570 -> PowerShots.run(mc, sp -> say("nothing is left behind", sp.serverLevel().getEntitiesOfClass(Conjured.class, sp.getBoundingBox().inflate(60)).isEmpty(), sp.serverLevel().getEntitiesOfClass(Conjured.class, sp.getBoundingBox().inflate(60)).stream().map(Conjured::kind).toList()));
            case 1572 -> PowerShots.run(mc, sp -> { // the other tours share this world
                sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                sp.server.overworld().setDayTime(1000);
            });
            case 1580 -> mc.stop();
            default -> { }
        }
    }

    private ElderShots() {
    }
}
