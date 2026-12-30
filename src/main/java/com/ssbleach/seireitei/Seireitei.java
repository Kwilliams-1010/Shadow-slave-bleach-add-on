package com.ssbleach.seireitei;

import com.ssbleach.SsBleach;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The town: how you get there, who is in it, and what you can't do to it. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Seireitei {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("seireitei"));

    private Seireitei() {
    }

    public static String refuses(ServerPlayer sp) {
        ResourceKey<Level> d = sp.level().dimension();
        return d == LEVEL || d == Level.OVERWORLD || d == HuecoMundo.LEVEL || d == com.ssbleach.watch.LongWatch.LEVEL || d == com.ssbleach.plummet.Plummet.LEVEL || d == com.ssbleach.palace.Palace.LEVEL ? d == LEVEL ? null : com.ssbleach.realm.Ladder.shut(sp, LEVEL) : "item.ssbleach.hell_butterfly.not_here";
    }

    /** Follows the butterfly to the town, or home from it. */
    public static boolean cross(ServerPlayer sp) {
        ServerLevel town = sp.server.getLevel(LEVEL);
        if (town == null || refuses(sp) != null) {
            return false;
        }
        if (sp.level().dimension() == LEVEL) {
            Realms.goHome(sp);
            return true;
        }
        Realms.rememberHome(sp);
        for (int x = -1; x <= 1; x++) {
            for (int z = 2; z <= 4; z++) {
                town.getChunk(x, z);
            }
        }
        Realms.move(sp, town, Town.ARRIVAL, 180);
        Realms.mark(sp, "seireitei");
        return true;
    }

    /** The town's walls and everything in them, up to the sky, and the Court of Zero. */
    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL && Town.inside(at.getX(), at.getZ(), 4) || com.ssbleach.court.CourtOfZero.guarded(level, at) || com.ssbleach.watch.LongWatch.guarded(level, at) || level.dimension() == com.ssbleach.seam.Seam.LEVEL || com.ssbleach.plummet.Plummet.guarded(level, at) || com.ssbleach.palace.Palace.guarded(level, at) || com.ssbleach.kin.Inside.guarded(level, at) || com.ssbleach.nine.Hall.guarded(level, at) || com.ssbleach.nine.Room.guarded(level, at);
    }

    private static boolean mayBuild(Entity e) {
        return e instanceof Player p && p.isCreative();
    }

    // ---- who is home

    /** Puts anyone missing back at their place, and sends away doubles. */
    static void callTheRoll(ServerLevel town) {
        Map<String, Mob> here = new HashMap<>();
        for (Mob m : town.getEntitiesOfClass(Mob.class, new AABB(-Town.R, 40, -Town.R, Town.R, 140, Town.R), e -> e instanceof Townsfolk || e instanceof StrawDummy)) {
            String post = m instanceof Townsfolk t ? t.post() : ((StrawDummy) m).post();
            if (!post.isEmpty() && here.putIfAbsent(post, m) != null) {
                m.discard();
            }
        }
        for (Town.Post p : Town.posts()) {
            BlockPos at = BlockPos.containing(p.at());
            if (here.containsKey(p.id()) || !town.isPositionEntityTicking(at)) {
                continue;
            }
            if (p.role() == Role.DUMMY) {
                StrawDummy d = ModEntities.STRAW_DUMMY.get().create(town);
                if (d != null) {
                    d.settle(p);
                    town.addFreshEntity(d);
                }
            } else {
                Townsfolk t = ModEntities.TOWNSFOLK.get().create(town);
                if (t != null) {
                    t.settle(p);
                    town.addFreshEntity(t);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel sl && sl.dimension() == LEVEL && sl.getGameTime() % 40 == 7 && !sl.players().isEmpty()) {
            callTheRoll(sl);
        }
    }

    /** Towns from before version 0.8.0 still have wooden doors in the round gate. */
    static void openGate(ServerLevel town) {
        if (town.dimension() == LEVEL) {
            for (BlockPos p : BlockPos.betweenClosed(40, Town.GROUND, -48, 52, Town.GROUND + 12, -48)) {
                net.minecraft.world.level.block.state.BlockState s = Town.at(p.getX(), p.getY(), p.getZ());
                if (s != null && (s.is(com.ssbleach.hueco.ModBlocks.SEAM_CLOTH.get()) || s.is(com.ssbleach.hueco.ModBlocks.SEAM_STITCH.get())) && !town.getBlockState(p).is(s.getBlock())) {
                    town.setBlockAndUpdate(p, s);
                }
            }
        }
    }

    // ---- what nobody may do

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (guarded(e.getPlayer().level(), e.getPos()) && !mayBuild(e.getPlayer())) {
            e.setCanceled(true);
            tell(e.getPlayer());
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level l && guarded(l, e.getPos()) && !mayBuild(e.getEntity())) {
            e.setCanceled(true);
            if (e.getEntity() instanceof Player p) {
                tell(p);
            }
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent e) {
        if (e.getTarget() instanceof net.minecraft.world.phys.BlockHitResult hit && guarded(e.getLevel(), hit.getBlockPos()) && !mayBuild(e.getEntity())) {
            e.setCanceled(true);
            tell(e.getEntity());
        }
    }

    @SubscribeEvent
    public static void onTool(BlockEvent.BlockToolModificationEvent e) {
        if (e.getLevel() instanceof Level l && guarded(l, e.getPos()) && !(e.getPlayer() != null && mayBuild(e.getPlayer()))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        e.getAffectedBlocks().removeIf(p -> guarded(e.getLevel(), p));
    }

    @SubscribeEvent
    public static void onGrief(EntityMobGriefingEvent e) {
        if (guarded(e.getEntity().level(), e.getEntity().blockPosition())) {
            e.setResult(Event.Result.DENY);
        }
    }

    private static void tell(Player p) {
        if (!p.level().isClientSide) {
            p.displayClientMessage(Component.translatable("dimension.ssbleach.seireitei.guarded"), true);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp) {
            Patrol.killed(sp, e.getEntity());
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("seireitei").requires(s -> s.hasPermission(2)).executes(c -> com.ssbleach.realm.Ladder.anyway(c.getSource().getPlayerOrException(), Seireitei::cross) ? 1 : 0)));
    }
}
