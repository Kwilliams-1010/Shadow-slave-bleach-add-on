package com.ssbleach.palace;

import com.ssbleach.fx.Sounds;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Murmur;
import com.ssbleach.hollow.Reflection;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.item.ModItems;
import com.ssbleach.palace.Skyhold.Isle;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The five trials. Each island runs one at a time, for everybody standing on it when it starts. */
public final class Trials {
    public static final String SPRINGS = "springs", FEAST = "feast", FORGE = "forge", LOOM = "loom", QUIET = "quiet";
    public static final List<String> ALL = List.of(SPRINGS, FEAST, FORGE, LOOM, QUIET);
    /** Ticks: a fever's grip and what's left after it, the pot, the climb, and the longest anything may take. */
    static final int GRIP_EVERY = 260, GRIP = 170, POT = 1700, CLIMB = 3600, LONGEST = 7200;
    static final int WANTED = 6, WAVES = 3;
    /** One of the three sets of cloth is always away. */
    static final int TURN = 60, WARN = 18;

    private static final class Run {
        final Isle isle;
        final Set<UUID> who = new HashSet<>();
        final List<Mob> mobs = new ArrayList<>();
        /** What has hold of each player: 1 is fever, 2 is frost. */
        final Map<UUID, Integer> grip = new HashMap<>(), soaked = new HashMap<>();
        final Set<BlockPos> full = new HashSet<>();
        final Map<UUID, Integer> best = new HashMap<>();
        int ticks, wave, rest = 60, found;

        Run(Isle isle) {
            this.isle = isle;
        }
    }

    private static final Map<Isle, Run> NOW = new EnumMap<>(Isle.class);

    private Trials() {
    }

    public static String flag(Isle i) {
        return ALL.get(i.ordinal());
    }

    public static int passed(ServerPlayer sp) {
        return (int) ALL.stream().filter(f -> Realms.done(sp, f)).count();
    }

    static boolean running(Isle i) {
        return NOW.containsKey(i);
    }

    static void clear() {
        NOW.clear();
    }

    private static Component line(Isle i, String what, Object... with) {
        return Component.translatable("trial.ssbleach." + flag(i) + "." + what, with);
    }

    private static List<ServerPlayer> players(ServerLevel w, Run r) {
        return w.players().stream().filter(p -> r.who.contains(p.getUUID())).toList();
    }

    /** @return why not, or null once it has begun */
    public static Component begin(ServerPlayer sp, Isle i) {
        ServerLevel w = sp.serverLevel();
        if (w.dimension() != Palace.LEVEL || !i.holds(sp.position())) {
            return Component.translatable("trial.ssbleach.not_here");
        }
        if (running(i)) {
            return Component.translatable("trial.ssbleach.busy");
        }
        if (w.getDifficulty() == Difficulty.PEACEFUL && i != Isle.FEAST && i != Isle.LOOM) {
            return Component.translatable("trial.ssbleach.peaceful");
        }
        if (i == Isle.FORGE && sp.getMainHandItem().isEmpty()) {
            return line(i, "empty_handed");
        }
        Run r = new Run(i);
        for (ServerPlayer p : w.players()) {
            if (p.isAlive() && !p.isSpectator() && i.holds(p.position())) {
                r.who.add(p.getUUID());
                p.closeContainer();
                p.sendSystemMessage(line(i, "begins").copy().withStyle(ChatFormatting.GOLD));
            }
        }
        NOW.put(i, r);
        w.playSound(null, BlockPos.containing(i.middle()), Sounds.GONG.get(), SoundSource.BLOCKS, 4, Sounds.near(1.2f));
        switch (i) {
            case FEAST -> fill(w, r);
            case FORGE -> reflect(w, r);
            case QUIET -> players(w, r).forEach(p -> Voice.seal(p, true));
            default -> { }
        }
        return null;
    }

    static void tick(ServerLevel w) {
        for (Run r : List.copyOf(NOW.values())) {
            r.ticks++;
            r.who.removeIf(id -> !(w.getPlayerByUUID(id) instanceof ServerPlayer p) || !p.isAlive() || !r.isle.holds(p.position()) && p.getY() > r.isle.y - 6 || p.isSpectator());
            if (r.who.isEmpty() || r.ticks > LONGEST) {
                end(w, r, false);
                continue;
            }
            switch (r.isle) {
                case SPRINGS -> springs(w, r);
                case FEAST -> feast(w, r);
                case FORGE -> forge(w, r);
                case LOOM -> loom(w, r);
                case QUIET -> hush(w, r);
            }
        }
    }

    private static void end(ServerLevel w, Run r, boolean won) {
        NOW.remove(r.isle, r);
        r.mobs.forEach(m -> {
            if (m.isAlive()) {
                w.sendParticles(Spark.glow(0xFFE2A0, 3), m.getX(), m.getY() + 1, m.getZ(), 16, 0.4, 0.8, 0.4, 0.05);
                m.discard();
            }
        });
        for (BlockPos p : r.full) {
            if (w.getBlockState(p).is(ModBlocks.FEAST_BASKET.get())) {
                w.removeBlock(p, false);
            }
        }
        if (r.isle == Isle.LOOM) {
            Skyhold.cloths().forEach(s -> lay(w, s, null));
        }
        // the seal comes off everyone, even somebody who died or walked out
        if (r.isle == Isle.QUIET) {
            w.getServer().getPlayerList().getPlayers().forEach(p -> Voice.seal(p, false));
        }
        for (ServerPlayer p : players(w, r)) {
            if (!won) {
                p.sendSystemMessage(line(r.isle, "lost").copy().withStyle(ChatFormatting.GRAY));
                continue;
            }
            pass(p, r.isle);
        }
        w.playSound(null, BlockPos.containing(r.isle.middle()), won ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 3, 1);
    }

    /** Everything that comes with passing one, whether it's the first time or not. */
    static void pass(ServerPlayer p, Isle i) {
        boolean first = !Realms.done(p, flag(i));
        Realms.mark(p, flag(i));
        p.sendSystemMessage(line(i, first ? "won" : "won_again").copy().withStyle(ChatFormatting.GOLD));
        Voice.feed(p);
        p.setHealth(p.getMaxHealth());
        if (first && i == Isle.LOOM) {
            give(p, new ItemStack(ModItems.CLOAK_OF_THREADS.get()));
        }
        if (first && i == Isle.FORGE) {
            ZanpakutoItem.finishAll(p);
        }
        if (first && passed(p) == ALL.size()) {
            p.sendSystemMessage(Component.translatable("trial.ssbleach.all").withStyle(ChatFormatting.GOLD));
        } else if (first) {
            p.sendSystemMessage(Component.translatable("trial.ssbleach.left", ALL.size() - passed(p)));
        }
    }

    static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    // ---- helpers

    private static boolean quiet(Run r) {
        r.mobs.removeIf(m -> !m.isAlive());
        return r.mobs.isEmpty();
    }

    private static void murmur(ServerLevel w, Run r, Vec3 at, int size) {
        Murmur m = ModEntities.MURMUR.get().create(w);
        if (m == null) {
            return;
        }
        m.moveTo(at.x, at.y, at.z, w.random.nextFloat() * 360, 0);
        m.size(size);
        m.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
        m.called(r.mobs);
        w.addFreshEntity(m);
        r.mobs.add(m);
        players(w, r).stream().findAny().ifPresent(m::setTarget);
        w.sendParticles(Spark.glow(0xFFF2D8, 3), at.x, at.y + 1.4, at.z, 16, 0.4, 0.8, 0.4, 0.04);
    }

    private static Vec3 ring(Run r, double far, double a) {
        return r.isle.middle().add(Math.cos(a) * far, 0, Math.sin(a) * far);
    }

    private static void bar(ServerLevel w, Run r, Component c) {
        players(w, r).forEach(p -> p.displayClientMessage(c, true));
    }

    // ---- the springs: three waves, and the steam takes hold of you

    private static void springs(ServerLevel w, Run r) {
        if (quiet(r) && --r.rest <= 0) {
            if (r.wave == WAVES) {
                end(w, r, true);
                return;
            }
            r.wave++;
            r.rest = 60;
            int n = 2 + r.wave + r.who.size();
            for (int k = 0; k < n; k++) {
                murmur(w, r, ring(r, 6.8, k * Math.PI * 2 / n + r.wave), k == 0 && r.wave == WAVES ? 3 : k % 2 == 0 ? 2 : 1);
            }
            bar(w, r, line(r.isle, "wave", r.wave, WAVES));
        }
        for (ServerPlayer p : players(w, r)) {
            int g = r.grip.getOrDefault(p.getUUID(), 0);
            if (g == 0) {
                if (r.ticks % GRIP_EVERY == 100) {
                    g = w.random.nextBoolean() ? 1 : 2;
                    r.grip.put(p.getUUID(), g);
                    r.best.put(p.getUUID(), r.ticks);
                    r.soaked.put(p.getUUID(), 0);
                    p.displayClientMessage(line(r.isle, g == 1 ? "fever" : "frost"), true);
                    p.playNotifySound(g == 1 ? SoundEvents.FIRE_AMBIENT : SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.5f, 1);
                }
                continue;
            }
            BlockState in = w.getBlockState(BlockPos.containing(p.getX(), p.getY() + 0.1, p.getZ()));
            boolean right = in.getBlock() instanceof Spring s && s.hot == (g == 2);
            int soak = right ? r.soaked.merge(p.getUUID(), 1, Integer::sum) : r.soaked.getOrDefault(p.getUUID(), 0), held = r.ticks - r.best.get(p.getUUID());
            int color = g == 1 ? 0xFF7A3C : 0x9CDCFF;
            if (r.ticks % 3 == 0) {
                w.sendParticles(Spark.glow(color, 1.3f), p.getX(), p.getY() + 1, p.getZ(), 2, 0.35, 0.6, 0.35, 0.02);
            }
            if (soak >= 15) {
                r.grip.remove(p.getUUID());
                p.displayClientMessage(line(r.isle, "eased"), true);
                p.heal(6);
                w.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 1, 1.3f);
            } else if (held > GRIP && held % 20 == 0) {
                p.invulnerableTime = 0;
                p.hurt(g == 1 ? w.damageSources().onFire() : w.damageSources().freeze(), Math.max(3, p.getMaxHealth() * 0.09f));
            } else if (held % 20 == 0) {
                p.displayClientMessage(line(r.isle, g == 1 ? "fever" : "frost"), true);
            }
        }
    }

    // ---- the feast: six baskets off the roofs before the pot boils over

    private static void fill(ServerLevel w, Run r) {
        List<BlockPos> all = new ArrayList<>(Skyhold.baskets());
        Collections.shuffle(all, new java.util.Random(w.random.nextLong()));
        // never all on the ground: at least four of the six are up on a roof
        List<BlockPos> up = all.stream().filter(p -> p.getY() > r.isle.y).limit(4).toList();
        r.full.addAll(up);
        all.stream().filter(p -> !up.contains(p)).limit(WANTED - up.size()).forEach(r.full::add);
        for (BlockPos p : r.full) {
            w.getChunk(p);
            w.setBlock(p, ModBlocks.FEAST_BASKET.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    static void basket(ServerPlayer sp, BlockPos pos) {
        Run r = NOW.get(Isle.FEAST);
        if (r == null || !r.who.contains(sp.getUUID()) || !r.full.remove(pos)) {
            return;
        }
        sp.serverLevel().removeBlock(pos, false);
        r.found++;
        sp.serverLevel().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1, 0.8f);
        bar(sp.serverLevel(), r, line(r.isle, r.full.isEmpty() ? "back" : "found", r.found, WANTED));
    }

    private static void feast(ServerLevel w, Run r) {
        int left = POT - r.ticks;
        for (BlockPos p : r.full) {
            if (r.ticks % 10 == 0) {
                w.sendParticles(Spark.glow(0xFFD678, 1.8f), p.getX() + 0.5, p.getY() + 1.4 + (r.ticks % 40) * 0.05, p.getZ() + 0.5, 3, 0.1, 0.3, 0.1, 0.01);
            }
        }
        if (r.full.isEmpty() && players(w, r).stream().anyMatch(p -> p.position().distanceTo(r.isle.middle()) < 5)) {
            end(w, r, true);
        } else if (left <= 0) {
            end(w, r, false);
        } else if (r.ticks % 20 == 0) {
            bar(w, r, line(r.isle, r.full.isEmpty() ? "hurry" : "time", left / 20, r.found, WANTED));
            if (left <= 200) {
                w.playSound(null, BlockPos.containing(r.isle.middle()), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 4, 1.4f);
            }
        }
    }

    // ---- the forge: whatever you're holding, and somebody who knows how to use it

    private static void reflect(ServerLevel w, Run r) {
        for (ServerPlayer p : players(w, r)) {
            Reflection m = ModEntities.REFLECTION.get().create(w);
            if (m == null) {
                return;
            }
            Vec3 at = ring(r, 9, r.mobs.size() * 1.3 + Math.PI);
            m.moveTo(at.x, at.y, at.z, 0, 0);
            m.copy(p);
            m.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
            m.setTarget(p);
            w.addFreshEntity(m);
            r.mobs.add(m);
        }
    }

    private static void forge(ServerLevel w, Run r) {
        if (quiet(r)) {
            end(w, r, true);
        }
    }

    // ---- the loom: climb it before it winds you in

    /** What a sheet should look like now, or null when it's been drawn in. */
    private static BlockState sheet(int k, int ticks) {
        int set = k % 3, turn = ticks / TURN % 3, into = ticks % TURN;
        if (set == turn) {
            return null;
        }
        boolean next = set == (turn + 1) % 3 && into >= TURN - WARN;
        return ModBlocks.LOOM_CLOTH.get().defaultBlockState().setValue(Cloth.THIN, next);
    }

    private static void lay(ServerLevel w, List<BlockPos> step, BlockState s) {
        for (BlockPos p : step) {
            BlockState is = w.getBlockState(p), want = s == null ? Blocks.AIR.defaultBlockState() : s;
            if (is != want && (is.isAir() || is.is(ModBlocks.LOOM_CLOTH.get()))) {
                w.setBlock(p, want, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void loom(ServerLevel w, Run r) {
        var all = Skyhold.cloths();
        if (r.ticks == 1 || r.ticks % TURN == 0 || r.ticks % TURN == TURN - WARN) {
            for (int k = 0; k < all.size(); k++) {
                lay(w, all.get(k), sheet(k, r.ticks));
            }
            Vec3 c = r.isle.middle();
            players(w, r).forEach(p -> p.playNotifySound(r.ticks % TURN == 0 ? SoundEvents.WOOL_BREAK : SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 1, r.ticks % TURN == 0 ? 0.7f : 1.6f));
        }
        for (ServerPlayer p : players(w, r)) {
            p.resetFallDistance(); // the threads catch you, however far it is
            if (p.getAbilities().flying && !p.isCreative()) {
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            }
            if (p.getY() >= Skyhold.loomTop() - 0.1 && p.position().multiply(1, 0, 1).distanceTo(r.isle.middle().multiply(1, 0, 1)) < 5.5) {
                r.who.retainAll(Set.of(p.getUUID())); // only somebody who made it to the top
                r.who.addAll(w.players().stream().filter(q -> q.getY() > Skyhold.loomTop() - 6 && r.isle.holds(q.position())).map(ServerPlayer::getUUID).toList());
                end(w, r, true);
                return;
            }
        }
        if (r.ticks > CLIMB) {
            end(w, r, false);
        } else if (r.ticks % 40 == 0) {
            int left = (CLIMB - r.ticks) / 20;
            for (ServerPlayer p : players(w, r)) {
                p.displayClientMessage(line(r.isle, "time", left, Math.max(0, (int) (Skyhold.loomTop() - p.getY()))), true);
            }
        }
    }

    // ---- the quiet room: nothing but what's in your hands

    private static void hush(ServerLevel w, Run r) {
        players(w, r).forEach(p -> Voice.seal(p, true));
        if (quiet(r) && --r.rest <= 0) {
            if (r.wave == WAVES) {
                end(w, r, true);
                return;
            }
            r.wave++;
            r.rest = 70;
            int n = r.wave + r.who.size();
            for (int k = 0; k < n; k++) {
                double a = k * Math.PI * 2 / n + 0.6;
                murmur(w, r, ring(r, 8.5, a), r.wave == 1 ? 2 : k == 0 ? 3 : 2);
            }
            bar(w, r, line(r.isle, "wave", r.wave, WAVES));
        }
    }

    /** For tests and for the command: how many are fighting, and in which wave. */
    static int[] look(Isle i) {
        Run r = NOW.get(i);
        return r == null ? null : new int[] {r.wave, r.mobs.size(), r.full.size(), r.ticks};
    }

    static List<Mob> mobs(Isle i) {
        Run r = NOW.get(i);
        return r == null ? List.of() : List.copyOf(r.mobs);
    }

    static Set<BlockPos> full(Isle i) {
        Run r = NOW.get(i);
        return r == null ? Set.of() : Set.copyOf(r.full);
    }

    static void hurry(Isle i, int by) {
        Run r = NOW.get(i);
        if (r != null) {
            r.ticks += by;
        }
    }
}
