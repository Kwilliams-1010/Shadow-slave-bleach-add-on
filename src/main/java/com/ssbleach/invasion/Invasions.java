package com.ssbleach.invasion;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.squad.Missions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** When the sky opens, and over whom. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Invasions {
    /** How likely it is on a night when it could happen, how much likelier each quiet night makes the next, and how many nights are always quiet afterwards. */
    static final float CHANCE = 0.10f, QUIET = 0.05f, SURE = 0.6f;
    static final int NIGHTS = 3, DUSK = 13000, LATEST = 18000, FIFTH = 5;
    private static final String TAG = "ssbleach_invasion", K = Invasion.K;
    private static final List<Invasion> ALL = new ArrayList<>();
    static GameRules.Key<GameRules.BooleanValue> rule;

    private Invasions() {
    }

    /** /gamerule ssbleachInvasions false, for whoever would rather not. */
    public static void register() {
        rule = GameRules.register("ssbleachInvasions", GameRules.Category.SPAWNING, GameRules.BooleanValue.create(true));
    }

    static CompoundTag tag(ServerPlayer sp) {
        CompoundTag k = Realms.kept(sp);
        if (!k.contains(TAG)) {
            k.put(TAG, new CompoundTag());
        }
        return k.getCompound(TAG);
    }

    static List<Invasion> all() {
        return ALL;
    }

    /** One that this place is in, or null. */
    static Invasion at(ServerLevel w, Vec3 p, double r) {
        return ALL.stream().filter(i -> i.w == w && i.near(p, r)).findFirst().orElse(null);
    }

    static int tier(ServerPlayer sp) {
        return 1 + Math.min(3, Ladder.chapter(sp));
    }

    static Invasion.Kind kind(int tier, RandomSource r) {
        List<Invasion.Kind> can = Arrays.stream(Invasion.Kind.values()).filter(k -> k.least <= tier).toList();
        return can.get(r.nextInt(can.size()));
    }

    /** The ground where they stand, if it's any place for a fight: out in the open, and mostly dry. Otherwise null. */
    static Vec3 ground(ServerPlayer sp) {
        ServerLevel w = sp.serverLevel();
        BlockPos b = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.blockPosition());
        if (w.dimension() != Level.OVERWORLD || Math.abs(b.getY() - sp.getY()) > 14) {
            return null; // down a mine, they'd never know
        }
        int dry = 0;
        for (int i = 0; i < 8; i++) {
            BlockPos q = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.offset(Mth.floor(Math.cos(i * Math.PI / 4) * 10), 0, Mth.floor(Math.sin(i * Math.PI / 4) * 10)));
            dry += w.getFluidState(q.below()).isEmpty() && Math.abs(q.getY() - b.getY()) < 10 ? 1 : 0;
        }
        return dry < 5 ? null : Vec3.atBottomCenterOf(b);
    }

    /** @return what's wrong, or null if it has begun */
    static String start(ServerPlayer sp, Invasion.Kind kind, int tier, int warning) {
        if (sp.level().dimension() != Level.OVERWORLD) {
            return K + "no.realm";
        }
        if (at(sp.serverLevel(), sp.position(), 200) != null || Missions.fighting(sp.serverLevel(), sp.position(), 120)) {
            return K + "no.already";
        }
        if (sp.level().getDifficulty() == Difficulty.PEACEFUL) {
            return K + "no.peace";
        }
        Vec3 p = ground(sp);
        if (p == null) {
            return K + "no.ground";
        }
        Invasion i = new Invasion(sp, kind, tier, p, warning);
        ALL.add(i);
        i.begin();
        CompoundTag t = tag(sp);
        t.remove("due");
        t.putInt("quiet", 0);
        t.putLong("last", night(sp));
        return null;
    }

    static void won(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        t.putInt("won", t.getInt("won") + 1);
        Realms.mark(sp, "invasion");
        if (t.getInt("won") >= FIFTH) {
            Realms.mark(sp, "invasions");
        }
    }

    // ---- by itself

    private static long night(ServerPlayer sp) {
        return sp.serverLevel().getDayTime() / 24000;
    }

    private static boolean pinned(ServerPlayer sp) {
        return sp.getInventory().contains(new net.minecraft.world.item.ItemStack(ModItems.SKY_PIN.get()));
    }

    /** @param luck from 0 to 1, and lower is worse */
    static boolean roll(ServerPlayer sp, float luck) {
        CompoundTag t = tag(sp);
        long night = night(sp);
        if (t.getLong("rolled") == night + 1) {
            return false;
        }
        t.putLong("rolled", night + 1);
        t.remove("due");
        if (t.contains("last") && night >= t.getLong("last") && night - t.getLong("last") <= NIGHTS) {
            return false;
        }
        if (luck >= Math.min(SURE, CHANCE + QUIET * t.getInt("quiet"))) {
            t.putInt("quiet", t.getInt("quiet") + 1);
            return false;
        }
        t.putLong("due", sp.serverLevel().getGameTime() + 200 + sp.getRandom().nextInt(2400));
        return true;
    }

    static void look(ServerPlayer sp) {
        ServerLevel w = sp.serverLevel();
        long hour = w.getDayTime() % 24000;
        if (w.dimension() != Level.OVERWORLD || sp.isCreative() || sp.isSpectator() || !sp.isAlive() || !Realms.done(sp, "named") || hour < DUSK || hour > LATEST || w.getDifficulty() == Difficulty.PEACEFUL
                || !w.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || rule != null && !w.getGameRules().getBoolean(rule) || pinned(sp)) {
            return;
        }
        roll(sp, sp.getRandom().nextFloat());
        CompoundTag t = tag(sp);
        if (t.contains("due") && w.getGameTime() >= t.getLong("due") && !sp.isSleeping()) {
            int tier = tier(sp);
            start(sp, kind(tier, sp.getRandom()), tier, Invasion.WARNING); // if this is no place for it, it looks again until midnight
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.tickCount % 100 == 37) {
            look(sp);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !ALL.isEmpty()) {
            for (Invasion i : List.copyOf(ALL)) {
                if (ALL.contains(i) && !i.go()) {
                    end(i);
                }
            }
        }
    }

    static void end(Invasion i) {
        ALL.remove(i);
        i.over();
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        List.copyOf(ALL).forEach(Invasions::end); // or they'd be standing about when the world opens again
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity().getPersistentData().getBoolean(Invasion.FALLS)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && at(sp.serverLevel(), sp.position(), Invasion.FAR) != null) {
            e.setResult(net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_SAFE);
        }
    }

    // ---- by asking

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("invasion").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            Invasion i = at(sp.serverLevel(), sp.position(), Invasion.FAR);
            sp.sendSystemMessage(i == null ? Component.translatable(K + "none", tag(sp).getInt("won")) : Component.translatable(K + "bar", Component.translatable(i.kind.key()), i.wave, i.waves));
            return 1;
        }).then(Commands.literal("start").requires(s -> s.hasPermission(2)).executes(c -> begin(c.getSource().getPlayerOrException(), "any", 0))
                .then(Commands.argument("kind", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.stream.Stream.of("any"), Arrays.stream(Invasion.Kind.values()).map(k -> k.name().toLowerCase(Locale.ROOT))), b))
                        .executes(c -> begin(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "kind"), 0))
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 4)).executes(c -> begin(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "kind"), IntegerArgumentType.getInteger(c, "level"))))))
                .then(Commands.literal("stop").requires(s -> s.hasPermission(2)).executes(c -> {
                    int n = ALL.size();
                    List.copyOf(ALL).forEach(Invasions::end);
                    c.getSource().sendSuccess(() -> Component.translatable(K + "stopped", n), true);
                    return n;
                }))));
    }

    private static int begin(ServerPlayer sp, String kind, int tier) {
        int t = tier == 0 ? tier(sp) : tier;
        Invasion.Kind k = Arrays.stream(Invasion.Kind.values()).filter(x -> x.name().equalsIgnoreCase(kind)).findFirst().orElseGet(() -> kind(t, sp.getRandom()));
        String wrong = start(sp, k, t, 200);
        if (wrong != null) {
            sp.sendSystemMessage(Component.translatable(wrong).withStyle(ChatFormatting.RED));
        }
        return wrong == null ? 1 : 0;
    }
}
