package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.hueco.ModFeatures;
import com.ssbleach.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Pictures of the White Desert and what lives there. Left out of the finished jar. */
final class Desert {
    private static BlockPos home;
    private static Mob boss;

    static void tick(Minecraft mc, int t) {
        if (mc.screen != null && !(mc.screen instanceof com.ssbleach.client.QuizScreen) && t < 1055) {
            mc.setScreen(null);
        }
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.server.overworld().setDayTime(1000); // nothing about to kill him before he leaves
                sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                sp.removeAllEffects();
                if (sp.level().dimension() != HuecoMundo.LEVEL) {
                    HuecoMundo.cross(sp);
                }
                flat(sp, Integer.getInteger("ssbleach.at", 900));
                sp.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            });
            case 41 -> mc.options.renderDistance().set(8);
            case 400 -> ScreenShots.shot(mc, "d_arrive");
            case 401 -> {
                mc.setScreen(null);
                mc.options.hideGui = true;
                mc.options.fov().set(70);
                run(mc, sp -> {
                    home = sp.blockPosition();
                    look(sp, 0, 14, 0, 145, 4);
                });
            }
            case 560 -> ScreenShots.shot(mc, "d_wide");
            case 561 -> run(mc, sp -> look(sp, 0, 10, 0, 35, -14));
            case 640 -> ScreenShots.shot(mc, "d_wide2");
            case 641 -> run(mc, sp -> {
                put(sp, ModFeatures.TREE.get(), 7, 12);
                put(sp, ModFeatures.TREE.get(), -4, 14);
                put(sp, ModFeatures.TREE.get(), 2, 20);
                put(sp, ModFeatures.SPIRE.get(), 14, 26);
                look(sp, 0, 1, 0, -10, -12);
            });
            case 700 -> ScreenShots.shot(mc, "d_tree");
            case 701 -> run(mc, sp -> {
                BlockPos keep = home;
                for (int i = 0; i < 400; i++) {
                    int x = -20 - i % 20 * 3, z = -30 + i / 20 * 3;
                    if (put(sp, ModFeatures.RUIN.get(), x, z)) {
                        look(sp, x + 8, 4, z + 8, 135, 20);
                        break;
                    }
                }
                home = keep;
            });
            case 780 -> ScreenShots.shot(mc, "d_ruin");
            case 821 -> run(mc, sp -> {
                spawn(sp, ModEntities.LESSER_HOLLOW.get(), -1.3, 3.4, 160);
                spawn(sp, ModEntities.LESSER_HOLLOW.get(), 1.6, 4, 70);
                look(sp, 0, 0, 0, 0, 12);
            });
            case 840 -> ScreenShots.shot(mc, "d_lesser");
            case 841 -> run(mc, sp -> {
                clear(sp);
                spawn(sp, ModEntities.WINGED_HOLLOW.get(), -1.5, 5, 150);
                Mob w = spawn(sp, ModEntities.WINGED_HOLLOW.get(), 3, 7, 230);
                w.setNoGravity(true);
                w.setPos(w.getX(), w.getY() + 2.4, w.getZ());
            });
            case 862 -> ScreenShots.shot(mc, "d_winged");
            case 863 -> run(mc, sp -> {
                clear(sp);
                boss = spawn(sp, ModEntities.GRAND_FISHER.get(), 0, 9, 180);
                look(sp, 0, 1.2, 0, 0, 6);
            });
            case 890 -> ScreenShots.shot(mc, "d_fisher_buried");
            case 891 -> run(mc, sp -> {
                boss.setNoAi(false);
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9999, 4, false, false));
                boss.hurt(sp.damageSources().playerAttack(sp), 1);
            });
            case 903 -> ScreenShots.shot(mc, "d_fisher_rise");
            case 930 -> ScreenShots.shot(mc, "d_fisher_run");
            case 945 -> ScreenShots.shot(mc, "d_fisher_2");
            case 952 -> ScreenShots.shot(mc, "d_fisher_3");
            case 975 -> ScreenShots.shot(mc, "d_fisher_4");
            case 976 -> run(mc, sp -> {
                clear(sp);
                sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                look(sp, 0, 1, 0, -40, 0);
            });
            case 977 -> mc.options.hideGui = false;
            case 990 -> mc.options.keyUse.setDown(true);
            case 1028 -> ScreenShots.shot(mc, "d_key");
            case 1029 -> mc.options.keyUse.setDown(false);
            case 1030 -> run(mc, sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get())));
            case 1050 -> ScreenShots.shot(mc, "d_asauchi");
            default -> {
                if (t > 1055) {
                    real(mc, t);
                }
            }
        }
    }

    private static void say(String what, boolean ok, Object detail) {
        com.ssbleach.SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    /** What only a real, connected player can check. */
    private static void real(Minecraft mc, int t) {
        if (t > 1056 && t < 1190 && t % 5 == 0) { // Shadow Slave's own monsters roam this old test world: they'd kill him while he waits
            run(mc, sp -> sp.serverLevel().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(48)).forEach(Mob::discard));
        }
        switch (t) {
            case 1056 -> run(mc, sp -> {
                sp.removeAllEffects();
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                PlayerSoulApi.setRank(sp, Rank.AWAKENED);
                PlayerSoulApi.setAspect(sp, null);
                sp.server.getCommands().performPrefixedCommand(sp.server.createCommandSourceStack(), "ssbleach quiz reset @p");
                sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "ssbleach quiz reset @s");
                boolean home = HuecoMundo.cross(sp);
                say("home", home && sp.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, sp.position());
                say("rank kept on the way home", PlayerSoulApi.rank(sp) == Rank.AWAKENED, PlayerSoulApi.rank(sp));
                sp.getInventory().clearContent();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                sp.getCooldowns().removeCooldown(ModItems.GARGANTA_KEY.get());
            });
            case 1120 -> {
                mc.setScreen(null);
                mc.options.keyUse.setDown(true);
            }
            case 1190 -> {
                mc.options.keyUse.setDown(false);
                run(mc, sp -> {
                    say("the key opens the way", sp.level().dimension() == HuecoMundo.LEVEL, sp.level().dimension().location() + " " + sp.position());
                    say("it lands on sand", sp.level().getBlockState(sp.getOnPos()).is(com.ssbleach.hueco.ModBlocks.PALE_SAND.get()), sp.level().getBlockState(sp.getOnPos()));
                    say("rank kept", PlayerSoulApi.rank(sp) == Rank.AWAKENED, PlayerSoulApi.rank(sp));
                });
            }
            case 1330 -> {
                say("the quiz opens on its own", mc.screen instanceof com.ssbleach.client.QuizScreen, mc.screen);
                ScreenShots.shot(mc, "d_quiz");
                for (int i = 0; i < 6 && mc.screen != null; i++) {
                    ((net.minecraft.client.gui.components.AbstractButton) mc.screen.children().get(i % 2)).onPress();
                }
            }
            case 1350 -> run(mc, sp -> {
                say("answering gives the blade", com.ssbleach.zanpakuto.ZanpakutoEvents.carries(sp), sp.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
                java.util.List<net.minecraft.world.entity.Entity> old = new java.util.ArrayList<>();
                sp.serverLevel().getAllEntities().forEach(old::add);
                old.stream().filter(com.ssbleach.hollow.Hollow.class::isInstance).forEach(net.minecraft.world.entity.Entity::discard);
                sp.getInventory().clearContent();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
                sp.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(true, sp.server);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9999, 4, false, false));
            });
            case 1370 -> com.ssbleach.client.ClientQuiz.openAsauchi();
            case 1385 -> {
                ScreenShots.shot(mc, "d_ask");
                mc.screen.children().stream().filter(net.minecraft.client.gui.components.AbstractButton.class::isInstance).findFirst().ifPresent(b -> ((net.minecraft.client.gui.components.AbstractButton) b).onPress());
            }
            case 1388 -> mc.screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).findFirst().ifPresent(b -> ((net.minecraft.client.gui.components.Button) b).onPress());
            case 1400 -> run(mc, sp -> say("the Asauchi gives the Aspect", com.ssbleach.ichigo.Ichigo.ASPECT.equals(PlayerSoulApi.aspect(sp)) && !sp.getMainHandItem().is(ModItems.ASAUCHI.get()), PlayerSoulApi.aspect(sp)));
            case 2500 -> {
                run(mc, sp -> {
                    var wild = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, sp.getBoundingBox().inflate(130));
                    say("Hollows come by themselves", !wild.isEmpty(), wild.size() + " within 130 blocks, " + wild.stream().filter(h -> h.distanceTo(sp) < 48).count() + " within 48");
                });
                ScreenShots.shot(mc, "d_wild");
            }
            case 2510 -> mc.stop();
            default -> { }
        }
    }

    /** Somewhere new and level, so the pictures show the land as it's made now. */
    private static void flat(ServerPlayer sp, int near) {
        ServerLevel w = sp.serverLevel();
        double best = 99;
        BlockPos at = BlockPos.ZERO;
        for (int x = 0; x < 12; x++) {
            for (int z = 0; z < 12; z++) {
                int X = near + x * 16, Z = near + z * 16;
                double low = 999, high = 0;
                for (int i = 0; i < 9; i++) {
                    int y = w.getChunkSource().getGenerator().getBaseHeight(X + i % 3 * 9 - 9, Z + i / 3 * 10, Heightmap.Types.WORLD_SURFACE_WG, w, w.getChunkSource().randomState());
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
                if (high - low < best) {
                    best = high - low;
                    at = new BlockPos(X, 0, Z);
                }
            }
        }
        w.getChunk(at);
        sp.teleportTo(w, at.getX() + 0.5, ground(w, at.getX(), at.getZ()), at.getZ() + 0.5, 0, 0);
    }

    private static void run(Minecraft mc, java.util.function.Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> what.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static double ground(ServerLevel w, double x, double z) {
        return w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
    }

    private static void look(ServerPlayer sp, double x, double up, double z, float yaw, float pitch) {
        sp.getAbilities().flying = sp.isCreative();
        sp.onUpdateAbilities();
        double X = home.getX() + x + 0.5, Z = home.getZ() + z + 0.5;
        sp.teleportTo(sp.serverLevel(), X, ground(sp.serverLevel(), X, Z) + up, Z, yaw, pitch);
    }

    private static boolean put(ServerPlayer sp, Feature<?> f, int x, int z) {
        ServerLevel w = sp.serverLevel();
        BlockPos at = new BlockPos(home.getX() + x, (int) ground(w, home.getX() + x, home.getZ() + z), home.getZ() + z);
        @SuppressWarnings("unchecked") Feature<NoneFeatureConfiguration> plain = (Feature<NoneFeatureConfiguration>) f;
        return plain.place(NoneFeatureConfiguration.INSTANCE, w, w.getChunkSource().getGenerator(), w.random, at);
    }

    private static Mob spawn(ServerPlayer sp, EntityType<? extends Mob> type, double x, double z, float yaw) {
        ServerLevel w = sp.serverLevel();
        Mob m = type.create(w);
        double X = home.getX() + x + 0.5, Z = home.getZ() + z + 0.5;
        m.moveTo(X, ground(w, X, Z), Z, yaw, 0);
        m.yBodyRot = m.yHeadRot = yaw;
        m.setNoAi(true);
        w.addFreshEntity(m);
        return m;
    }

    private static void clear(ServerPlayer sp) {
        sp.serverLevel().getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(80), e -> e != sp).forEach(LivingEntity::discard);
    }
}
