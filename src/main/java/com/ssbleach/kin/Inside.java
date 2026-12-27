package com.ssbleach.kin;

import com.mojang.math.Transformation;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The still water inside somebody's own sword. Each person gets their own, and nobody who loses in there is really hurt. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Inside {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("still_water"));
    /** The floor, how big the island and the water are, how far away the door is, and how far apart two people's are. */
    static final int Y = 64, ISLAND = 13, WATER = 44, DOOR = 19, APART = 512, SWORDS = 9;
    static final int LONGEST = 14400, REST = 600;
    /** Which rank it takes: Ascended. */
    static final int RANK = 2;
    /** Not yet a way, one that needs a higher rank, and one that's open. */
    public static final int NONE = 0, LATER = 1, OPEN = 2;
    private static final Set<ResourceLocation> FROM = Set.of(Level.OVERWORLD.location(), SsBleach.id("seireitei"), SsBleach.id("hueco_mundo"), SsBleach.id("menos_forest"));
    private static final String BACK = "inside_from", RESTING = "inside_rest";

    private static final class Run {
        final int slot;
        final Kin was;
        Within it;
        final List<Entity> swords = new java.util.ArrayList<>();
        int ticks, won;
        boolean lost;

        Run(int slot, Kin was) {
            this.slot = slot;
            this.was = was;
        }

        void clear() {
            if (it != null) {
                it.discard();
            }
            swords.forEach(Entity::discard);
        }
    }

    private static final Map<UUID, Run> NOW = new HashMap<>();

    private Inside() {
    }

    // ---- the way in

    public static int way(ServerPlayer sp) {
        Kin k = Kindred.of(sp);
        return k != Kin.HOLLOW && k != Kin.REAPER ? NONE : com.ssbleach.combat.Power.steps(sp) < RANK ? LATER : OPEN;
    }

    /** @return why not, or null once they're in */
    public static Component begin(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        CompoundTag t = Kindred.tag(sp);
        if (w == null || way(sp) == NONE) {
            return Component.translatable("within.ssbleach.nobody");
        }
        if (way(sp) == LATER) {
            return Component.translatable("within.ssbleach.later");
        }
        if (!FROM.contains(sp.level().dimension().location()) || !sp.isAlive() || sp.isPassenger()) {
            return Component.translatable("within.ssbleach.not_here");
        }
        if (!sp.onGround() && !sp.isInWater() && !sp.isCreative()) { // they come back to exactly where they left
            return Component.translatable("within.ssbleach.footing");
        }
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return Component.translatable("trial.ssbleach.peaceful");
        }
        long left = t.getLong(RESTING) - sp.server.overworld().getGameTime();
        if (left > 0) {
            return Component.translatable("within.ssbleach.resting", (left + 19) / 20);
        }
        if (!sp.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(16), m -> m.getTarget() == sp).isEmpty()) {
            return Component.translatable("within.ssbleach.fighting");
        }
        CompoundTag b = new CompoundTag();
        b.putString("dim", sp.level().dimension().location().toString());
        b.putDouble("x", sp.getX());
        b.putDouble("y", sp.getY());
        b.putDouble("z", sp.getZ());
        b.putFloat("yaw", sp.getYRot());
        t.put(BACK, b);
        int slot = 0;
        while (taken(slot)) {
            slot++;
        }
        Run r = new Run(slot, Kindred.of(sp));
        room(w, slot);
        swords(w, r);
        Vec3 c = centre(slot);
        sp.closeContainer();
        Realms.move(sp, w, c.add(0, 0, 9), 180);
        sp.setHealth(sp.getMaxHealth());
        NOW.put(sp.getUUID(), r);
        r.it = ModEntities.WITHIN.get().create(w);
        r.it.of(sp);
        r.it.moveTo(c.x, c.y, c.z - 5, 0, 0);
        w.addFreshEntity(r.it);
        sp.sendSystemMessage(Component.translatable("within.ssbleach." + (r.was == Kin.HOLLOW ? "hollow" : "reaper") + ".begins").withStyle(ChatFormatting.GOLD));
        return null;
    }

    private static boolean taken(int slot) {
        return NOW.values().stream().anyMatch(r -> r.slot == slot);
    }

    static Within facing(ServerPlayer sp) {
        Run r = NOW.get(sp.getUUID());
        return r == null ? null : r.it;
    }

    public static boolean guarded(Level level, BlockPos at) {
        return level.dimension() == LEVEL;
    }

    // ---- the place

    static Vec3 centre(int slot) {
        return new Vec3(slot * APART + 0.5, Y + 1, 0.5);
    }

    /** Somewhere to stand near a point: never off the edge of the water. */
    static Vec3 onFloor(Vec3 at, Vec3 near) {
        double cx = Math.round((near.x - 0.5) / APART) * (double) APART + 0.5, dx = at.x - cx, dz = at.z - 0.5, d = Math.hypot(dx, dz), most = WATER - 4;
        double k = d > most ? most / d : 1;
        return new Vec3(cx + dx * k, d < ISLAND ? Y + 1 : Math.max(Y, Math.min(Y + 1, near.y)), 0.5 + dz * k);
    }

    private static BlockState floor(int x, int z) {
        double r = Math.hypot(x, z);
        if (r > WATER) {
            return null;
        }
        if (Math.abs(x) <= 1 && z > 0 && z <= DOOR + 1 && r > ISLAND - 0.5) {
            return ModBlocks.TIMBER_PLANKS.get().defaultBlockState();
        }
        if (r > ISLAND + 0.4) {
            return Blocks.WATER.defaultBlockState();
        }
        double a = Math.atan2(z, x), petal = 5.6 * Math.abs(Math.cos(2 * a)); // two rings, and a flower with four petals
        boolean pale = r > 11.4 && r < 12.4 || Math.abs(r - petal) < 0.55 && r > 1.2 || r < 1.2;
        return (r >= 12.4 ? ModBlocks.WATCH_SILVER : pale ? ModBlocks.COURT_MARBLE : ModBlocks.COURT_SLATE).get().defaultBlockState();
    }

    private static void room(ServerLevel w, int slot) {
        int x0 = slot * APART;
        for (int x = -WATER - 1 >> 4; x <= WATER + 1 >> 4; x++) {
            for (int z = -WATER - 1 >> 4; z <= WATER + 1 >> 4; z++) {
                w.getChunk((x0 >> 4) + x, z);
            }
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        if (!w.getBlockState(p.set(x0, Y - 1, 0)).is(ModBlocks.COURT_SLATE.get())) {
            int f = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            for (int x = -WATER - 1; x <= WATER + 1; x++) {
                for (int z = -WATER - 1; z <= WATER + 1; z++) {
                    BlockState s = floor(x, z);
                    if (s != null) {
                        w.setBlock(p.set(x0 + x, Y - 1, z), ModBlocks.COURT_SLATE.get().defaultBlockState(), f);
                        w.setBlock(p.set(x0 + x, Y, z), s, f);
                    } else if (Math.hypot(x, z) <= WATER + 1.5) { // nobody falls off the edge, and neither does the water
                        for (int y = Y - 1; y < Y + 9; y++) {
                            w.setBlock(p.set(x0 + x, y, z), Blocks.BARRIER.defaultBlockState(), f);
                        }
                    }
                }
            }
            BlockState post = ModBlocks.TIMBER.get().defaultBlockState(), lamp = ModBlocks.WATCH_LIGHT.get().defaultBlockState();
            for (int y = 1; y <= 5; y++) {
                w.setBlock(p.set(x0 - 2, Y + y, DOOR), post, f);
                w.setBlock(p.set(x0 + 2, Y + y, DOOR), post, f);
            }
            for (int x = -3; x <= 3; x++) {
                w.setBlock(p.set(x0 + x, Y + 5, DOOR), post, f);
            }
            w.setBlock(p.set(x0 - 2, Y, DOOR), lamp, f);
            w.setBlock(p.set(x0 + 2, Y, DOOR), lamp, f);
        }
    }

    private static AABB round(int slot) {
        int x0 = slot * APART;
        return new AABB(x0 - 40, Y - 4, -40, x0 + 40, Y + 40, 40);
    }

    /** They come and go with whoever's here. */
    private static void swords(ServerLevel w, Run run) {
        int x0 = run.slot * APART;
        for (int i = 0; i < SWORDS; i++) { // blank swords as tall as houses, standing on their points
            double a = Math.toRadians(-90 + (i - (SWORDS - 1) / 2.0) * 31), r = 22 + 5 * (i * 7 % 3) / 2.0;
            Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(w);
            CompoundTag t = d.saveWithoutId(new CompoundTag());
            t.put("item", new ItemStack(ModItems.ASAUCHI.get()).save(new CompoundTag()));
            t.putFloat("view_range", 8);
            float size = 15 + 2.5f * (i * 5 % 4), lean = (float) Math.toRadians(-7 + 5 * (i * 3 % 4));
            Quaternionf turn = new Quaternionf().rotateY((float) (-a + Math.PI / 2)).rotateX(lean * 0.6f).rotateZ((float) Math.toRadians(135) + lean);
            Transformation.EXTENDED_CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, new Transformation(new Vector3f(0, size * 0.62f - 1, 0), turn, new Vector3f(size, size, size), new Quaternionf())).result().ifPresent(m -> t.put("transformation", m));
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 11);
            t.put("brightness", light);
            d.load(t);
            d.setPos(x0 + 0.5 + Math.cos(a) * r, Y, 0.5 + Math.sin(a) * r);
            w.addFreshEntity(d);
            run.swords.add(d);
        }
    }

    // ---- how it goes

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.dimension() != LEVEL) {
            return;
        }
        for (ServerPlayer p : List.copyOf(w.players())) {
            Run r = NOW.get(p.getUUID());
            if (r == null) {
                if (!p.isCreative() && !p.isSpectator() && p.tickCount > 20 && p.isAlive()) { // came back after logging out
                    sendBack(p);
                }
                continue;
            }
            r.ticks++;
            if (r.ticks == 60) { // any left behind by a crash
                w.getEntitiesOfClass(Display.ItemDisplay.class, round(r.slot), d -> !r.swords.contains(d)).forEach(Entity::discard);
            }
            Vec3 c = centre(r.slot);
            if (r.won > 0) {
                p.heal(p.getMaxHealth() / 40);
                if (--r.won == 0) {
                    finish(p, r);
                }
            } else if (r.lost || r.ticks > LONGEST || r.it.isRemoved()) {
                end(p, r, "lost");
                Kindred.tag(p).putLong(RESTING, p.server.overworld().getGameTime() + REST);
            } else if (p.getZ() > DOOR + 0.2 && Math.abs(p.getX() - c.x) < 2 && r.ticks > 20) {
                end(p, r, r.it.kneeling() ? "left_it" : "left");
            } else if (p.getY() < Y - 3) {
                p.teleportTo(w, c.x, c.y, c.z + 9, 180, 0);
            }
            if (r.ticks % 3 == 0) {
                w.sendParticles(p, Spark.glow(0xFFE2C8, 2), true, c.x, Y + 2.6, DOOR + 0.5, 2, 0.8, 1, 0.05, 0.004);
            }
        }
        NOW.entrySet().removeIf(x -> {
            boolean gone = !(w.getPlayerByUUID(x.getKey()) instanceof ServerPlayer);
            if (gone) {
                x.getValue().clear();
            }
            return gone;
        });
    }

    /** They put their hand out. */
    static void accept(ServerPlayer sp, Within it) {
        Run r = NOW.get(sp.getUUID());
        if (r == null || r.it != it || r.won > 0) {
            return;
        }
        r.won = Within.FADE + 10;
        it.fade();
        sp.sendSystemMessage(Component.translatable("within.ssbleach." + (r.was == Kin.HOLLOW ? "hollow" : "reaper") + ".taken").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        sp.serverLevel().playSound(null, it.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2, 0.6f);
    }

    private static void finish(ServerPlayer p, Run r) {
        end(p, r, null);
        won(p, r.was);
    }

    /** Everything that comes with going through with it. */
    static void won(ServerPlayer p, Kin was) {
        boolean hollow = was == Kin.HOLLOW;
        Kindred.tag(p).putBoolean(hollow ? Kindred.BROKE : Kindred.FACED, true);
        Kindred.become(p, hollow ? Kin.UNMASKED : Kin.BEARER);
        p.setHealth(p.getMaxHealth());
        Realms.mark(p, "within");
        LoreBooks.Book b = null;
        try {
            b = LoreBooks.get(SsBleach.id(hollow ? "kin/broken" : "kin/bearer"));
            if (b != null && !LoreBooks.hasSeen(p, b.id())) {
                Kindred.give(p, LoreBooks.stack(b));
            }
        } catch (LinkageError changed) {
            SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from within", changed);
        }
        if (hollow) {
            Kindred.give(p, new ItemStack(ModItems.INTACT_MASK.get()));
        }
    }

    private static void end(ServerPlayer p, Run r, String said) {
        NOW.remove(p.getUUID());
        r.clear();
        sendBack(p);
        if (said != null) {
            p.sendSystemMessage(Component.translatable("within.ssbleach." + said).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void sendBack(ServerPlayer p) {
        CompoundTag b = Kindred.tag(p).getCompound(BACK);
        ResourceLocation id = ResourceLocation.tryParse(b.getString("dim"));
        ServerLevel to = id == null || !b.contains("x") ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        p.clearFire();
        if (to == null) {
            Realms.goHome(p);
            return;
        }
        Vec3 at = new Vec3(b.getDouble("x"), b.getDouble("y"), b.getDouble("z"));
        to.getChunk(BlockPos.containing(at));
        Realms.move(p, to, at, b.getFloat("yaw"));
    }

    /** Losing to yourself doesn't kill you. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level().dimension() == LEVEL && NOW.containsKey(p.getUUID())) {
            Run r = NOW.get(p.getUUID());
            e.setCanceled(true);
            p.setHealth(Math.max(1, p.getMaxHealth() * 0.5f));
            p.invulnerableTime = 60;
            r.lost = r.won <= 0;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Run r = NOW.remove(e.getEntity().getUUID());
        if (r != null) {
            r.clear();
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        NOW.clear();
    }
}
