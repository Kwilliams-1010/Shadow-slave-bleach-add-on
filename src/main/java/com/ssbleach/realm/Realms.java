package com.ssbleach.realm;

import com.shadowslavemod.quest.Quests;
import com.ssbleach.SsBleach;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;

/** What every realm shares: the way there, the way home, and what a player has done so far. */
public final class Realms {
    private static final String BACK = "ssbleach_back", DONE = "ssbleach";

    private Realms() {
    }

    /** What we remember about a player. It survives death. */
    public static CompoundTag kept(Player p) {
        CompoundTag all = p.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static boolean done(Player p, String what) {
        return kept(p).getCompound(DONE).getBoolean(what);
    }

    /** Marks a step. The quest files in data/ssbleach/quests look for these. */
    public static void mark(ServerPlayer sp, String what) {
        CompoundTag k = kept(sp), t = k.getCompound(DONE);
        if (t.getBoolean(what)) {
            return;
        }
        t.putBoolean(what, true);
        k.put(DONE, t);
        try {
            Quests.onMilestone(sp);
        } catch (LinkageError e) {
            SsBleach.LOG.warn("Shadow Slave's quests have changed: the journal will catch up later", e);
        }
    }

    /** From the Overworld only, so hopping between realms never loses the way home. */
    public static void rememberHome(ServerPlayer sp) {
        if (sp.level().dimension() == Level.OVERWORLD) {
            CompoundTag b = new CompoundTag();
            b.putInt("x", sp.getBlockX());
            b.putInt("y", sp.getBlockY());
            b.putInt("z", sp.getBlockZ());
            kept(sp).put(BACK, b);
        }
    }

    public static void goHome(ServerPlayer sp) {
        CompoundTag b = kept(sp).getCompound(BACK);
        ServerLevel home = sp.server.overworld();
        BlockPos at = b.contains("x") ? new BlockPos(b.getInt("x"), b.getInt("y"), b.getInt("z")) : home.getSharedSpawnPos();
        home.getChunk(at);
        // The spot may have been built over since.
        if (!home.noCollision(sp.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(at)))) {
            at = home.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        }
        move(sp, home, Vec3.atBottomCenterOf(at), sp.getYRot());
    }

    public static void move(ServerPlayer sp, ServerLevel to, Vec3 at, float yaw) {
        sp.stopRiding();
        sp.changeDimension(to, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity e, ServerLevel dest, Function<ServerLevel, PortalInfo> normal) {
                return new PortalInfo(at, Vec3.ZERO, yaw, e.getXRot());
            }

            @Override
            public Entity placeEntity(Entity e, ServerLevel from, ServerLevel dest, float turn, Function<Boolean, Entity> put) {
                return put.apply(false);
            }

            @Override
            public boolean playTeleportSound(ServerPlayer p, ServerLevel from, ServerLevel dest) {
                return false;
            }
        });
        sp.resetFallDistance();
        to.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 0.5f);
    }
}
