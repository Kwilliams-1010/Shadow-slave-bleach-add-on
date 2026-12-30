package com.ssbleach.nine;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Kudaki;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Tethered;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.item.ModItems;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Broken Room: under the bottom of the Plummet. Eight pieces of somebody's house, with eight things he remembers lying about in them, and him in the ninth. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Room {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("broken_room"));
    public static final ResourceLocation LOOT = SsBleach.id("chests/broken_room");
    static final int ALL = (1 << RoomShape.PARTS) - 1, EVERY = 10, RESET = 3600, HOOKS = 360, WARNS = 26;
    private static final int VIOLET = 0xA884FF, EMBER = 0xFF9A3C;
    private static final String PIECE = "ssbleach_piece";
    private static final AABB WHOLE = new AABB(-64, 30, -64, 64, 140, 64);
    private static final double FALL = 9;
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();
    private static final List<Object[]> COMING = new ArrayList<>();

    private Room() {
    }

    // ---- in and out

    /** Whether the line has further to go, from where they're standing. */
    public static boolean below(ServerPlayer sp) {
        return sp.level().dimension() == Plummet.LEVEL && Plummet.atTheBottom(sp) && Ladder.shut(sp, LEVEL) == null;
    }

    public static boolean cross(ServerPlayer sp) {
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
        Vec3 at = RoomShape.arrival();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                w.getChunk((BlockPos.containing(at).getX() >> 4) + x, (BlockPos.containing(at).getZ() >> 4) + z);
            }
        }
        Realms.move(sp, w, at, RoomShape.yaw(at, RoomShape.part(0)));
        STOOD.put(sp.getUUID(), at);
        Realms.mark(sp, "room");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false, true));
        sp.sendSystemMessage(Component.translatable("dimension.ssbleach.broken_room.in").withStyle(ChatFormatting.GRAY));
        return true;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL;
    }

    public static int found(ServerLevel w) {
        return Integer.bitCount(NineState.of(w).bits);
    }

    // ---- every tick

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel w && w.dimension() == LEVEL && !w.players().isEmpty()) {
            for (Object[] c : List.copyOf(COMING)) {
                if (w.getGameTime() >= (long) c[1]) {
                    COMING.remove(c);
                    hook(w, (Vec3) c[0]);
                }
            }
            if (w.getGameTime() % EVERY == 4) {
                look(w);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.level().dimension() == LEVEL) {
            mind(sp);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        STOOD.clear();
        COMING.clear();
    }

    /** There's nothing under it. Whatever holds the house up catches people as well. */
    static void mind(ServerPlayer sp) {
        if (sp.isSpectator() || !sp.isAlive() || sp.getAbilities().flying) {
            return;
        }
        if (sp.onGround()) {
            STOOD.put(sp.getUUID(), sp.position());
            return;
        }
        Vec3 at = STOOD.get(sp.getUUID());
        if (at != null && sp.getY() < at.y - FALL || sp.getY() < RoomShape.LOW + 6) {
            Vec3 to = at == null ? RoomShape.arrival() : at;
            Vec3 in = RoomShape.part(nearest(to)); // a step back from the edge
            if (to.y >= RoomShape.MIDDLE - 1.5) {
                in = new Vec3(0.5, RoomShape.MIDDLE, 0.5);
            }
            Vec3 way = in.subtract(to).multiply(1, 0, 1);
            to = way.length() > 3 ? to.add(way.normalize().scale(1.6)) : to;
            sp.setDeltaMovement(Vec3.ZERO);
            sp.hurtMarked = true;
            sp.fallDistance = 0;
            sp.teleportTo(to.x, to.y + 0.3, to.z);
            if (!sp.isCreative()) {
                sp.hurt(sp.damageSources().magic(), sp.getMaxHealth() * 0.08f);
            }
            sp.serverLevel().playSound(null, to.x, to.y, to.z, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2, 0.6f);
            sp.displayClientMessage(Component.translatable("dimension.ssbleach.broken_room.caught"), true);
        }
    }

    private static int nearest(Vec3 p) {
        int best = 0;
        for (int k = 1; k < RoomShape.PARTS; k++) {
            if (RoomShape.part(k).distanceToSqr(p) < RoomShape.part(best).distanceToSqr(p)) {
                best = k;
            }
        }
        return best;
    }

    static void look(ServerLevel w) {
        NineState s = NineState.of(w);
        long now = w.getGameTime();
        if (s.seen > 0 && now - s.seen > RESET && (s.bits != 0 || s.beaten)) {
            shut(w);
        }
        s.seen = now;
        List<ServerPlayer> in = w.players().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
        for (int k = 0; k < RoomShape.PARTS; k++) {
            Vec3 at = RoomShape.piece(k).add(0, 1.1, 0);
            if (!w.isPositionEntityTicking(BlockPos.containing(at))) {
                continue;
            }
            List<ItemEntity> lies = w.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(2.5), i -> i.getPersistentData().getBoolean(PIECE));
            if ((s.bits >> k & 1) != 0) {
                lies.forEach(ItemEntity::discard);
                continue;
            }
            if (lies.isEmpty()) {
                ItemEntity i = new ItemEntity(w, at.x, at.y, at.z, new ItemStack(ModItems.HOGYOKU_FRAGMENT.get()), 0, 0, 0);
                i.setNeverPickUp();
                i.setUnlimitedLifetime();
                i.setNoGravity(true);
                i.setInvulnerable(true);
                i.setGlowingTag(true);
                i.getPersistentData().putBoolean(PIECE, true);
                w.addFreshEntity(i);
            }
            keepers(w, s, k);
            if (now % 20 < EVERY) {
                w.sendParticles(Spark.glow(VIOLET, 1.5f), at.x, at.y + 0.3, at.z, 6, 0.3, 0.6, 0.3, 0.02);
            }
            for (ServerPlayer p : in) {
                if (p.position().distanceTo(at.subtract(0, 1.1, 0)) < 1.9) {
                    if (!p.isCreative() && !w.getEntitiesOfClass(Tethered.class, new AABB(at, at).inflate(13, 6, 13), Tethered::isAlive).isEmpty()) {
                        p.displayClientMessage(Component.translatable("dimension.ssbleach.broken_room.kept"), true);
                    } else {
                        take(w, s, k, p);
                        break;
                    }
                }
            }
        }
        if (s.bits == ALL) { // whoever comes in late has it told to them
            in.stream().filter(p -> !Realms.done(p, "room_memories")).forEach(p -> {
                for (int k = 0; k < RoomShape.PARTS; k++) {
                    p.sendSystemMessage(Component.translatable("dimension.ssbleach.broken_room.piece." + k).withStyle(c -> c.withColor(0xD8C8FF).withItalic(true)));
                }
                Realms.mark(p, "room_piece");
                Realms.mark(p, "room_memories");
            });
        }
        if (s.bits == ALL && !s.beaten && w.getDifficulty() != Difficulty.PEACEFUL && w.getEntitiesOfClass(Kudaki.class, WHOLE, Kudaki::isAlive).isEmpty()) {
            in.stream().filter(p -> !p.isCreative() && p.getY() > RoomShape.MIDDLE - 2 && Math.hypot(p.getX(), p.getZ()) < RoomShape.CENTRE - 5).findFirst().ifPresent(p -> summon(w, new Vec3(0.5, RoomShape.MIDDLE, 0.5), p));
        }
        if (s.bits != ALL && now % HOOKS < EVERY && w.getDifficulty() != Difficulty.PEACEFUL) { // Hell doesn't like anybody going through his things
            for (ServerPlayer p : in) {
                if (!p.isCreative() && p.onGround() && s.since.containsKey("guard" + nearest(p.position()))) {
                    Vec3 at = p.position();
                    Conjured.make(w, Conjured.Kind.MARK, at.add(0, 0.05, 0), 0, null, WARNS, 2.2f, null).painted(EMBER, 0xFFFFFF, 0);
                    w.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_FALL, SoundSource.HOSTILE, 2, 0.5f);
                    COMING.add(new Object[] {at, now + WARNS});
                }
            }
        }
        s.setDirty();
    }

    private static void hook(ServerLevel w, Vec3 at) {
        Conjured.make(w, Conjured.Kind.ART, at, w.random.nextFloat() * 360, null, 20, 1.2f, null).art(List.of(Conjured.ARTS).indexOf("chains"), Conjured.RISE, EMBER, 0xFFFFFF);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2.4f, 0.5f);
        for (ServerPlayer p : w.players()) {
            if (!p.isCreative() && !p.isSpectator() && p.position().distanceTo(at) < 2.4) {
                p.hurt(w.damageSources().magic(), 9 + p.getMaxHealth() * 0.12f);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false, true));
            }
        }
    }

    /** Two of them to each, once, for as long as it's anybody's business. */
    private static void keepers(ServerLevel w, NineState s, int k) {
        String key = "guard" + k;
        if (w.getDifficulty() == Difficulty.PEACEFUL || s.since.containsKey(key) || !w.hasNearbyAlivePlayer(RoomShape.part(k).x, RoomShape.part(k).y, RoomShape.part(k).z, 34)) {
            return;
        }
        s.since.put(key, w.getGameTime());
        double a = RoomShape.angle(k);
        for (int i = 0; i < (k == 0 ? 1 : 2); i++) {
            Tethered m = ModEntities.TETHERED.get().create(w);
            if (m == null) {
                return;
            }
            double side = k == 0 ? 0 : i == 0 ? 3.4 : -3.4;
            Vec3 at = RoomShape.part(k).add(Math.cos(a) * 3.4 - Math.sin(a) * side, 0, Math.sin(a) * 3.4 + Math.cos(a) * side);
            m.station(1000 + k * 2 + i, at, RoomShape.yaw(at, RoomShape.part(k)));
            m.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.STRUCTURE, null, null);
            m.setPersistenceRequired();
            w.addFreshEntity(m);
        }
    }

    private static void take(ServerLevel w, NineState s, int k, ServerPlayer by) {
        s.bits |= 1 << k;
        Vec3 at = RoomShape.piece(k).add(0, 1.1, 0);
        w.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(2.5), i -> i.getPersistentData().getBoolean(PIECE)).forEach(ItemEntity::discard);
        w.sendParticles(Spark.glow(0xF4ECFF, 2.4f), at.x, at.y, at.z, 50, 0.5, 0.5, 0.5, 0.14);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3, 0.5f + 0.08f * found(w));
        int n = found(w);
        for (ServerPlayer p : w.players()) {
            p.sendSystemMessage(Component.translatable("dimension.ssbleach.broken_room.piece." + (n - 1)).withStyle(c -> c.withColor(0xD8C8FF).withItalic(true)));
            p.displayClientMessage(Component.translatable("dimension.ssbleach.broken_room.found", n, RoomShape.PARTS), true);
            Realms.mark(p, "room_piece");
        }
        if (s.bits == ALL) {
            for (ServerPlayer p : w.players()) {
                Realms.mark(p, "room_memories");
                p.sendSystemMessage(Component.translatable("dimension.ssbleach.broken_room.bridge").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            bridge(w, true);
            w.playSound(null, 0, RoomShape.MIDDLE, 0, Sounds.GONG.get(), SoundSource.BLOCKS, 6, 0.7f);
        }
    }

    private static void bridge(ServerLevel w, boolean up) {
        BlockState s = up ? ModBlocks.GILDED_TRIM.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos p : RoomShape.bridge()) {
            w.getChunk(p);
            BlockState is = w.getBlockState(p);
            if (up && is.isAir() || !up && is.is(ModBlocks.GILDED_TRIM.get()) && Math.hypot(p.getX(), p.getZ()) > RoomShape.CENTRE - 3) {
                w.setBlock(p, s, Block.UPDATE_CLIENTS);
                if (up && w.random.nextInt(3) == 0) {
                    w.sendParticles(Spark.glow(0xFFE6A8, 1.8f), p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.02);
                }
            }
        }
    }

    static void shut(ServerLevel w) {
        NineState s = NineState.of(w);
        w.getEntitiesOfClass(Tethered.class, WHOLE).forEach(Tethered::discard);
        bridge(w, false);
        s.bits = 0;
        s.beaten = false;
        s.since.clear();
        s.setDirty();
    }

    // ---- him

    public static boolean summon(ServerLevel w, Vec3 at, ServerPlayer sp) {
        if (!w.getEntitiesOfClass(Kudaki.class, sp.getBoundingBox().inflate(120), Kudaki::isAlive).isEmpty()) {
            return false;
        }
        Kudaki k = ModEntities.KUDAKI.get().create(w);
        if (k == null) {
            return false;
        }
        k.moveTo(at.x, at.y + 1.3, at.z, RoomShape.yaw(at, sp.position()), 0);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.come();
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().stream().filter(p -> p.distanceToSqr(at) < 100 * 100).forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.kudaki.comes")));
        w.playSound(null, at.x, at.y, at.z, Sounds.BANKAI_RISE.get(), SoundSource.HOSTILE, 5, 0.6f);
        Nine.puff(w, at, VIOLET, 12);
        return true;
    }

    public static void beaten(ServerLevel w) {
        if (w.dimension() == LEVEL) {
            NineState s = NineState.of(w);
            s.beaten = true;
            s.setDirty();
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("room").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            if (sp.level().dimension() == LEVEL) {
                Realms.goHome(sp);
                return 1;
            }
            Realms.rememberHome(sp);
            Ladder.invite(sp);
            return enter(sp) ? 1 : 0;
        })).then(Commands.literal("kudaki").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            return summon(sp.serverLevel(), sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(9)), sp) ? 1 : 0;
        })));
    }
}
