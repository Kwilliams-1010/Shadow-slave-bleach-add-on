package com.ssbleach.dev;

import com.ssbleach.SsBleach;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.plummet.ShaftShape;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Pictures of what was put right. Left out of the jar. */
final class WideShots {
    private static final int Y = 200;
    private static long since;
    private static int frames;

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }

    private static void line(ServerPlayer sp, List<EntityType<? extends Mob>> who, double gap) {
        ServerLevel w = sp.server.getLevel(Level.OVERWORLD);
        for (BlockPos p : BlockPos.betweenClosed(-14, Y - 1, -14, 14, Y + 12, 8)) {
            w.setBlock(p, (p.getY() == Y - 1 || p.getZ() == 8 ? Blocks.GRAY_CONCRETE : Blocks.AIR).defaultBlockState(), 2);
        }
        w.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(80)).forEach(e -> e.discard());
        for (int i = 0; i < who.size(); i++) {
            Mob m = who.get(i).create(w);
            m.moveTo((i - (who.size() - 1) / 2.0) * gap + 0.5, Y, 2, 205, 0);
            m.yBodyRot = m.yHeadRot = m.yBodyRotO = m.yHeadRotO = 205;
            m.setNoAi(true);
            m.setPersistenceRequired();
            w.addFreshEntity(m);
        }
    }

    private static void go(ServerPlayer sp, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> to, int x, int z, float yaw, float pitch, int up) {
        ServerLevel w = sp.server.getLevel(com.ssbleach.hueco.HuecoMundo.LEVEL);
        var at = w.findClosestBiome3d(b -> b.is(to), new BlockPos(x, 80, z), 6000, 32, 200);
        SsBleach.LOG.info("[real] {} at {}", to.location(), at == null ? null : at.getFirst());
        if (at == null) {
            return;
        }
        BlockPos p = at.getFirst().offset(x > 0 ? 40 : -40, 0, z > 0 ? 40 : -40);
        w.getChunk(p);
        int y = w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());
        sp.teleportTo(w, p.getX() + 0.5, y + up, p.getZ() + 0.5, yaw, pitch);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
    }

    static void tick(Minecraft mc, int t) {
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        mc.options.hideGui = true;
        if (Boolean.getBoolean("ssbleach.lord")) {
            lord(mc, t);
            return;
        }
        if (Boolean.getBoolean("ssbleach.wide2")) {
            close(mc, t);
            return;
        }
        switch (t) {
            case 5 -> run(mc, sp -> {
                mc.execute(() -> mc.options.renderDistance().set(8));
                sp.setGameMode(GameType.CREATIVE);
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.server.getLevel(Level.OVERWORLD).setDayTime(5000);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.server.getLevel(Level.OVERWORLD), 0.5, Y, -4.6, 0, 2);
                line(sp, List.of(ModEntities.PROWLER.get(), ModEntities.CRUSHER.get(), ModEntities.COILER.get(), ModEntities.SKITTER.get()), 3.2);
            });
            case 130 -> ScreenShots.shot(mc, "w_new");
            case 131 -> run(mc, sp -> {
                sp.teleportTo(sp.server.getLevel(Level.OVERWORLD), 0.5, Y, -3.4, 0, 0);
                line(sp, List.of(ModEntities.VASTO_LORDE.get(), ModEntities.LESSER_HOLLOW.get(), ModEntities.LESSER_HOLLOW.get(), ModEntities.WINGED_HOLLOW.get(), ModEntities.WINGED_HOLLOW.get()), 2.4);
            });
            case 200 -> ScreenShots.shot(mc, "w_lord");
            case 201 -> run(mc, sp -> go(sp, com.ssbleach.wide.WideFeatures.VALLEY, 9000, 9000, 40, 8, 3));
            case 800 -> ScreenShots.shot(mc, "w_valley");
            case 801 -> run(mc, sp -> sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY() + 24, sp.getZ(), 200, 28));
            case 900 -> ScreenShots.shot(mc, "w_valley_up");
            case 901 -> run(mc, sp -> go(sp, com.ssbleach.wide.WideFeatures.WOOD, -9000, 9000, 40, 0, 2));
            case 1500 -> ScreenShots.shot(mc, "w_wood");
            case 1501 -> run(mc, sp -> {
                ServerLevel w = sp.serverLevel();
                BlockPos hole = null;
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int x = -96; x < 96 && hole == null; x += 2) {
                    for (int z = -96; z < 96 && hole == null; z += 2) {
                        if (!w.hasChunk(sp.getBlockX() + x >> 4, sp.getBlockZ() + z >> 4)) {
                            continue;
                        }
                        for (int y = 40; y < 130; y++) {
                            if (w.getBlockState(p.set(sp.getBlockX() + x, y, sp.getBlockZ() + z)).is(com.ssbleach.hueco.ModBlocks.HOLLOW_WAY.get())) {
                                hole = p.immutable();
                                break;
                            }
                        }
                    }
                }
                SsBleach.LOG.info("[real] hollow way at {}", hole);
                if (hole != null) {
                    sp.teleportTo(w, hole.getX() - 9, hole.getY() + 13, hole.getZ() - 9, -45, 42);
                } else {
                    sp.teleportTo(w, sp.getX(), sp.getY() + 34, sp.getZ(), 200, 25);
                }
            });
            case 1640 -> ScreenShots.shot(mc, "w_hole");
            case 1650 -> run(mc, sp -> {
                ServerLevel w = sp.server.getLevel(com.ssbleach.hueco.HuecoMundo.LEVEL);
                java.util.TreeMap<String, Integer> n = new java.util.TreeMap<>();
                for (int x = -6000; x <= 6000; x += 200) {
                    for (int z = -6000; z <= 6000; z += 200) {
                        n.merge(w.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x >> 2, 20, z >> 2, w.getChunkSource().randomState().sampler()).unwrapKey().get().location().getPath(), 1, Integer::sum);
                    }
                }
                SsBleach.LOG.info("[real] lands {}", n);
            });
            case 1680 -> mc.stop();
            default -> {
            }
        }
    }

    private static void stage(Minecraft mc, int t, int at, String name, double back, List<EntityType<? extends Mob>> who, double gap) {
        if (t == at) {
            run(mc, sp -> {
                sp.setGameMode(GameType.CREATIVE);
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.server.getLevel(Level.OVERWORLD).setDayTime(5000);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.server.getLevel(Level.OVERWORLD), 0.5, Y, back, 0, 0);
                line(sp, who, gap);
            });
        } else if (t == at + 330) {
            ScreenShots.shot(mc, name);
        }
    }

    private static void wear(Minecraft mc, com.ssbleach.squad.Squad q, int out) {
        run(mc, sp -> {
            sp.serverLevel().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(80)).forEach(e -> e.discard());
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
            sp.teleportTo(sp.serverLevel(), 0.5, Y, 1, 180, 0);
            var s = com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.MOON, com.ssbleach.zanpakuto.Style.ECHO, 0);
            if (out > 0) {
                PlayerSoulHelp.awake(sp, out);
            }
            s.getTag().putInt("released", out);
            sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, com.ssbleach.item.Shihakusho.of(new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.CAPTAINS_HAORI.get()), q));
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.HAKAMA.get()));
        });
    }

    private static final class PlayerSoulHelp {
        static void awake(ServerPlayer sp, int out) {
            var t = com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, SsBleach.ID);
            long now = sp.server.overworld().getGameTime() + 100000;
            for (String k : new String[] {"own_shikai_until", out > 1 ? "own_bankai_until" : "x"}) {
                t.putLong(k, now);
            }
        }
    }

    /** The Vasto Lorde from every side, walking, and in the middle of everything it does. */
    private static void lord(Minecraft mc, int t) {
        if (t == 3) {
            mc.options.renderDistance().set(4);
        }
        mc.options.fov().set(38);
        stage(mc, t, 5, "l_stand", -2.6, List.of(ModEntities.VASTO_LORDE.get()), 1);
        if (t == 780) {
            mc.stop();
        }
        if (t < 340 || mc.level == null) {
            return;
        }
        for (var e : mc.level.entitiesForRendering()) {
            if (!(e instanceof com.ssbleach.hollow.VastoLorde v)) {
                continue;
            }
            int k = (t - 340) / 60, n = (t - 340) % 60;
            float yaw = new float[] {180, 270, 0, 205, 205, 235, 205}[Math.min(k, 6)];
            v.yBodyRot = v.yBodyRotO = v.yHeadRot = v.yHeadRotO = yaw;
            if (k < 3) {
                v.walkAnimation.update(0.9f, 0.4f);
            } else {
                v.walkAnimation.setSpeed(0);
            }
            if (n == 5) {
                com.ssbleach.hollow.VastoLorde.Move m = k < 3 ? null : com.ssbleach.hollow.VastoLorde.Move.values()[new int[] {1, 1, 4, 5}[Math.min(k - 3, 3)]];
                try {
                    var go = com.ssbleach.hollow.Fighter.class.getDeclaredMethod("go", Enum.class);
                    go.setAccessible(true);
                    if (m != null) {
                        go.invoke(v, m);
                    }
                } catch (ReflectiveOperationException x) {
                    throw new IllegalStateException(x);
                }
            }
            if (k < 7 && n == new int[] {30, 30, 30, 12, 27, 17, 30}[k]) {
                ScreenShots.shot(mc, "l_" + new String[] {"front", "side", "back", "cut", "cut3", "cero", "rain"}[k]);
            }
        }
    }

    private static void close(Minecraft mc, int t) {
        if (t == 3) {
            mc.options.renderDistance().set(4);
        }
        stage(mc, t, 5, "w_a", -1.2, List.of(ModEntities.PROWLER.get(), ModEntities.CRUSHER.get()), 3.4);
        stage(mc, t, 340, "w_b", -1.0, List.of(ModEntities.COILER.get(), ModEntities.SKITTER.get()), 3.0);
        stage(mc, t, 675, "w_c", -1.6, List.of(ModEntities.LESSER_HOLLOW.get(), ModEntities.WINGED_HOLLOW.get(), ModEntities.LESSER_HOLLOW.get()), 2.6);
        stage(mc, t, 1010, "w_d", -0.4, List.of(ModEntities.VASTO_LORDE.get()), 1);
        com.ssbleach.squad.Squad[] q = com.ssbleach.squad.Squad.values();
        for (int i = 0; i < 6; i++) {
            int at = 1350 + i * 70;
            if (t == at) {
                wear(mc, q[i], 1);
                mc.options.setCameraType(i % 2 == 0 ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            } else if (t == at + 68) {
                ScreenShots.shot(mc, "w_coat_" + i);
            }
        }
        if (t == 1775) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (t > 1775) {
            mc.options.hideGui = false;
        }
        if (t == 1800) {
            ScreenShots.shot(mc, "w_eye_0");
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        if (t == 1803) {
            ScreenShots.shot(mc, "w_eye_1");
        }
        if (t == 1830) {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        if (t == 1833) {
            ScreenShots.shot(mc, "w_eye_2");
        }
        if (t == 1845) {
            mc.stop();
        }
    }
}
