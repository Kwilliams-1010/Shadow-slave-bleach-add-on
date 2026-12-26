package com.ssbleach.seam;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Seireitei;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Running the Seam: who is in which lane, where the Mender has got to, and what a good time is worth. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Seam {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("the_seam"));
    /** Ticks before the start, in which others can join in, and how far behind the Mender begins. */
    static final int COUNTDOWN = 100;
    static final double BEHIND = 14;
    /** A time under this earns something extra. */
    public static final int FAST = 800;
    private static final int DAY = 24000;
    /** In front of the gate in the Seireitei. */
    public static final Vec3 GATE = new Vec3(46.5, 64, -37.5);

    private static final class Run {
        final int lane;
        final Set<UUID> on = new HashSet<>();
        int ticks = -COUNTDOWN;
        Mender mender;

        Run(int lane) {
            this.lane = lane;
        }
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();

    private Seam() {
    }

    /** @return why the gate stays shut for them, or null */
    public static String refuses(ServerPlayer sp) {
        return sp.isCreative() || PlayerSoulApi.rank(sp).atLeast(Rank.ASCENDED) ? null : "talk.ssbleach.gatekeeper.run.rank";
    }

    /** Where the Mender is this long after the start. It begins at a walk and ends at a run. */
    static double mender(int ticks) {
        double t = Math.max(0, ticks), up = Math.min(t, 400);
        return BEHIND - (0.19 * t + 0.08 * up * up / 800 + 0.08 * Math.max(0, t - 400));
    }

    /** Puts them at the start of a lane: one that hasn't started yet if there is one, so that friends race each other. */
    public static boolean enter(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null || refuses(sp) != null) {
            return false;
        }
        Run r = RUNS.values().stream().filter(k -> k.ticks < -20).findFirst().orElse(null);
        if (r == null) {
            for (int k = 0; k < SeamShape.LANES && r == null; k++) {
                r = RUNS.containsKey(k) ? null : new Run(k);
            }
            if (r == null) {
                sp.displayClientMessage(Component.translatable("dimension.ssbleach.the_seam.full"), true);
                return false;
            }
            RUNS.put(r.lane, r);
        }
        r.on.add(sp.getUUID());
        int x = SeamShape.lane(r.lane);
        for (int cz = -2; cz <= 0; cz++) {
            w.getChunk(x >> 4, cz);
        }
        Realms.move(sp, w, new Vec3(x + 0.5 + (r.on.size() - 1) % 3 - 1, SeamShape.floor(2), 4.5), 180);
        return true;
    }

    private static void leave(ServerPlayer sp) {
        RUNS.values().forEach(r -> r.on.remove(sp.getUUID()));
        ServerLevel town = sp.server.getLevel(Seireitei.LEVEL);
        if (town != null) {
            town.getChunk(BlockPos.containing(GATE));
            Realms.move(sp, town, GATE, 0);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel w) || w.dimension() != LEVEL) {
            return;
        }
        for (Run r : List.copyOf(RUNS.values())) {
            tick(w, r);
        }
        if (w.getGameTime() % 20 == 0) { // whoever is here without a run (after a restart, say) goes back to the gate
            for (ServerPlayer sp : List.copyOf(w.players())) {
                if (!sp.isCreative() && !sp.isSpectator() && RUNS.values().stream().noneMatch(r -> r.on.contains(sp.getUUID()))) {
                    leave(sp);
                }
            }
        }
    }

    private static void tick(ServerLevel w, Run r) {
        r.ticks++;
        List<ServerPlayer> here = new ArrayList<>();
        for (UUID id : List.copyOf(r.on)) {
            if (w.getPlayerByUUID(id) instanceof ServerPlayer sp && sp.isAlive()) {
                here.add(sp);
            } else if (r.ticks > -COUNTDOWN + 60) {
                r.on.remove(id); // gone home, or died
            }
        }
        if (here.isEmpty()) {
            if (r.on.isEmpty()) {
                end(r);
            }
            return;
        }
        int x = SeamShape.lane(r.lane);
        if (r.ticks < 0) {
            for (ServerPlayer sp : here) {
                if (sp.getZ() < 0.5) {
                    sp.connection.teleport(x + 0.5, SeamShape.floor(2), 3.5, sp.getYRot(), sp.getXRot());
                }
                if (r.ticks % 20 == 0 && r.ticks >= -60) {
                    title(sp, Component.literal(String.valueOf(-r.ticks / 20)), null);
                    sp.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1, 0.8f);
                }
            }
            return;
        }
        double z = mender(r.ticks);
        if (r.ticks == 0) {
            here.forEach(sp -> {
                title(sp, Component.translatable("dimension.ssbleach.the_seam.run").withStyle(ChatFormatting.LIGHT_PURPLE), null);
                sp.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 1.4f);
            });
        }
        if (r.mender == null || r.mender.isRemoved()) {
            r.mender = ModEntities.MENDER.get().create(w);
            if (r.mender != null) {
                r.mender.moveTo(x + 0.5 + SeamShape.bend(z), SeamShape.floor((int) z) + SeamShape.LIFT, z, 0, 0);
                w.addFreshEntity(r.mender);
            }
        }
        if (r.mender != null) {
            double y = r.mender.getY() + (SeamShape.floor((int) Math.floor(z)) + SeamShape.LIFT - r.mender.getY()) * 0.15;
            r.mender.setPos(x + 0.5 + SeamShape.bend(z), y, z);
            if (r.ticks % 9 == 0) {
                w.playSound(null, r.mender.getX(), r.mender.getY(), z, SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 2.4f, 0.5f + (r.ticks / 9 % 3) * 0.1f);
            }
            if (r.ticks % 36 == 0) {
                w.playSound(null, r.mender.getX(), r.mender.getY(), z, SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 2.6f, 0.5f);
            }
        }
        for (ServerPlayer sp : here) {
            if (sp.isCreative() || sp.isSpectator()) {
                continue;
            }
            if (sp.getZ() < -SeamShape.LENGTH) {
                finish(sp, r.ticks);
            } else if (sp.getZ() > z - 1.6 || sp.getY() < SeamShape.floor(sp.getBlockZ()) - 2.6 && !lifted(sp, x, z)) {
                caught(sp);
            } else if (r.ticks % 4 == 0) {
                int gap = (int) (z - sp.getZ());
                sp.displayClientMessage(Component.translatable("dimension.ssbleach.the_seam.status", Times.show(r.ticks), (int) Math.max(0, sp.getZ() + SeamShape.LENGTH), gap).withStyle(gap < 8 ? ChatFormatting.RED : gap < 16 ? ChatFormatting.GOLD : ChatFormatting.WHITE), true);
            }
        }
        if (r.on.isEmpty()) {
            end(r);
        }
    }

    /** Whoever falls lands in the threads, and is set back on the path a few blocks before. @return false if the Mender has already been there */
    private static boolean lifted(ServerPlayer sp, int lane, double mender) {
        for (int z = sp.getBlockZ() + 3; z < mender - 2.5; z++) {
            int x = (int) Math.floor(lane + 0.5 + SeamShape.bend(z)), f = SeamShape.floor(z);
            if (SeamShape.at(x, f - 1, z) != null && SeamShape.at(x, f, z) == null && SeamShape.at(x, f + 1, z) == null) {
                sp.connection.teleport(x + 0.5, f, z + 0.5, 180, sp.getXRot());
                sp.setDeltaMovement(Vec3.ZERO);
                sp.fallDistance = 0;
                sp.playNotifySound(SoundEvents.WOOL_STEP, SoundSource.PLAYERS, 1, 0.6f);
                return true;
            }
        }
        return false;
    }

    private static void end(Run r) {
        if (r.mender != null) {
            r.mender.discard();
        }
        RUNS.remove(r.lane);
    }

    /** It never kills anybody. It just won't have them in the way. */
    private static void caught(ServerPlayer sp) {
        leave(sp);
        sp.setHealth(Math.max(2, sp.getHealth() - 6));
        title(sp, Component.translatable("dimension.ssbleach.the_seam.caught").withStyle(ChatFormatting.RED), Component.translatable("dimension.ssbleach.the_seam.caught.sub"));
        sp.playNotifySound(SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 0.5f);
    }

    static void finish(ServerPlayer sp, int ticks) {
        boolean first = !Realms.done(sp, "seam"), best = Times.of(sp.server).add(sp.getUUID(), sp.getGameProfile().getName(), ticks);
        leave(sp);
        Realms.mark(sp, "seam");
        title(sp, Component.literal(Times.show(ticks)).withStyle(ChatFormatting.GOLD), Component.translatable(best ? "dimension.ssbleach.the_seam.best" : "dimension.ssbleach.the_seam.done"));
        sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1.2f);
        CompoundTag k = Realms.kept(sp);
        long now = sp.server.overworld().getGameTime();
        if (first || now - k.getLong("ssbleach_seam_paid") > DAY) {
            k.putLong("ssbleach_seam_paid", now);
            give(sp, new ItemStack(ModItems.REISHI_DUST.get(), 10));
            give(sp, new ItemStack(ModItems.SOUL_CANDY.get(), 3));
            if (ticks < FAST) {
                give(sp, new ItemStack(ModItems.INTACT_MASK.get()));
            }
        } else {
            sp.sendSystemMessage(Component.translatable("dimension.ssbleach.the_seam.later"));
        }
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    private static void title(ServerPlayer sp, Component big, Component small) {
        sp.connection.send(new ClientboundSetTitlesAnimationPacket(2, small == null ? 14 : 50, 8));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(small == null ? Component.empty() : small));
        sp.connection.send(new ClientboundSetTitleTextPacket(big));
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        RUNS.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("seam").requires(s -> s.hasPermission(2)).executes(c -> {
            Realms.rememberHome(c.getSource().getPlayerOrException());
            return enter(c.getSource().getPlayerOrException()) ? 1 : 0;
        })));
    }
}
