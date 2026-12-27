package com.ssbleach.dev;

import com.ssbleach.SsBleach;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.hueco.HuecoMundo;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Counts what turns up around a player who only stands there. Left out of the jar. */
final class SpawnShots {
    static void tick(Minecraft mc, int t) {
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        if (t == 2) {
            mc.options.renderDistance().set(8);
        }
        go(mc, t, 20, HuecoMundo.LEVEL);
        go(mc, t, 2020, MenosForest.LEVEL);
        if (t == 4020) {
            mc.stop();
        }
    }

    private static void go(Minecraft mc, int t, int from, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> where) {
        if (t == from) {
            run(mc, sp -> {
                sp.setGameMode(GameType.CREATIVE);
                sp.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, sp.server);
                ServerLevel w = sp.server.getLevel(where);
                BlockPos p = new BlockPos(2400, 0, 2400);
                w.getChunk(p);
                int y = where == HuecoMundo.LEVEL ? w.getHeight(Heightmap.Types.MOTION_BLOCKING, 2400, 2400) : 20;
                for (int h = 10; where != HuecoMundo.LEVEL && h < 100; h++) {
                    if (w.getBlockState(p.atY(h)).blocksMotion() && w.isEmptyBlock(p.atY(h + 1)) && w.isEmptyBlock(p.atY(h + 2))) {
                        y = h + 1;
                        break;
                    }
                }
                sp.teleportTo(w, 2400.5, y, 2400.5, 0, 0);
                w.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Monster.class), e -> true).forEach(e -> e.discard());
            });
        }
        if (t > from + 300 && t < from + 1980 && (t - from) % 240 == 60) {
            run(mc, sp -> {
                TreeMap<String, Integer> n = new TreeMap<>();
                int[] near = {0};
                sp.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), e -> true).forEach(e -> {
                    n.merge(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getPath(), 1, Integer::sum);
                    near[0] += e.distanceTo(sp) < 64 ? 1 : 0;
                });
                SsBleach.LOG.info("[real] {} after {}: {} within 64: {}", where.location().getPath(), (t - from) / 20, n, near[0]);
            });
        }
    }

    private static void run(Minecraft mc, java.util.function.Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }
}
