package com.ssbleach.court;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Countsworn;
import com.ssbleach.hollow.Kazoe;
import com.ssbleach.hollow.ModEntities;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The place where the Hollows' count is kept: the way in, its guards, its three lamps and the door they hold. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class CourtOfZero {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("court_of_zero"));
    public static final ResourceLocation BLADE = SsBleach.id("kazoe_blade"), LOOT = SsBleach.id("chests/court");
    /** Ticks before a fallen guard is replaced, before an emptied chest fills again, and before the lamps are lit again once nobody is left in the north hall. */
    static final int RELIEF = 12000, RESTOCK = 60000, RELIGHT = 3600, EVERY = 20;
    private static final int ALL = (1 << Court.LAMPS.length) - 1;
    private static final AABB WHOLE = new AABB(-60, 40, -100, 60, 140, 135);

    private CourtOfZero() {
    }

    public static void register() {
        RegistrationResult r = MemoryApi.register(MemoryDefinition.builder(BLADE).item(BLADE).rarity("legendary").color(0xFFCE70)
                .attribute(new ResourceLocation("forge", "entity_reach"), 1, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .attribute(new ResourceLocation("generic.attack_damage"), 3, Operation.ADDITION, EquipmentSlot.MAINHAND).build());
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    // ---- the way in

    /** @return the reason it won't open for them, or null */
    public static String refuses(ServerPlayer sp) {
        if (sp.isCreative()) {
            return null;
        }
        return !Realms.done(sp, "king") ? "item.ssbleach.garganta_key.king" : !PlayerSoulApi.rank(sp).atLeast(Rank.TRANSCENDENT) ? "item.ssbleach.garganta_key.transcendent" : null;
    }

    public static boolean enter(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null) {
            return false;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = 5; z <= 7; z++) {
                w.getChunk(x, z);
            }
        }
        Realms.move(sp, w, Court.ARRIVAL, 180);
        Realms.mark(sp, "court");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 4, false, false, true));
        return true;
    }

    /** Nobody but a creative player may change anything within its walls. */
    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL && Court.inside(at.getX(), at.getZ());
    }

    // ---- the lamps and the door

    static void putOut(ServerPlayer sp, BlockPos pos) {
        ServerLevel w = sp.serverLevel();
        int which = List.of(Court.LAMPS).indexOf(pos);
        if (w.dimension() != LEVEL || which < 0) {
            return;
        }
        int keepers = w.getEntitiesOfClass(Countsworn.class, new AABB(pos).inflate(11, 6, 11), Countsworn::isAlive).size();
        if (keepers > 0 && !sp.isCreative()) {
            sp.displayClientMessage(Component.translatable("block.ssbleach.tally_lamp.kept", keepers), true);
            return;
        }
        CourtState s = CourtState.of(w);
        s.out |= 1 << which;
        s.quiet = 0;
        s.setDirty();
        w.setBlockAndUpdate(pos, w.getBlockState(pos).setValue(TallyLamp.LIT, false));
        w.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.4f, 0.5f);
        w.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 3, 0.7f);
        w.sendParticles(Spark.glow(0xFFCE70, 2.4f), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.06);
        int left = Court.LAMPS.length - Integer.bitCount(s.out);
        w.players().forEach(p -> p.sendSystemMessage(left > 0 ? Component.translatable("block.ssbleach.tally_lamp.out", left) : Component.translatable("block.ssbleach.tally_lamp.open")));
        if (left == 0) {
            open(w);
        }
    }

    private static void open(ServerLevel w) {
        for (BlockPos p : Court.door()) {
            w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            w.sendParticles(Spark.glow(0xFFCE70, 2), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.03);
        }
        w.playSound(null, new BlockPos(0, Court.GROUND + 2, Court.DOOR), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 3, 0.7f);
    }

    static boolean isOpen(ServerLevel w) {
        return CourtState.of(w).out == ALL;
    }

    /** Lights every lamp and shuts the door. */
    static void relight(ServerLevel w) {
        CourtState s = CourtState.of(w);
        s.out = 0;
        s.quiet = 0;
        s.beaten = false;
        s.setDirty();
        for (BlockPos p : Court.LAMPS) {
            w.setBlockAndUpdate(p, ModBlocks.TALLY_LAMP.get().defaultBlockState());
        }
        for (BlockPos p : Court.door()) {
            w.setBlock(p, ModBlocks.COURT_SEAL.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    // ---- who's there

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel w && w.dimension() == LEVEL && w.getGameTime() % EVERY == 3 && !w.players().isEmpty()) {
            look(w);
        }
    }

    static void look(ServerLevel w) {
        CourtState s = CourtState.of(w);
        long now = w.getGameTime();
        if (s.out != 0 && s.seen > 0 && now - s.seen > RELIGHT) {
            relight(w); // everybody went home, and somebody has been round with a light
        }
        s.seen = now;
        List<ServerPlayer> north = w.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && Court.inTheNorth(p.position())).toList();
        List<Kazoe> kazoe = w.getEntitiesOfClass(Kazoe.class, WHOLE, Kazoe::isAlive);
        s.quiet = north.isEmpty() && kazoe.isEmpty() ? s.quiet + EVERY : 0;
        if (s.out == ALL && s.quiet > RELIGHT && w.players().stream().noneMatch(p -> p.getZ() < Court.DOOR + 6)) {
            relight(w);
        }
        if (s.out == ALL && !s.beaten && kazoe.isEmpty() && w.getDifficulty() != Difficulty.PEACEFUL) {
            north.stream().filter(p -> !p.isCreative()).findFirst().ifPresent(p -> summon(w, Court.THRONE, p));
        }
        s.setDirty();
        muster(w, s, now);
        restock(w, s, now);
    }

    /** Puts a guard at every place that has been empty long enough. */
    private static void muster(ServerLevel w, CourtState s, long now) {
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Map<Integer, Countsworn> here = new HashMap<>();
        for (Countsworn c : w.getEntitiesOfClass(Countsworn.class, WHOLE)) {
            if (c.post() >= 0 && here.putIfAbsent(c.post(), c) != null) {
                c.discard();
            }
        }
        for (Court.Post p : Court.posts()) {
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
            Countsworn c = ModEntities.COUNTSWORN.get().create(w);
            if (c != null) {
                c.station(p.id(), p.at(), p.yaw());
                c.finalizeSpawn(w, w.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
                w.addFreshEntity(c);
            }
        }
    }

    /** One of the guards has died at its post. */
    public static void fell(ServerLevel w, int post) {
        if (w.dimension() == LEVEL && post >= 0) {
            CourtState s = CourtState.of(w);
            s.since.put("post" + post, w.getGameTime());
            s.setDirty();
        }
    }

    public static void beaten(ServerLevel w) {
        if (w.dimension() == LEVEL) {
            CourtState s = CourtState.of(w);
            s.beaten = true;
            s.setDirty();
        }
    }

    /** A chest somebody has emptied fills again in time, so everybody who comes finds something. */
    private static void restock(ServerLevel w, CourtState s, long now) {
        for (BlockPos p : Court.chests()) {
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

    // ---- the one who keeps the count

    public static boolean summon(ServerLevel w, Vec3 at, ServerPlayer sp) {
        if (!w.getEntitiesOfClass(Kazoe.class, sp.getBoundingBox().inflate(160), Kazoe::isAlive).isEmpty()) {
            return false;
        }
        Kazoe k = ModEntities.KAZOE.get().create(w);
        if (k == null) {
            return false;
        }
        k.moveTo(at.x, at.y + 0.8, at.z, (float) Math.toDegrees(Math.atan2(at.x - sp.getX(), sp.getZ() - at.z)), 0);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.kazoe.comes")));
        w.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 4, 0.5f);
        return true;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("court").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    if (sp.level().dimension() == LEVEL) {
                        Realms.goHome(sp);
                        return 1;
                    }
                    Realms.rememberHome(sp);
                    return enter(sp) ? 1 : 0;
                }))
                .then(Commands.literal("kazoe").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    return summon(sp.serverLevel(), sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(14)), sp) ? 1 : 0;
                })));
    }
}
