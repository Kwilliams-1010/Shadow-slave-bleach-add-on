package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.aspect.Abilities;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Byakuya;
import com.ssbleach.captain.Hitsugaya;
import com.ssbleach.client.ClientQuiz;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Pictures of every power. Left out of the jar. */
final class PowerShots {
    private static final int X = 900, Z = 900;

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> what.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void scene(Minecraft mc, ResourceLocation aspect, Item sword, double... foes) {
        run(mc, sp -> {
            Ongoing.stop(sp, null);
            TransformationApi.end(sp, "shots");
            sp.removeAllEffects();
            sp.setHealth(sp.getMaxHealth());
            sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(90), e -> e != sp).forEach(net.minecraft.world.entity.Entity::discard);
            PlayerSoulApi.setAspect(sp, aspect);
            for (int i = 0; i < 5; i++) {
                PlayerSoulApi.setSlotCooldown(sp, i, 0);
            }
            Abilities.refill(sp);
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sword));
            sp.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CAPTAINS_HAORI.get()));
            sp.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
            sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
            sp.serverLevel().getChunk(X >> 4, Z >> 4);
            PlayerSoulApi.setCooldown(sp, new ResourceLocation("shadowslave", "addon_form"), 0);
            int y = sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z);
            sp.teleportTo(sp.serverLevel(), X + 0.5, y, Z + 0.5, 0, 6);
            for (int i = 0; i + 1 < foes.length; i += 2) {
                Mob m = EntityType.HUSK.create(sp.serverLevel());
                m.setNoAi(true);
                m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
                m.setHealth(1000);
                m.moveTo(X + foes[i] + 0.5, y, Z + foes[i + 1] + 0.5, 180, 0);
                m.setYHeadRot(180);
                m.yBodyRot = 180;
                sp.serverLevel().addFreshEntity(m);
            }
        });
    }

    private static void use(Minecraft mc, int slot) {
        run(mc, sp -> Abilities.tryUse(sp, slot));
    }

    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "p_" + n);
    }

    static void tick(Minecraft mc, int t) {
        if (mc.player != null && mc.player.isDeadOrDying() && t < 40) {
            mc.player.respawn();
        }
        if (mc.screen != null && t < 1500) {
            mc.setScreen(null);
        }
        ResourceLocation by = Byakuya.ASPECT, hi = Hitsugaya.ASPECT;
        Item sen = ModItems.SENBONZAKURA.get(), hyo = ModItems.HYORINMARU.get();
        switch (t) {
            case 40 -> run(mc, sp -> {
                if (sp.level().dimension() != Level.OVERWORLD) {
                    com.ssbleach.realm.Realms.goHome(sp);
                }
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                sp.server.overworld().setDayTime(1200);
                sp.serverLevel().setWeatherParameters(99999, 0, false, false);
                sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            });
            case 60 -> {
                mc.options.renderDistance().set(8);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                scene(mc, by, sen, 0, 9, 2, 10);
            }
            case 260 -> use(mc, 0);
            case 285 -> shot(mc, "scatter");
            case 330 -> scene(mc, by, sen, 0, 4);
            case 340 -> use(mc, 2);
            case 352 -> shot(mc, "guard");
            case 370 -> scene(mc, by, sen, 0, 12);
            case 380 -> use(mc, 3);
            case 405 -> shot(mc, "sokatsui");
            case 420 -> scene(mc, by, sen, 0, 9);
            case 430 -> use(mc, 4);
            case 470 -> shot(mc, "senkei");
            case 600 -> {
                scene(mc, by, sen, 3, 4);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 610 -> run(mc, sp -> TransformationApi.start(sp, Byakuya.BANKAI));
            case 640 -> shot(mc, "kageyoshi");
            case 700 -> {
                scene(mc, hi, hyo, 0, 14, 3, 12);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 710 -> use(mc, 0);
            case 739 -> run(mc, sp -> sp.setYRot(-28));
            case 741 -> shot(mc, "dragon");
            case 746 -> shot(mc, "dragon1");
            case 752 -> shot(mc, "dragon2");
            case 770 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 790 -> scene(mc, hi, hyo, 0, 6);
            case 800 -> use(mc, 2);
            case 815 -> shot(mc, "wall");
            case 830 -> {
                scene(mc, hi, hyo, 0, 5, -3, 4);
                run(mc, sp -> sp.setXRot(24));
            }
            case 840 -> use(mc, 3);
            case 870 -> shot(mc, "ground");
            case 900 -> scene(mc, hi, hyo, 0, 5, 3, 6);
            case 910 -> use(mc, 4);
            case 995 -> shot(mc, "snow");
            case 1010 -> scene(mc, hi, hyo);
            case 1020 -> run(mc, sp -> TransformationApi.start(sp, Hitsugaya.BANKAI));
            case 1070 -> run(mc, sp -> {
                long n = sp.serverLevel().getEntitiesOfClass(com.ssbleach.fx.Conjured.class, sp.getBoundingBox().inflate(3), e -> e.kind() == com.ssbleach.fx.Conjured.Kind.WINGS).size();
                SsBleach.LOG.info("[real] {} the wings are there and follow - {}", n == 1 ? "PASS" : "FAIL", n);
            });
            case 1075 -> shot(mc, "wings_back");
            case 1076 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 1090 -> shot(mc, "wings_front");
            case 1100 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                scene(mc, Ichigo.ASPECT, ModItems.ZANGETSU.get(), 0, 14);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 1110 -> use(mc, 0);
            case 1134 -> shot(mc, "getsuga0");
            case 1137 -> shot(mc, "getsuga");
            case 1140 -> shot(mc, "getsuga2");
            case 1141 -> run(mc, sp -> {
                PlayerSoulApi.setSlotCooldown(sp, 0, 0);
                com.shadowslavemod.api.transform.TransformationApi.start(sp, Ichigo.BANKAI);
                Abilities.refill(sp);
            });
            case 1144 -> use(mc, 0);
            case 1176 -> shot(mc, "getsuga_black");
            case 1190 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                scene(mc, by, sen, 0, 8);
            }
            case 1220 -> shot(mc, "hand_sen");
            case 1225 -> run(mc, sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(hyo)));
            case 1245 -> shot(mc, "hand_hyo");
            case 1250 -> run(mc, sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get())));
            case 1520 -> ClientQuiz.openAsauchi();
            case 1530 -> mc.screen.children().stream().filter(net.minecraft.client.gui.components.AbstractButton.class::isInstance).skip(1).findFirst().ifPresent(x -> ((net.minecraft.client.gui.components.AbstractButton) x).onPress());
            case 1540 -> shot(mc, "asauchi");
            case 1541 -> run(mc, sp -> PlayerSoulApi.setAspect(sp, null));
            case 1545 -> ((net.minecraft.client.gui.components.AbstractButton) mc.screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).findFirst().get()).onPress();
            case 1565 -> run(mc, sp -> SsBleach.LOG.info("[real] {} choosing Byakuya on the screen works - {}", by.equals(PlayerSoulApi.aspect(sp)) ? "PASS" : "FAIL", PlayerSoulApi.aspect(sp)));
            case 1580 -> mc.stop();
            default -> { }
        }
    }

    private PowerShots() {
    }
}
