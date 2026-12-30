package com.ssbleach.rematch;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.item.ModItems;
import com.ssbleach.item.RememberingGlass;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Realms;
import com.ssbleach.squad.Squads;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Everyone you've beaten, again. Each time, the way you remember them is a little worse than they were. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Rematches {
    public static final int LEVELS = 5, FALLS = 3;
    static final double NEAR = 96;
    static final String K = "rematch.ssbleach.";
    private static final String TAG = "ssbleach_rematch", GIVEN = "glass";

    private Rematches() {
    }

    public static float cost(int level) {
        return RememberingGlass.COST + 10 * (level - 1);
    }

    /** How much more there is of them, and how much harder they hit. */
    public static float more(int level) {
        return 1 + 0.3f * (level - 1);
    }

    public static float harder(int level) {
        return 1 + 0.18f * (level - 1);
    }

    // ---- what's remembered about somebody

    static CompoundTag tag(ServerPlayer sp) {
        CompoundTag k = Realms.kept(sp);
        if (!k.contains(TAG)) {
            k.put(TAG, new CompoundTag());
        }
        return k.getCompound(TAG);
    }

    public static int best(ServerPlayer sp, int boss) {
        return tag(sp).getInt("best_" + boss);
    }

    /** The highest they can choose: one past the best, once it has been beaten at all. */
    public static int open(ServerPlayer sp, int boss) {
        return Realms.done(sp, RememberingGlass.ALL.get(boss)[0]) ? Math.min(LEVELS, best(sp, boss) + 1) : 0;
    }

    /** For their screen: for each boss, the best level and the highest open, and then the quickest time at each level, in ticks. */
    public static int[] look(ServerPlayer sp) {
        int n = RememberingGlass.ALL.size();
        int[] v = new int[n * (2 + LEVELS)];
        for (int k = 0; k < n; k++) {
            v[k * (2 + LEVELS)] = best(sp, k);
            v[k * (2 + LEVELS) + 1] = open(sp, k);
            for (int t = 1; t <= LEVELS; t++) {
                v[k * (2 + LEVELS) + 1 + t] = tag(sp).getInt("time_" + k + "_" + t);
            }
        }
        return v;
    }

    /** An operator's word that they've beaten every boss this far. 0 takes it back. */
    public static void grant(ServerPlayer sp, int level) {
        for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
            if (level > 0) {
                Realms.mark(sp, RememberingGlass.ALL.get(k)[0]);
            }
            int was = best(sp, k);
            tag(sp).putInt("best_" + k, level);
            for (int l : new int[] {Lessons.FIRST, Lessons.SECOND}) {
                if (was < l && level >= l) {
                    Lessons.learned(sp, k, l);
                }
            }
        }
        Lessons.apply(sp); // and whatever they'd learned goes with it, if it's been taken back
        if (level > 0) {
            glass(sp, true);
        }
    }

    /** The glass, if they haven't one. @param again even if they've had one before */
    public static void glass(ServerPlayer sp, boolean again) {
        if (tag(sp).getBoolean(GIVEN) && !again || sp.getInventory().hasAnyOf(java.util.Set.of(ModItems.REMEMBERING_GLASS.get()))) {
            return;
        }
        tag(sp).putBoolean(GIVEN, true);
        Squads.give(sp, ModItems.REMEMBERING_GLASS.get(), 1);
        sp.sendSystemMessage(Component.translatable(K + "glass").withStyle(ChatFormatting.AQUA));
    }

    // ---- which of them is one

    private static CompoundTag on(Entity m) {
        return m.getPersistentData().getCompound(TAG);
    }

    /** 0 if it isn't one. */
    public static int level(Entity m) {
        return m.getPersistentData().contains(TAG) ? on(m).getInt("level") : 0;
    }

    static int which(Entity m) {
        String id = EntityType.getKey(m.getType()).toString();
        for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
            if (id.equals(SsBleach.ID + ":" + RememberingGlass.ALL.get(k)[1])) {
                return k;
            }
        }
        return -1;
    }

    // ---- how it begins

    /** Somebody has chosen, on their screen. */
    public static void choose(ServerPlayer sp, int boss, int level) {
        if (boss < 0 || boss >= RememberingGlass.ALL.size() || level < 1 || level > open(sp, boss) || !sp.isAlive() || sp.isSpectator()) {
            return;
        }
        if (!sp.getInventory().hasAnyOf(java.util.Set.of(ModItems.REMEMBERING_GLASS.get()))) {
            return;
        }
        String no = sp.getCooldowns().isOnCooldown(ModItems.REMEMBERING_GLASS.get()) ? "item.ssbleach.remembering_glass.rests" : RememberingGlass.refuses(sp, cost(level));
        if (no == null && !start(sp, boss, level)) {
            no = "item.ssbleach.remembering_glass.busy";
        }
        if (no != null) {
            sp.displayClientMessage(Component.translatable(no, (int) cost(level)), true);
            return;
        }
        if (!sp.isCreative()) {
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - cost(level));
        }
        RememberingGlass.broke(sp);
    }

    static boolean start(ServerPlayer sp, int boss, int level) {
        if (!RememberingGlass.recall(sp, boss)) {
            return false;
        }
        for (Hollow m : sp.serverLevel().getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(120), Mob::isAlive)) {
            if (which(m) == boss) {
                make(m, sp, level);
                return true;
            }
        }
        return false;
    }

    private static void make(Hollow m, ServerPlayer sp, int level) {
        CompoundTag t = new CompoundTag();
        t.putInt("level", level);
        t.putUUID("owner", sp.getUUID());
        t.putLong("began", sp.level().getGameTime());
        t.putInt("falls", FALLS);
        m.getPersistentData().put(TAG, t);
        var hits = m.getAttribute(Attributes.ATTACK_DAMAGE);
        hits.setBaseValue(hits.getBaseValue() * harder(level));
        title(m, level);
        for (ServerPlayer p : near(m)) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(K + "level." + level).withStyle(ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(m.getType().getDescription().copy().withStyle(s -> s.withColor(color(level)))));
            if (level > 1) {
                p.sendSystemMessage(Component.translatable(K + "falls", FALLS).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** It says which one it is over its health. The first part has to stay as it is: the music goes by it. */
    static void title(Hollow m, int level) {
        var bar = m.bossBar();
        if (bar != null && level > 1) {
            bar.setName(m.getType().getDescription().copy().append(Component.literal("  " + "I".repeat(level == 4 || level == 5 ? 0 : level) + (level == 4 ? "IV" : level == 5 ? "V" : "")).withStyle(s -> s.withColor(color(level)))));
        }
    }

    public static int color(int level) {
        return new int[] {0xBFD4FF, 0xBFD4FF, 0x9FE0B0, 0xF2D68A, 0xFF9A5C, 0xFF5A6A}[Mth.clamp(level, 0, LEVELS)];
    }

    static List<ServerPlayer> near(Entity m) {
        return ((ServerLevel) m.level()).players().stream().filter(p -> !p.isSpectator() && p.distanceToSqr(m) < NEAR * NEAR).toList();
    }

    // ---- how it ends

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel w) || e.isCanceled()) {
            return;
        }
        if (e.getEntity() instanceof ServerPlayer p) {
            for (Hollow m : w.getEntitiesOfClass(Hollow.class, p.getBoundingBox().inflate(NEAR), x -> x.isAlive() && level(x) > 1)) {
                fell(m, p);
            }
        } else if (e.getEntity() instanceof Hollow m && which(m) >= 0) {
            beaten(m);
        }
    }

    /** Toi never lets anybody get as far as killing it, so it says so itself. */
    public static void beaten(Mob m) {
        CompoundTag t = m.getPersistentData();
        if (t.getBoolean("ssbleach_beaten")) {
            return;
        }
        t.putBoolean("ssbleach_beaten", true);
        int k = which(m), level = level(m);
        for (ServerPlayer p : near(m)) {
            if (com.ssbleach.hollow.Study.fought(m, p)) {
                com.ssbleach.kin.Evolution.beaten(p, k, level);
                com.ssbleach.zanpakuto.Forms.felled(p);
                if (level > 0) {
                    won(p, k, level, (int) (m.level().getGameTime() - on(m).getLong("began")));
                } else {
                    glass(p, false);
                }
            }
        }
    }

    static void won(ServerPlayer p, int k, int level, int ticks) {
        CompoundTag t = tag(p);
        int best = best(p, k);
        boolean first = level == best + 1; // somebody who came along to help is paid, but has to climb for themselves
        String time = "time_" + k + "_" + level;
        boolean quicker = t.getInt(time) == 0 || ticks < t.getInt(time);
        if (level <= best + 1 && quicker) {
            t.putInt(time, ticks);
        }
        if (first) {
            t.putInt("best_" + k, level);
        }
        Component name = Component.translatable("entity.ssbleach." + RememberingGlass.ALL.get(k)[1]);
        p.sendSystemMessage(Component.translatable(K + (first ? "won.first" : "won"), name, Component.translatable(K + "level." + level), clock(ticks)).withStyle(s -> s.withColor(color(level))));
        if (!first && quicker && level <= best) {
            p.sendSystemMessage(Component.translatable(K + "quicker").withStyle(ChatFormatting.AQUA));
        }
        int twice = first ? 2 : 1;
        Squads.give(p, ModItems.MASK_SHARD.get(), 5 * level * twice);
        Squads.give(p, ModItems.REISHI_DUST.get(), 6 * level * twice);
        if (first && level >= 2) {
            Squads.give(p, level % 2 == 0 ? ModItems.GRAIN_OF_ZERO.get() : ModItems.INTACT_MASK.get(), level % 2 == 0 ? 1 : 3);
        }
        p.giveExperiencePoints(80 * level);
        if (Squads.of(p) != null) {
            Squads.honour(p, 6 + 6 * level);
        }
        if (first && (level == Lessons.FIRST || level == Lessons.SECOND)) {
            Lessons.learned(p, k, level);
        }
        if (level >= 2) {
            Realms.mark(p, "rematch");
        }
        if (level == LEVELS) {
            Realms.mark(p, "rematch_worst");
        }
        if (java.util.stream.IntStream.range(0, RememberingGlass.ALL.size()).allMatch(i -> best(p, i) >= Lessons.FIRST)) {
            Realms.mark(p, "rematch_all");
        }
        p.playNotifySound(Sounds.MISSION_DONE.get(), SoundSource.PLAYERS, 1, 1);
        if (first && level < LEVELS) {
            p.sendSystemMessage(Component.translatable(K + "next", Component.translatable(K + "level." + (level + 1))).withStyle(ChatFormatting.GRAY));
        }
    }

    public static String clock(int ticks) {
        int s = ticks / 20;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    private static void fell(Hollow m, ServerPlayer who) {
        CompoundTag t = on(m);
        int left = t.getInt("falls") - 1;
        t.putInt("falls", left);
        for (ServerPlayer p : near(m)) {
            p.sendSystemMessage(Component.translatable(K + (left > 0 ? "fell" : "enough"), who.getDisplayName(), left).withStyle(left > 0 ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
        if (left <= 0) {
            leave(m);
        }
    }

    static void leave(Hollow m) {
        ServerLevel w = (ServerLevel) m.level();
        for (ServerPlayer p : near(m)) {
            com.ssbleach.palace.Voice.giveBack(p);
        }
        w.sendParticles(Spark.glow(0xBFD4FF, 3), m.getX(), m.getY(0.5), m.getZ(), 60, m.getBbWidth() * 0.6, m.getBbHeight() * 0.4, m.getBbWidth() * 0.6, 0.06);
        w.playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3, 0.5f);
        m.discard();
    }

    // ---- by asking

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("rematch").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
                int b = best(sp, k);
                sp.sendSystemMessage(Component.translatable("entity.ssbleach." + RememberingGlass.ALL.get(k)[1]).append(": " + b + " / " + LEVELS + (b > 0 ? "  (" + clock(tag(sp).getInt("time_" + k + "_" + b)) + ")" : "")).withStyle(s -> s.withColor(color(b))));
            }
            return 1;
        }).then(Commands.literal("open").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
                Realms.mark(sp, RememberingGlass.ALL.get(k)[0]);
                tag(sp).putInt("best_" + k, Math.max(best(sp, k), LEVELS - 1));
            }
            glass(sp, true);
            Net.glass(sp, look(sp));
            return 1;
        })).then(Commands.literal("start").requires(s -> s.hasPermission(2)).then(Commands.argument("boss", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(RememberingGlass.ALL.stream().map(a -> a[1]), b))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, LEVELS)).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    String who = StringArgumentType.getString(c, "boss");
                    for (int k = 0; k < RememberingGlass.ALL.size(); k++) {
                        if (RememberingGlass.ALL.get(k)[1].equals(who)) {
                            boolean ok = start(sp, k, IntegerArgumentType.getInteger(c, "level"));
                            if (!ok) {
                                sp.sendSystemMessage(Component.translatable("item.ssbleach.remembering_glass.busy"));
                            }
                            return ok ? 1 : 0;
                        }
                    }
                    return 0;
                }))))));
    }
}
