package com.ssbleach.plummet;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Omoshi;
import com.ssbleach.hollow.Tethered;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.realm.Realms;
import com.ssbleach.seam.Seam;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Plummet: the way down, the weights and the gates they open, who's chained there, and what waits at the bottom. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Plummet {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("the_plummet"));
    public static final ResourceLocation MEMORY = SsBleach.id("deadweight"), LOOT = SsBleach.id("chests/plummet");
    /** Ticks: how long a fallen guard is gone, an emptied chest stays empty, and quiet before the gates shut again. */
    static final int RELIEF = 6000, RESTOCK = 60000, RESET = 3600, EVERY = 20;
    private static final String BURDEN = "ssbleach_burden";
    private static final int EMBER = 0xFF9A3C;
    private static final AABB WHOLE = new AABB(-70, 30, -70, 70, 230, 70);
    /** What each carrier is dragging. */
    private static final Map<UUID, Conjured> DRAGGED = new HashMap<>(), CHAINS = new HashMap<>();

    private Plummet() {
    }

    public static void register() {
        RegistrationResult r = MemoryApi.register(MemoryDefinition.builder(MEMORY).item(MEMORY).rarity("legendary").color(EMBER)
                .attribute(new ResourceLocation("generic.attack_damage"), 3, Operation.ADDITION, EquipmentSlot.MAINHAND)
                .attribute(new ResourceLocation("generic.knockback_resistance"), 0.5, Operation.ADDITION, EquipmentSlot.MAINHAND).build());
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    // ---- the way in and out

    /** @return why the line won't go down for them, or null */
    public static String refuses(ServerPlayer sp) {
        ResourceKey<Level> d = sp.level().dimension();
        if (d == LEVEL) {
            return null;
        }
        if (d != Level.OVERWORLD && (!d.location().getNamespace().equals(SsBleach.ID) || d == Seam.LEVEL)) {
            return "item.ssbleach.plumb_line.not_here";
        }
        return com.ssbleach.realm.Ladder.shut(sp, LEVEL);
    }

    public static boolean cross(ServerPlayer sp) {
        if (refuses(sp) != null) {
            return false;
        }
        if (sp.level().dimension() == LEVEL) {
            Realms.goHome(sp);
            return true;
        }
        Realms.rememberHome(sp);
        return enter(sp);
    }

    public static boolean enter(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null) {
            return false;
        }
        Vec3 at = ShaftShape.arrival();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                w.getChunk((BlockPos.containing(at).getX() >> 4) + x, (BlockPos.containing(at).getZ() >> 4) + z);
            }
        }
        Realms.move(sp, w, at, ShaftShape.arrivalYaw());
        Realms.mark(sp, "plummet");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false, true));
        return true;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL && ShaftShape.inside(at.getX(), at.getZ());
    }

    /** Whether they're standing down there, with nothing left to stop them. */
    public static boolean atTheBottom(ServerPlayer sp) {
        return ShaftShape.atTheBottom(sp.position()) && sp.serverLevel().getEntitiesOfClass(Omoshi.class, WHOLE, Omoshi::isAlive).isEmpty();
    }

    // ---- the weights

    /** @return which turn's weight they're dragging, or -1 */
    public static int burden(ServerPlayer sp) {
        return Realms.kept(sp).getInt(BURDEN) - 1;
    }

    private static int nearest(BlockPos p, boolean scales) {
        for (int n = 0; n < ShaftShape.TURNS; n++) {
            if ((scales ? ShaftShape.scales(n) : ShaftShape.weight(n)).equals(p)) {
                return n;
            }
        }
        return -1;
    }

    static void take(ServerPlayer sp, BlockPos pos) {
        ServerLevel w = sp.serverLevel();
        int n = nearest(pos, false);
        if (w.dimension() != LEVEL || n < 0 || !w.getBlockState(pos).getValue(Laden.FULL)) {
            return;
        }
        if (burden(sp) >= 0) {
            tell(sp, "block.ssbleach.iron_weight.one");
            return;
        }
        if (!sp.isCreative() && !w.getEntitiesOfClass(Tethered.class, new AABB(pos).inflate(13, 6, 13), Tethered::isAlive).isEmpty()) {
            tell(sp, "block.ssbleach.iron_weight.kept");
            return;
        }
        w.setBlock(pos, w.getBlockState(pos).setValue(Laden.FULL, false), Block.UPDATE_ALL);
        Realms.kept(sp).putInt(BURDEN, n + 1);
        tell(sp, "block.ssbleach.iron_weight.taken");
        w.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2, 0.5f);
        w.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8f, 0.5f);
    }

    private static void untie(ServerPlayer sp) {
        for (Map<UUID, Conjured> all : List.of(DRAGGED, CHAINS)) {
            Conjured c = all.remove(sp.getUUID());
            if (c != null) {
                c.discard();
            }
        }
    }

    /** The weight goes back where it came from. */
    static void drop(ServerPlayer sp, boolean say) {
        int n = burden(sp);
        Realms.kept(sp).remove(BURDEN);
        untie(sp);
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (n >= 0 && w != null) {
            BlockPos p = ShaftShape.weight(n);
            if (w.getBlockState(p).is(ModBlocks.IRON_WEIGHT.get())) {
                w.setBlock(p, w.getBlockState(p).setValue(Laden.FULL, true), Block.UPDATE_ALL);
            }
            if (say) {
                tell(sp, "block.ssbleach.iron_weight.back");
            }
        }
    }

    static void weigh(ServerPlayer sp, BlockPos pos) {
        ServerLevel w = sp.serverLevel();
        int n = nearest(pos, true);
        if (w.dimension() != LEVEL || n < 0 || w.getBlockState(pos).getValue(Laden.FULL)) {
            return;
        }
        if (burden(sp) < 0) {
            tell(sp, "block.ssbleach.scales.empty");
            return;
        }
        int from = burden(sp);
        Realms.kept(sp).remove(BURDEN);
        untie(sp);
        if (from != n) { // one from another turn weighs just as much, and its own stand gets it back
            BlockPos p = ShaftShape.weight(from);
            w.getChunk(p);
            w.setBlock(p, w.getBlockState(p).setValue(Laden.FULL, true), Block.UPDATE_ALL);
        }
        sp.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        w.setBlock(pos, w.getBlockState(pos).setValue(Laden.FULL, true), Block.UPDATE_ALL);
        ShaftState s = ShaftState.of(w);
        s.out |= 1 << n;
        s.quiet = 0;
        s.setDirty();
        for (BlockPos p : ShaftShape.bars(n)) {
            w.getChunk(p);
            w.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            w.sendParticles(Spark.glow(EMBER, 1.6f), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0.02);
        }
        w.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 2, 0.5f);
        w.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 4, 0.4f);
        int left = ShaftShape.TURNS - Integer.bitCount(s.out);
        w.players().forEach(p -> p.sendSystemMessage(left > 0 ? Component.translatable("block.ssbleach.scales.open", left) : Component.translatable("block.ssbleach.scales.last")));
    }

    private static void tell(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
    }

    /** Dragging one: slow, no running, and it never stays quiet for long. */
    private static void haul(ServerLevel w, ServerPlayer sp) {
        sp.setSprinting(false);
        if (sp.tickCount % 10 == 0) {
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false, true));
        }
        Conjured c = DRAGGED.get(sp.getUUID());
        if (c == null || c.isRemoved() || c.level() != w) {
            Vec3 back = sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(-2.4));
            c = Conjured.make(w, Conjured.Kind.SINKER, back, 0, sp, 1_000_000, 0.9f, k -> sp.isAlive() && sp.level() == w && burden(sp) >= 0).painted(EMBER, 0, 1);
            DRAGGED.put(sp.getUUID(), c);
        }
        Vec3 at = c.position(), to = sp.position(), way = to.subtract(at);
        double far = way.horizontalDistance();
        if (far > 2.6 || Math.abs(way.y) > 4) {
            at = far > 12 || Math.abs(way.y) > 6 ? to : at.add(way.multiply(1, 0, 1).scale((far - 2.6) / far));
            BlockPos p = BlockPos.containing(at.x, to.y + 1.2, at.z);
            for (int i = 0; i < 6 && !w.getBlockState(p.below()).blocksMotion(); i++) {
                p = p.below();
            }
            c.setPos(at.x, p.getY(), at.z);
            if (sp.tickCount % 7 == 0) {
                w.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.4f, 0.5f);
                w.sendParticles(Spark.glow(EMBER, 0.7f), at.x, p.getY() + 0.1, at.z, 4, 0.3, 0.05, 0.3, 0.03);
            }
        }
        Conjured tie = CHAINS.get(sp.getUUID());
        if (tie == null || tie.isRemoved() || tie.level() != w) {
            tie = Conjured.make(w, Conjured.Kind.CHAIN, sp.position(), 0, sp, 1_000_000, 0.12f, k -> sp.isAlive() && sp.level() == w && burden(sp) >= 0).painted(0xFFFFFF, 0, 1);
            CHAINS.put(sp.getUUID(), tie);
        }
        Vec3 ring = c.position().add(0, 0.9, 0), hip = sp.position().add(0, 0.95, 0), run = ring.subtract(hip);
        hip = hip.add(run.multiply(1, 0, 1).normalize().scale(0.3));
        tie.setPos(hip);
        tie.point(ring.subtract(hip).normalize(), (float) ring.distanceTo(hip));
        if (sp.tickCount % 120 == 60 && !sp.isCreative() && w.getDifficulty() != Difficulty.PEACEFUL && w.getEntitiesOfClass(Tethered.class, sp.getBoundingBox().inflate(24, 10, 24), Tethered::isAlive).size() < 5) {
            wake(w, sp);
        }
    }

    /** One of them climbs up out of the ash, near whoever is dragging the weight. */
    private static void wake(ServerLevel w, ServerPlayer sp) {
        double t = ShaftShape.along(sp.position());
        for (int go = 0; go < 12; go++) {
            Vec3 at = ShaftShape.on(t + (w.random.nextBoolean() ? 1 : -1) * (0.035 + 0.03 * w.random.nextDouble()), 28 + w.random.nextDouble() * 6);
            Tethered m = ModEntities.TETHERED.get().create(w);
            if (m == null) {
                return;
            }
            m.moveTo(at.x, at.y, at.z, ShaftShape.yaw(at, sp.position()), 0);
            if (!w.noCollision(m) || !w.getBlockState(BlockPos.containing(at).below()).blocksMotion()) {
                m.discard();
                continue;
            }
            m.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
            m.stray();
            m.rise();
            m.setTarget(sp);
            w.addFreshEntity(m);
            return;
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && burden(sp) >= 0) {
            drop(sp, false);
        }
    }

    // ---- every tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.level().dimension() == LEVEL) {
            mind(sp);
        } else if (e.phase == TickEvent.Phase.END && !STOOD.isEmpty()) {
            STOOD.remove(e.player.getUUID());
        }
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && burden(sp) >= 0) {
            if (sp.level().dimension() != LEVEL) {
                drop(sp, true);
            } else if (sp.isAlive()) {
                haul(sp.serverLevel(), sp);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel w && w.dimension() == LEVEL && !w.players().isEmpty() && w.getGameTime() % EVERY == 9) {
            look(w);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        DRAGGED.clear();
        CHAINS.clear();
        STOOD.clear();
    }

    static void shut(ServerLevel w) {
        ShaftState s = ShaftState.of(w);
        for (int n = 0; n < ShaftShape.TURNS; n++) {
            if ((s.out >> n & 1) != 0) {
                for (BlockPos p : ShaftShape.bars(n)) {
                    w.getChunk(p);
                    w.setBlock(p, ModBlocks.FETTER_BARS.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            for (BlockPos p : new BlockPos[] {ShaftShape.weight(n), ShaftShape.scales(n)}) {
                w.getChunk(p);
                if (w.getBlockState(p).hasProperty(Laden.FULL)) {
                    int turn = n;
                    boolean gone = w.players().stream().anyMatch(q -> burden(q) == turn);
                    w.setBlock(p, w.getBlockState(p).setValue(Laden.FULL, p.equals(ShaftShape.weight(n)) && !gone), Block.UPDATE_ALL);
                }
            }
        }
        s.out = 0;
        s.beaten = false;
        s.quiet = 0;
        s.setDirty();
    }

    /** Where each of them last stood on the way down. */
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();
    private static final double FALL = 6;

    /** Puts the rails up in a Plummet that was made before there were any. */
    static void rails(ServerLevel w) {
        for (int x = -27; x <= 42; x++) {
            for (int z = -27; z <= 27; z++) {
                double r = Math.hypot(x, z);
                if (r < 24 || r > 27 && z != 0) {
                    continue;
                }
                BlockState[] all = ShaftShape.column(x, z);
                for (int i = 0; i < all.length; i++) {
                    BlockPos p = new BlockPos(x, ShaftShape.LOW + i, z);
                    if (all[i].is(ModBlocks.FETTER_RAIL.get()) && w.getBlockState(p).isAir()) {
                        w.setBlock(p, all[i], Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    /** While there's still a gate to open, the chains catch anybody who goes over the edge. After that it's their own business. */
    static void mind(ServerPlayer sp) {
        if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) {
            STOOD.remove(sp.getUUID());
            return;
        }
        double r = Math.hypot(sp.getX() - 0.5, sp.getZ() - 0.5);
        if (sp.onGround() && r > 27 && sp.getY() > ShaftShape.FLOOR + 3) {
            STOOD.put(sp.getUUID(), sp.position());
            return;
        }
        Vec3 at = STOOD.get(sp.getUUID());
        if (at == null || sp.getY() > at.y - FALL || r > 27 || Integer.bitCount(ShaftState.of(sp.serverLevel()).out) == ShaftShape.TURNS) {
            return;
        }
        sp.setDeltaMovement(Vec3.ZERO);
        sp.hurtMarked = true;
        sp.fallDistance = 0;
        sp.teleportTo(at.x, at.y + 0.05, at.z);
        sp.serverLevel().playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2, 0.6f);
        sp.serverLevel().sendParticles(Spark.glow(EMBER, 1.2f), at.x, at.y + 1, at.z, 24, 0.4, 0.8, 0.4, 0.05);
        tell(sp, "dimension.ssbleach.the_plummet.caught");
    }

    static void look(ServerLevel w) {
        ShaftState s = ShaftState.of(w);
        if (!s.railed) {
            s.railed = true;
            rails(w);
        }
        long now = w.getGameTime();
        if (s.out != 0 && s.seen > 0 && now - s.seen > RESET) {
            shut(w);
        }
        s.seen = now;
        List<ServerPlayer> down = w.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && ShaftShape.atTheBottom(p.position())).toList();
        List<Omoshi> it = w.getEntitiesOfClass(Omoshi.class, WHOLE, Omoshi::isAlive);
        s.quiet = s.beaten && down.isEmpty() ? s.quiet + EVERY : 0;
        if (s.beaten && s.quiet > RESET) {
            shut(w);
        }
        if (Integer.bitCount(s.out) == ShaftShape.TURNS && !s.beaten && it.isEmpty() && w.getDifficulty() != Difficulty.PEACEFUL) {
            down.stream().filter(p -> !p.isCreative()).findFirst().ifPresent(p -> summon(w, p));
        }
        if (it.isEmpty() && now % 200 == 9) {
            mend(w);
        }
        s.setDirty();
        muster(w, s, now);
        restock(w, s, now);
    }

    /** Whatever the giant broke is whole again once it's gone. */
    public static void mend(ServerLevel w) {
        for (int x = -42; x <= 42; x++) {
            for (int z = -42; z <= 42; z++) {
                double r = Math.hypot(x, z);
                BlockPos p = new BlockPos(x, ShaftShape.FLOOR - 1, z);
                if (r > ShaftShape.PIT && r < 40 && w.isLoaded(p) && w.getBlockState(p).is(ModBlocks.HOT_CINDER.get())) {
                    w.setBlock(p, ShaftShape.at(x, ShaftShape.FLOOR - 1, z), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Breaks the floor open for a while. */
    public static void crack(ServerLevel w, Vec3 at, double r) {
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at.x - r, 0, at.z - r).atY(ShaftShape.FLOOR - 1), BlockPos.containing(at.x + r, 0, at.z + r).atY(ShaftShape.FLOOR - 1))) {
            double far = Math.hypot(p.getX() + 0.5 - at.x, p.getZ() + 0.5 - at.z), out = Math.hypot(p.getX(), p.getZ());
            BlockState s = w.getBlockState(p);
            if (far < r - 0.7 * w.random.nextDouble() && out > ShaftShape.PIT + 1.6 && out < 38 && (s.is(ModBlocks.FETTER_PLATE.get()) || s.is(ModBlocks.CINDER_BRICKS.get()) || s.is(ModBlocks.PACKED_ASH.get()))) {
                w.setBlock(p, ModBlocks.HOT_CINDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Lets a cracked patch go cold again. */
    public static void cool(ServerLevel w, Vec3 at, double r) {
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at.x - r, 0, at.z - r).atY(ShaftShape.FLOOR - 1), BlockPos.containing(at.x + r, 0, at.z + r).atY(ShaftShape.FLOOR - 1))) {
            if (Math.hypot(p.getX(), p.getZ()) > ShaftShape.PIT && w.getBlockState(p).is(ModBlocks.HOT_CINDER.get())) {
                w.setBlock(p, ShaftShape.at(p.getX(), p.getY(), p.getZ()), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void muster(ServerLevel w, ShaftState s, long now) {
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Map<Integer, Tethered> here = new HashMap<>();
        for (Tethered m : w.getEntitiesOfClass(Tethered.class, WHOLE)) {
            if (m.post() >= 0 && here.putIfAbsent(m.post(), m) != null) {
                m.discard();
            }
        }
        for (ShaftShape.Post p : ShaftShape.posts()) {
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
            Tethered m = ModEntities.TETHERED.get().create(w);
            if (m != null) {
                m.station(p.id(), p.at(), p.yaw());
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null, null);
                w.addFreshEntity(m);
            }
        }
    }

    public static void fell(ServerLevel w, int post) {
        if (w.dimension() == LEVEL && post >= 0) {
            ShaftState s = ShaftState.of(w);
            s.since.put("post" + post, w.getGameTime());
            s.setDirty();
        }
    }

    public static void beaten(ServerLevel w) {
        if (w.dimension() == LEVEL) {
            ShaftState s = ShaftState.of(w);
            s.beaten = true;
            s.setDirty();
        }
    }

    private static void restock(ServerLevel w, ShaftState s, long now) {
        for (BlockPos p : ShaftShape.chests()) {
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

    // ---- the giant

    public static boolean summon(ServerLevel w, ServerPlayer sp) {
        if (!w.getEntitiesOfClass(Omoshi.class, sp.getBoundingBox().inflate(120), Omoshi::isAlive).isEmpty()) {
            return false;
        }
        Omoshi k = ModEntities.OMOSHI.get().create(w);
        if (k == null) {
            return false;
        }
        Vec3 at = w.dimension() == LEVEL ? new Vec3(0.5, ShaftShape.FLOOR, 0.5) : sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(14));
        k.moveTo(at.x, at.y, at.z, ShaftShape.yaw(at, sp.position()), 0);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.rise();
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.omoshi.comes")));
        w.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 5, 0.5f);
        return true;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("plummet").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    if (sp.level().dimension() == LEVEL) {
                        Realms.goHome(sp);
                        return 1;
                    }
                    Realms.rememberHome(sp);
                    com.ssbleach.realm.Ladder.invite(sp);
                    return enter(sp) ? 1 : 0;
                }))
                .then(Commands.literal("omoshi").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    return summon(sp.serverLevel(), sp) ? 1 : 0;
                })));
    }
}
