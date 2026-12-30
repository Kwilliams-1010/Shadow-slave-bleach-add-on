package com.ssbleach.nine;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hitotsu;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import java.util.List;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Crowded Hall. They walk in from the desert and sit down, one after another, and whoever's at the end of it gets bigger. Stop as many as you can. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Hall {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("crowded_hall"));
    public static final ResourceLocation LOOT = SsBleach.id("chests/crowded_hall");
    /** How many lots of them there are, how long between two, and how long it all stays as it is with nobody there. */
    static final int WAVES = 3, APART = 440, RESET = 3000, SEATS = 9, EVERY = 5;
    static final int WALKING = 1, THERE = WAVES + 1;
    private static final int VIOLET = 0xB48CFF;
    private static final AABB WHOLE = new AABB(-34, 50, -34, 34, 100, 106);

    private Hall() {
    }

    // ---- in and out

    /** @return why it doesn't fit their face, or null */
    public static String refuses(ServerPlayer sp) {
        if (sp.level().dimension() == LEVEL) {
            return null;
        }
        return sp.level().dimension() != HuecoMundo.LEVEL ? "item.ssbleach.intact_mask.not_here" : Ladder.shut(sp, LEVEL);
    }

    public static boolean cross(ServerPlayer sp) {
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
                w.getChunk((BlockPos.containing(HallShape.ARRIVAL).getX() >> 4) + x, (BlockPos.containing(HallShape.ARRIVAL).getZ() >> 4) + z);
            }
        }
        Realms.move(sp, w, HallShape.ARRIVAL, 180);
        Realms.mark(sp, "hall");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false, true));
        sp.sendSystemMessage(Component.translatable("dimension.ssbleach.crowded_hall.in").withStyle(ChatFormatting.GRAY));
        return true;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL;
    }

    // ---- the line

    /** How many have sat down. */
    public static int seated(ServerLevel w) {
        return Integer.bitCount(NineState.of(w).bits);
    }

    public static int stage(ServerLevel w) {
        return NineState.of(w).stage;
    }

    public static List<Hollow> walkers(ServerLevel w) {
        return w.getEntitiesOfClass(Hollow.class, WHOLE, h -> h.isAlive() && Nine.walking(h));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel w && w.dimension() == LEVEL && !w.players().isEmpty() && w.getGameTime() % EVERY == 3) {
            look(w);
        }
    }

    static void look(ServerLevel w) {
        NineState s = NineState.of(w);
        long now = w.getGameTime();
        if (s.stage != 0 && s.seen > 0 && now - s.seen > RESET) {
            shut(w);
        }
        s.seen = now;
        List<ServerPlayer> in = w.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.getZ() < HallShape.START).toList();
        List<Hitotsu> he = w.getEntitiesOfClass(Hitotsu.class, WHOLE, Hitotsu::isAlive);
        List<Hollow> line = walkers(w);
        boolean quiet = s.stage == 0 || (s.beaten || s.stage < THERE) && line.isEmpty();
        if (in.isEmpty() && s.stage != 0 && he.isEmpty()) {
            s.quiet += EVERY;
            if (s.quiet > (s.beaten ? RESET : 600)) {
                shut(w);
                return;
            }
        } else {
            s.quiet = 0;
        }
        if (s.stage == 0) {
            if (!in.isEmpty() && w.getDifficulty() != Difficulty.PEACEFUL) {
                s.stage = WALKING;
                s.clock = now;
                say(w, "dimension.ssbleach.crowded_hall.begins");
                wave(w, 0, in);
            }
        } else if (s.stage < THERE && !s.beaten) {
            if (s.stage < WAVES && (now - s.clock > APART || now - s.clock > 120 && quiet)) {
                s.clock = now;
                wave(w, s.stage, in);
                s.stage++;
            } else if (s.stage == WAVES && quiet && now - s.clock > 60) {
                s.stage = THERE;
                s.clock = now;
                say(w, seated(w) == 0 ? "dimension.ssbleach.crowded_hall.none" : "dimension.ssbleach.crowded_hall.some", seated(w));
                in.stream().filter(p -> seated(w) <= 2).forEach(p -> Realms.mark(p, "hall_few"));
            }
        } else if (s.stage == THERE && !s.beaten && he.isEmpty() && !in.isEmpty() && now - s.clock > 50) {
            in.stream().filter(p -> p.position().distanceTo(HallShape.MIDDLE) < 24).findFirst().ifPresent(p -> summon(w, HallShape.THRONE, p, seated(w)));
        }
        for (Hollow h : line) {
            Nine.on(h, HallShape.THRONE, 0.6);
            if (h.distanceToSqr(HallShape.THRONE) < 30) {
                sit(w, s, h);
            }
        }
        for (ServerPlayer p : w.players()) { // somebody asked them to look for a name
            if (!Realms.done(p, "hall_name") && p.blockPosition().distSqr(HallShape.NAMES) < 20) {
                Realms.mark(p, "hall_name");
                p.sendSystemMessage(Component.translatable(Realms.done(p, "side_ren") ? "dimension.ssbleach.crowded_hall.name.asked" : "dimension.ssbleach.crowded_hall.name").withStyle(ChatFormatting.LIGHT_PURPLE));
                p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 0.6f);
            }
        }
        s.setDirty();
    }

    private static void sit(ServerLevel w, NineState s, Hollow h) {
        h.discard();
        for (int n : new int[] {4, 3, 5, 2, 6, 1, 7, 0, 8}) {
            if ((s.bits >> n & 1) == 0) {
                s.bits |= 1 << n;
                BlockPos p = HallShape.seat(n);
                w.setBlock(p, ModBlocks.GREAT_CRYSTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                Vec3 at = Vec3.atCenterOf(p);
                w.sendParticles(Spark.glow(VIOLET, 2.6f), at.x, at.y, at.z, 40, 0.8, 0.8, 0.8, 0.1);
                w.playSound(null, at.x, at.y, at.z, Sounds.MASK_CRACK.get(), SoundSource.HOSTILE, 4, 0.5f);
                break;
            }
        }
        int n = Integer.bitCount(s.bits);
        w.players().forEach(p -> p.displayClientMessage(Component.translatable("dimension.ssbleach.crowded_hall.sat", n, SEATS).withStyle(ChatFormatting.RED), true));
    }

    private static void wave(ServerLevel w, int n, List<ServerPlayer> in) {
        int more = Math.max(0, in.size() - 1);
        float power = in.stream().map(Power::scale).max(Float::compare).orElse(2f);
        List<Vec3> mouths = HallShape.mouths();
        int walk = Math.min(16, 6 + n + 3 * more), keep = Math.min(6, 1 + n + more);
        for (int i = 0; i < walk + keep; i++) {
            Vec3 at = mouths.get(((n * 2) + i) % (n == 0 ? 2 : mouths.size())).add(w.random.nextGaussian() * 0.8, 0, w.random.nextGaussian() * 0.8);
            boolean guard = i >= walk;
            EntityType<? extends Hollow> type = guard ? (i % 2 == 0 ? ModEntities.PROWLER.get() : ModEntities.SKITTER.get()) : i % 5 == 4 ? ModEntities.COILER.get() : i % 3 == 1 ? ModEntities.SKITTER.get() : ModEntities.LESSER_HOLLOW.get();
            Hollow h = type.create(w);
            if (h == null) {
                continue;
            }
            h.moveTo(at.x, at.y, at.z, at.x < 0 ? -90 : 90, 0);
            if (guard) {
                h.finalizeSpawn(w, w.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null, null);
                h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(h.getMaxHealth() * power);
                h.setHealth(h.getMaxHealth());
                h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(h.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * (0.6 + 0.4 * power));
                if (!in.isEmpty()) {
                    h.setTarget(in.get(i % in.size()));
                }
            } else {
                Nine.walks(h, w, power);
            }
            w.addFreshEntity(h);
        }
        for (Vec3 at : n == 0 ? mouths.subList(0, 2) : mouths) {
            Nine.puff(w, at, VIOLET, 3);
        }
        w.playSound(null, 0, HallShape.FLOOR, 60, Sounds.HOLLOW_ROAR.get(), SoundSource.HOSTILE, 5, 0.6f);
        w.players().forEach(p -> p.displayClientMessage(Component.translatable("dimension.ssbleach.crowded_hall.wave", n + 1, WAVES), true));
    }

    private static void say(ServerLevel w, String key, Object... with) {
        w.players().forEach(p -> p.sendSystemMessage(Component.translatable(key, with).withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    /** Everybody goes back to wherever they were, and the seats are empty. */
    static void shut(ServerLevel w) {
        NineState s = NineState.of(w);
        w.getEntitiesOfClass(Hollow.class, WHOLE).forEach(h -> h.discard());
        for (int n = 0; n < SEATS; n++) {
            BlockPos p = HallShape.seat(n);
            w.getChunk(p);
            w.setBlock(p, ModBlocks.HUSH_STONE.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        s.stage = 0;
        s.bits = 0;
        s.beaten = false;
        s.quiet = 0;
        s.setDirty();
    }

    // ---- him

    public static boolean summon(ServerLevel w, Vec3 at, ServerPlayer sp, int fed) {
        if (!w.getEntitiesOfClass(Hitotsu.class, sp.getBoundingBox().inflate(120), Hitotsu::isAlive).isEmpty()) {
            return false;
        }
        Hitotsu k = ModEntities.HITOTSU.get().create(w);
        if (k == null) {
            return false;
        }
        k.moveTo(at.x, at.y, at.z, RoomShape.yaw(at, sp.position()), 0);
        k.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        k.rise(fed);
        k.setTarget(sp);
        w.addFreshEntity(k);
        w.players().stream().filter(p -> p.distanceToSqr(at) < 100 * 100).forEach(p -> p.sendSystemMessage(Component.translatable("entity.ssbleach.hitotsu.comes")));
        w.playSound(null, at.x, at.y, at.z, Sounds.HOLLOW_ROAR.get(), SoundSource.HOSTILE, 5, 0.5f);
        Nine.puff(w, at, VIOLET, 9);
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
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("hall").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            if (sp.level().dimension() == LEVEL) {
                Realms.goHome(sp);
                return 1;
            }
            Realms.rememberHome(sp);
            Ladder.invite(sp);
            return enter(sp) ? 1 : 0;
        })).then(Commands.literal("hitotsu").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            return summon(sp.serverLevel(), sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(8)), sp, 0) ? 1 : 0;
        })));
    }
}
