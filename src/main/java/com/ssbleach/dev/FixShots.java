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
final class FixShots {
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

    static void tick(Minecraft mc, int t) {
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        mc.options.hideGui = true;
        frames++;
        switch (t) {
            case 5 -> run(mc, sp -> {
                sp.setGameMode(GameType.CREATIVE);
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.server.getLevel(Level.OVERWORLD).setDayTime(5000);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.server.getLevel(Level.OVERWORLD), 0.5, Y, -4.2, 0, -2);
                line(sp, List.of(ModEntities.WAKEFUL.get(), ModEntities.COUNTSWORN.get(), ModEntities.TETHERED.get()), 2.8);
            });
            case 160 -> ScreenShots.shot(mc, "x_hold_a");
            case 161 -> run(mc, sp -> {
                sp.teleportTo(sp.server.getLevel(Level.OVERWORLD), 0.5, Y, -6.5, 0, -8);
                line(sp, List.of(ModEntities.KAZOE.get(), ModEntities.MERIDIAN.get()), 6);
            });
            case 260 -> ScreenShots.shot(mc, "x_hold_b");
            case 261 -> run(mc, sp -> {
                ServerLevel w = sp.server.getLevel(Plummet.LEVEL);
                Vec3 at = ShaftShape.arrival();
                sp.teleportTo(w, at.x, at.y + 0.6, at.z, ShaftShape.arrivalYaw() + 35, 12);
            });
            case 520 -> ScreenShots.shot(mc, "x_rail_a");
            case 521 -> run(mc, sp -> sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY(), sp.getZ(), ShaftShape.arrivalYaw() + 180, 10));
            case 560 -> ScreenShots.shot(mc, "x_rail_b");
            case 561 -> run(mc, sp -> {
                mc.execute(() -> mc.options.renderDistance().set(8));
                sp.teleportTo(sp.server.getLevel(MenosForest.LEVEL), 2400.5, 34, 2400.5, 30, 5);
            });
            case 1160 -> ScreenShots.shot(mc, "x_forest");
            case 1200, 1201 -> {
            }
            case 1300 -> mc.stop();
            default -> {
            }
        }
        if (t > 1000 && t % 60 == 0) {
            SsBleach.LOG.info("[real] forest: {} fps, {}", mc.getFps(), mc.levelRenderer.getChunkStatistics());
        }
    }
}
