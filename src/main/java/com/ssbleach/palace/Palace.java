package com.ssbleach.palace;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Murmur;
import com.ssbleach.hollow.Toi;
import com.ssbleach.palace.Skyhold.Isle;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Town;
import com.ssbleach.seireitei.Townsfolk;
import java.util.ArrayList;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Falling Palace: the way up, the five keepers, the great door, and who's waiting past it. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Palace {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("falling_palace"));
    public static final ResourceLocation MEMORY = SsBleach.id("kotae"), LOOT = SsBleach.id("chests/palace");
    /** Ticks: how long a fallen Murmur is gone, an emptied chest stays empty, and quiet before the king's room is itself again. */
    static final int RELIEF = 12000, RESTOCK = 60000, RESET = 3600, EVERY = 20;
    private static final int GOLD = 0xFFD678;
    private static final AABB WHOLE = new AABB(-130, 40, -182, 130, 210, 68);

    private Palace() {
    }

    public static void register() {
        RegistrationResult r = MemoryApi.register(MemoryDefinition.builder(MEMORY).item(MEMORY).rarity("legendary").color(GOLD)
                .attribute(new ResourceLocation("generic.attack_damage"), 5, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .attribute(new ResourceLocation("generic.max_health"), 4, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .attribute(new ResourceLocation("generic.movement_speed"), 0.08, Operation.MULTIPLY_BASE, EquipmentSlot.MAINHAND).build());
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    // ---- the way up and back

    /** @return why the line won't go up for them, or null */
    public static String refuses(ServerPlayer sp) {
        ResourceKey<Level> d = sp.level().dimension();
        if (d == LEVEL) {
            return null;
        }
        if (d != Plummet.LEVEL) {
            return "item.ssbleach.plumb_line.no_chains";
        }
        if (sp.isCreative()) {
            return null;
        }
        return !Realms.done(sp, "omoshi") ? "item.ssbleach.plumb_line.held" : !PlayerSoulApi.rank(sp).atLeast(Rank.SACRED) ? "item.ssbleach.plumb_line.sacred" : null;
    }

    public static boolean climb(ServerPlayer sp) {
        if (refuses(sp) != null) {
            return false;
        }
        if (sp.level().dimension() == LEVEL) {
            Realms.goHome(sp);
            return true;
        }
        return enter(sp);
    }

    public static boolean enter(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null) {
            return false;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                w.getChunk((BlockPos.containing(Skyhold.ARRIVAL).getX() >> 4) + x, (BlockPos.containing(Skyhold.ARRIVAL).getZ() >> 4) + z);
            }
        }
        Realms.move(sp, w, Skyhold.ARRIVAL, 180);
        Realms.mark(sp, "palace");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false, true));
        return true;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL && Skyhold.inside(at.getX(), at.getZ());
    }

    // ---- the great door

    static void knock(ServerPlayer sp, BlockPos pos) {
        if (sp.level().dimension() != LEVEL) {
            return;
        }
        boolean in = sp.getZ() > pos.getZ() + 0.5;
        int left = Trials.ALL.size() - Trials.passed(sp);
        if (in && left > 0 && !sp.isCreative()) {
            sp.displayClientMessage(Component.translatable("block.ssbleach.palace_seal.shut", left), true);
            sp.level().playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 2, 0.5f);
            return;
        }
        ServerLevel w = sp.serverLevel();
        w.sendParticles(Spark.glow(GOLD, 2), sp.getX(), sp.getY() + 1, sp.getZ(), 30, 0.4, 0.8, 0.4, 0.06);
        sp.teleportTo(w, 0.5, Skyhold.G, in ? 12.5 : 19.5, in ? 180 : 0, 0);
        w.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, 0.7f);
        if (in) {
            Realms.mark(sp, "vouched");
        }
    }

    // ---- who lives here

    public static List<Town.Post> people() {
        List<Town.Post> out = new ArrayList<>();
        Role[] roles = {Role.SPRINGS, Role.FEAST, Role.FORGE, Role.LOOM, Role.QUIET};
        Vec3[] off = {new Vec3(0, 0, -1), new Vec3(0, 0, 4), new Vec3(-11, 0, -1), new Vec3(-7, 0, 9), new Vec3(0, 0, -9)};
        for (Isle i : Isle.values()) {
            Vec3 at = i.middle().add(off[i.ordinal()]), door = new Vec3(0.5, 0, i == Isle.QUIET ? -90 : i.z);
            if (i == Isle.FEAST) {
                door = at.add(0, 0, 5);
            }
            out.add(new Town.Post("keeper_" + Trials.flag(i), roles[i.ordinal()], at, (float) Math.toDegrees(Math.atan2(at.x - door.x, door.z - at.z)), 0));
        }
        out.add(new Town.Post("eleventh", Role.ELEVENTH, new Vec3(0.5, Skyhold.G, -31.5), 0, 0));
        return out;
    }

    static void callTheRoll(ServerLevel w) {
        Map<String, Townsfolk> here = new HashMap<>();
        for (Townsfolk t : w.getEntitiesOfClass(Townsfolk.class, WHOLE)) {
            if (!t.post().isEmpty() && here.putIfAbsent(t.post(), t) != null) {
                t.discard();
            }
        }
        for (Town.Post p : people()) {
            if (here.containsKey(p.id()) || !w.isPositionEntityTicking(BlockPos.containing(p.at()))) {
                continue;
            }
            Townsfolk t = ModEntities.TOWNSFOLK.get().create(w);
            if (t != null) {
                t.settle(p);
                w.addFreshEntity(t);
            }
        }
    }

    // ---- every tick

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.dimension() != LEVEL || w.players().isEmpty()) {
            return;
        }
        for (ServerPlayer p : List.copyOf(w.players())) {
            if (p.getY() < Skyhold.FALL && p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                caught(w, p);
            }
        }
        Trials.tick(w);
        if (w.getGameTime() % EVERY == 11) {
            look(w);
        }
    }

    /** Fall off, and the wind puts you back on whichever island you fell from. */
    private static void caught(ServerLevel w, ServerPlayer p) {
        Vec3 at = Skyhold.ARRIVAL;
        double best = Math.hypot(p.getX(), p.getZ() + 18) - 30;
        for (Isle i : Isle.values()) {
            double d = Math.hypot(p.getX() - i.x, p.getZ() - i.z);
            if (d < best) {
                best = d;
                Vec3 in = new Vec3(-i.x, 0, i == Isle.QUIET ? 1 : 0).normalize();
                at = i.middle().add(i == Isle.QUIET ? new Vec3(0, 0, 21) : in.scale(i == Isle.FEAST ? 20 : i == Isle.SPRINGS ? 7.5 : 16));
            }
        }
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        p.teleportTo(w, at.x, at.y + 0.1, at.z, p.getYRot(), 0);
        p.hurt(w.damageSources().fall(), Math.min(6, p.getHealth() - 1));
        p.displayClientMessage(Component.translatable("dimension.ssbleach.falling_palace.caught"), true);
        w.playSound(null, p.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 2, 0.6f);
    }

    static void look(ServerLevel w) {
        SkyState s = SkyState.of(w);
        long now = w.getGameTime();
        callTheRoll(w);
        List<ServerPlayer> in = w.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && Skyhold.withTheKing(p.position())).toList();
        List<Toi> it = w.getEntitiesOfClass(Toi.class, WHOLE, Toi::isAlive);
        s.quiet = s.beaten && in.isEmpty() ? s.quiet + EVERY : 0;
        if (s.quiet > RESET) {
            s.beaten = false;
            s.quiet = 0;
        }
        if (it.isEmpty() && !s.beaten && w.getDifficulty() != Difficulty.PEACEFUL) { // it has nothing left to ask somebody who has answered
            in.stream().filter(p -> !p.isCreative() && !Realms.done(p, "toi")).findFirst().ifPresent(p -> summon(w, p));
        }
        s.setDirty();
        muster(w, s, now);
        restock(w, s, now);
    }

    private static void muster(ServerLevel w, SkyState s, long now) {
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Map<Integer, Murmur> here = new HashMap<>();
        for (Murmur m : w.getEntitiesOfClass(Murmur.class, WHOLE)) {
            if (m.post() >= 0 && here.putIfAbsent(m.post(), m) != null) {
                m.discard();
            }
        }
        for (Skyhold.Post p : Skyhold.posts()) {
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
            Murmur m = ModEntities.MURMUR.get().create(w);
            if (m != null) {
                m.station(p.id(), p.at(), p.yaw());
                m.size(p.size());
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
                w.addFreshEntity(m);
            }
        }
    }

    public static void fell(ServerLevel w, int post) {
        if (w.dimension() == LEVEL && post >= 0) {
            SkyState s = SkyState.of(w);
            s.since.put("post" + post, w.getGameTime());
            s.setDirty();
        }
    }

    public static void beaten(ServerLevel w) {
        if (w.dimension() == LEVEL) {
            SkyState s = SkyState.of(w);
            s.beaten = true;
            s.setDirty();
        }
    }

    private static void restock(ServerLevel w, SkyState s, long now) {
        for (BlockPos p : Skyhold.chests()) {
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

    // ---- the one who asks

    public static boolean summon(ServerLevel w, ServerPlayer sp) {
        if (!w.getEntitiesOfClass(Toi.class, sp.getBoundingBox().inflate(120), Toi::isAlive).isEmpty()) {
            return false;
        }
        Toi k = ModEntities.TOI.get().create(w);
        if (k == null) {
            return false;
        }
        Vec3 at = w.dimension() == LEVEL ? Skyhold.THRONE.add(0, 0, -9) : sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(12));
        k.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(at.x - sp.getX(), sp.getZ() - at.z)), 0);
        k.settle(w.dimension() == LEVEL ? Skyhold.THRONE : at);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.arrive();
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().stream().filter(p -> p.distanceToSqr(at) < 90 * 90).forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.comes")));
        w.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 5, 0.5f);
        return true;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        Trials.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var answers = Commands.literal("answer"); // clicked in chat, by anyone it has asked
        for (int k = 1; k <= Toi.ANSWERS; k++) {
            int n = k;
            answers.then(Commands.literal(String.valueOf(k)).executes(c -> Toi.answer(c.getSource().getPlayerOrException(), n) ? 1 : 0));
        }
        var trial = Commands.literal("trial").requires(s -> s.hasPermission(2));
        for (Isle i : Isle.values()) {
            trial.then(Commands.literal(Trials.flag(i)).executes(c -> {
                Trials.pass(c.getSource().getPlayerOrException(), i);
                return 1;
            }));
        }
        e.getDispatcher().register(Commands.literal("ssbleach").then(answers).then(trial)
                .then(Commands.literal("palace").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    if (sp.level().dimension() == LEVEL) {
                        Realms.goHome(sp);
                        return 1;
                    }
                    Realms.rememberHome(sp);
                    return enter(sp) ? 1 : 0;
                }))
                .then(Commands.literal("toi").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    return summon(sp.serverLevel(), sp) ? 1 : 0;
                })));
    }
}
