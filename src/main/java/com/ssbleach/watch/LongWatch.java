package com.ssbleach.watch;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Meridian;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Wakeful;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Long Watch: the way in, its archers, the light that searches the causeway, and the bell that calls everybody. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class LongWatch {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("long_watch"));
    public static final ResourceLocation BOW = SsBleach.id("sleepless"), LOOT = SsBleach.id("chests/watch");
    static final int RELIEF = 12000, RESTOCK = 60000, RESET = 3600, EVERY = 20;
    /** How many archers answer the bell, the first time, the second and the third. */
    static final int[] WAVES = {3, 4, 5};
    /** Posts below this belong to the bell. */
    private static final int CALLED = -10;
    private static final AABB WHOLE = new AABB(-60, 40, -60, 60, 170, 175);
    private static final int ROSE = 0xFFB0C4;

    private static int wave = -1, rest, away;
    private static Conjured spot, ray;

    private LongWatch() {
    }

    public static void register() {
        RegistrationResult r = MemoryApi.register(MemoryDefinition.builder(BOW).item(BOW).rarity("legendary").color(ROSE)
                .attribute(new ResourceLocation("generic.movement_speed"), 0.08, Operation.MULTIPLY_BASE, EquipmentSlot.MAINHAND).build());
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    // ---- the way in

    /** @return why they can't go yet, or null */
    public static String refuses(ServerPlayer sp) {
        if (sp.isCreative()) {
            return null;
        }
        return !Realms.done(sp, "seam") ? "talk.ssbleach.gatekeeper.far.seam" : !Realms.done(sp, "zero") ? "talk.ssbleach.gatekeeper.far.zero" : !PlayerSoulApi.rank(sp).atLeast(Rank.SUPREME) ? "talk.ssbleach.gatekeeper.far.rank" : null;
    }

    public static boolean enter(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null) {
            return false;
        }
        for (int x = -1; x <= 0; x++) {
            for (int z = 7; z <= 9; z++) {
                w.getChunk(x, z);
            }
        }
        Realms.move(sp, w, Watch.ARRIVAL, 180);
        Realms.mark(sp, "watch");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false, true));
        return true;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL && Watch.inside(at.getX(), at.getZ());
    }

    // ---- every tick

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.dimension() != LEVEL || w.players().isEmpty()) {
            return;
        }
        search(w);
        bell(w);
        if (w.getGameTime() % EVERY == 5) {
            look(w);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        wave = -1;
        spot = ray = null;
    }

    /** Where the light is on the causeway at this moment: slowly up and down it, and a little from side to side. */
    static Vec3 light(long time) {
        double t = time * 0.0052;
        return new Vec3(0.5 + 2.6 * Math.sin(t * 5.3), Watch.GROUND, 82 + 47 * Math.sin(t));
    }

    static final double LIT = 3.4;

    /** The searchlight. Whoever it catches in the open is shot at from the lamp, and every archer on the causeway knows where they are. */
    private static void search(ServerLevel w) {
        List<ServerPlayer> out = w.players().stream().filter(p -> !p.isSpectator() && Watch.onTheCauseway(p.position())).toList();
        if (out.isEmpty()) {
            if (spot != null) {
                spot.finish();
                ray.finish();
                spot = ray = null;
            }
            return;
        }
        Vec3 at = light(w.getGameTime()), lamp = new Vec3(0.5, Watch.GROUND + Watch.CROWN + 14, 25);
        if (spot == null || spot.isRemoved() || ray.isRemoved()) {
            spot = Conjured.make(w, Conjured.Kind.SPOT, at, 0, null, 1_000_000, (float) LIT, null).painted(ROSE, 0, 0);
            ray = Conjured.make(w, Conjured.Kind.BEAM, lamp, 0, null, 1_000_000, 0.5f, null).painted(ROSE, 0xFFF4F6, 10);
        }
        spot.setPos(at);
        Vec3 way = at.subtract(lamp);
        ray.point(way.normalize(), (float) way.length());
        if (w.getGameTime() % 10 != 0) {
            return;
        }
        for (ServerPlayer p : out) {
            if (p.isCreative() || p.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) > LIT) {
                continue;
            }
            Vec3 eye = p.getEyePosition();
            if (w.clip(new ClipContext(lamp, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) {
                continue; // something is in the way
            }
            p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            p.displayClientMessage(Component.translatable("dimension.ssbleach.long_watch.seen"), true);
            p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1, 1.6f);
            w.getEntitiesOfClass(Wakeful.class, p.getBoundingBox().inflate(52, 30, 52), x -> x.isAlive() && x.getTarget() == null).forEach(x -> x.setTarget(p));
            Vec3 from = lamp.add(0, 1, 0), to = p.getBoundingBox().getCenter().add(p.getDeltaMovement().multiply(8, 0, 8));
            Shaft.loose(w, null, from, to.subtract(from).normalize(), 3.4, 7, ROSE, false, x -> x instanceof ServerPlayer q && !q.isCreative());
        }
    }

    // ---- the bell

    static void ring(ServerPlayer sp, BlockPos pos) {
        ServerLevel w = sp.serverLevel();
        w.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 0.6f);
        if (w.dimension() != LEVEL || WatchState.of(w).open || wave >= 0 || w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        wave = 0;
        rest = 50;
        away = 0;
        near(w).forEach(p -> p.sendSystemMessage(Component.translatable("block.ssbleach.watch_bell.rung")));
        w.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 4, 0.7f);
    }

    private static List<ServerPlayer> near(ServerLevel w) {
        return w.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && Watch.inTheBelfry(p.position())).toList();
    }

    private static List<Wakeful> called(ServerLevel w) {
        return w.getEntitiesOfClass(Wakeful.class, WHOLE, m -> m.isAlive() && m.post() <= CALLED);
    }

    private static void bell(ServerLevel w) {
        if (wave < 0) {
            return;
        }
        List<ServerPlayer> here = near(w);
        away = here.isEmpty() ? away + 1 : 0;
        if (away > 200) { // they ran, or fell: it all has to be done again
            called(w).forEach(m -> m.discard());
            wave = -1;
            return;
        }
        if (rest > 0) {
            if (--rest == 0) {
                for (int i = 0; i < WAVES[wave]; i++) {
                    call(w, i, here);
                }
            }
            return;
        }
        if (w.getGameTime() % 10 == 0 && called(w).isEmpty()) {
            wave++;
            if (wave >= WAVES.length) {
                wave = -1;
                open(w);
            } else {
                rest = 60;
                here.forEach(p -> p.displayClientMessage(Component.translatable("block.ssbleach.watch_bell.next", WAVES.length - wave), true));
                w.playSound(null, Watch.BELL, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 0.6f + wave * 0.15f);
            }
        }
    }

    private static void call(ServerLevel w, int i, List<ServerPlayer> here) {
        for (int go = 0; go < 24; go++) {
            double a = (i * 137.5 + go * 41 + wave * 60) * Math.PI / 180, r = 5.2 + (go % 4);
            Vec3 at = new Vec3(0.5 + Math.cos(a) * r, Watch.GROUND + Watch.BELFRY, 0.5 + Math.sin(a) * r);
            Wakeful m = ModEntities.WAKEFUL.get().create(w);
            if (m == null) {
                return;
            }
            m.station(CALLED - wave, at, (float) Math.toDegrees(a) + 90);
            if (!w.noCollision(m)) {
                m.discard();
                continue;
            }
            m.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
            if (!here.isEmpty()) {
                m.setTarget(here.get(i % here.size()));
            }
            w.addFreshEntity(m);
            w.sendParticles(Spark.glow(ROSE, 2.4f), at.x, at.y + 1, at.z, 20, 0.3, 0.8, 0.3, 0.04);
            return;
        }
    }

    private static void open(ServerLevel w) {
        WatchState s = WatchState.of(w);
        s.open = true;
        s.quiet = 0;
        s.setDirty();
        for (BlockPos p : Watch.door()) {
            w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            w.sendParticles(Spark.glow(ROSE, 2), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.03);
        }
        w.playSound(null, Watch.BELL, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 2, 1.2f);
        w.players().forEach(p -> p.sendSystemMessage(Component.translatable("block.ssbleach.watch_bell.open")));
    }

    static void shut(ServerLevel w) {
        WatchState s = WatchState.of(w);
        s.open = s.beaten = false;
        s.quiet = 0;
        s.setDirty();
        for (BlockPos p : Watch.door()) {
            w.setBlock(p, ModBlocks.WATCH_SEAL.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    // ---- who's there

    static void look(ServerLevel w) {
        WatchState s = WatchState.of(w);
        long now = w.getGameTime();
        if (s.open && s.seen > 0 && now - s.seen > RESET) {
            shut(w);
        }
        s.seen = now;
        List<ServerPlayer> up = w.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && Watch.inTheCrown(p.position())).toList();
        List<Meridian> her = w.getEntitiesOfClass(Meridian.class, WHOLE, Meridian::isAlive);
        s.quiet = up.isEmpty() && her.isEmpty() ? s.quiet + EVERY : 0;
        if (s.open && s.quiet > RESET && w.players().stream().noneMatch(p -> p.getY() > Watch.GROUND + Watch.BELFRY - 2)) {
            shut(w);
        }
        if (s.open && !s.beaten && her.isEmpty() && w.getDifficulty() != Difficulty.PEACEFUL) {
            up.stream().filter(p -> !p.isCreative()).findFirst().ifPresent(p -> {
                Vec3 far = new Vec3(p.getX() - 0.5, 0, p.getZ() - 0.5);
                far = far.lengthSqr() < 1 ? new Vec3(0, 0, -1) : far.normalize();
                summon(w, new Vec3(0.5 - far.x * 7, Watch.GROUND + Watch.CROWN, 0.5 - far.z * 7), p);
            });
        }
        s.setDirty();
        muster(w, s, now);
        restock(w, s, now);
    }

    private static void muster(ServerLevel w, WatchState s, long now) {
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Map<Integer, Wakeful> here = new HashMap<>();
        for (Wakeful m : w.getEntitiesOfClass(Wakeful.class, WHOLE)) {
            if (m.post() >= 0 && here.putIfAbsent(m.post(), m) != null || m.post() <= CALLED && wave < 0) {
                m.discard();
            }
        }
        for (Watch.Post p : Watch.posts()) {
            String key = "post" + p.id();
            BlockPos at = BlockPos.containing(p.at());
            if (here.containsKey(p.id()) || !w.isPositionEntityTicking(at)) {
                continue;
            }
            Long fell = s.since.get(key);
            if (fell != null && (now - fell < RELIEF || w.hasNearbyAlivePlayer(p.at().x, p.at().y, p.at().z, 24))) {
                continue;
            }
            s.since.remove(key);
            Wakeful m = ModEntities.WAKEFUL.get().create(w);
            if (m != null) {
                m.station(p.id(), p.at(), p.yaw());
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
                w.addFreshEntity(m);
            }
        }
    }

    public static void fell(ServerLevel w, int post) {
        if (w.dimension() == LEVEL && post >= 0) {
            WatchState s = WatchState.of(w);
            s.since.put("post" + post, w.getGameTime());
            s.setDirty();
        }
    }

    public static void beaten(ServerLevel w) {
        if (w.dimension() == LEVEL) {
            WatchState s = WatchState.of(w);
            s.beaten = true;
            s.setDirty();
        }
    }

    private static void restock(ServerLevel w, WatchState s, long now) {
        for (BlockPos p : Watch.chests()) {
            if (!w.isPositionEntityTicking(p) || !(w.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c)) {
                continue;
            }
            String key = "chest" + p.asLong();
            if (c.saveWithoutMetadata().contains("LootTable") || !c.isEmpty()) {
                s.since.remove(key);
            } else if (!s.since.containsKey(key)) {
                s.since.put(key, now);
            } else if (now - s.since.get(key) > RESTOCK) {
                c.setLootTable(LOOT, w.random.nextLong());
                c.setChanged();
                s.since.remove(key);
            }
        }
    }

    /** The lens in the middle of the crown, or null anywhere else. */
    public static Vec3 lens(Level level) {
        return level.dimension() == LEVEL ? Watch.LENS : null;
    }

    /** True if she has gone over the edge of the crown somehow. */
    public static boolean strayed(Level level, Vec3 p) {
        return level.dimension() == LEVEL && !Watch.inTheCrown(p.add(0, 0.6, 0));
    }

    public static boolean summon(ServerLevel w, Vec3 at, ServerPlayer sp) {
        if (!w.getEntitiesOfClass(Meridian.class, sp.getBoundingBox().inflate(160), Meridian::isAlive).isEmpty()) {
            return false;
        }
        Meridian k = ModEntities.MERIDIAN.get().create(w);
        if (k == null) {
            return false;
        }
        k.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(at.x - sp.getX(), sp.getZ() - at.z)), 0);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.meridian.comes")));
        w.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3, 0.6f);
        return true;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("watch").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    if (sp.level().dimension() == LEVEL) {
                        Realms.goHome(sp);
                        return 1;
                    }
                    Realms.rememberHome(sp);
                    return enter(sp) ? 1 : 0;
                }))
                .then(Commands.literal("meridian").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    return summon(sp.serverLevel(), sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(12)), sp) ? 1 : 0;
                })));
    }
}
