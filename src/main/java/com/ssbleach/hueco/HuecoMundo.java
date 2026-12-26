package com.ssbleach.hueco;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.lore.LoreAreas;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.hollow.GrandFisher;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.function.Function;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Going to Hueco Mundo and back, and what the desert keeps count of. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class HuecoMundo {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("hueco_mundo"));
    /** Hollows a player has to put down in the desert before the light appears. */
    public static final int HUNTS = 10;
    private static final String BACK = "ssbleach_back", COUNT = "ssbleach_hunted";
    private static final int SAFE_TICKS = 160, QUIZ_TICKS = 2400;

    private HuecoMundo() {
    }

    /** The mod's own lore books turn up in our chests once it knows what this place is called. */
    public static void nameForLore() {
        try {
            LoreAreas.addResolver((level, at, out) -> {
                if (level.dimension() == LEVEL) {
                    out.add("ssbleach:white_desert");
                }
            });
        } catch (LinkageError e) {
            SsBleach.LOG.warn("Shadow Slave's lore has changed: no lore books in Hueco Mundo's chests", e);
        }
    }

    private static CompoundTag kept(Player p) {
        CompoundTag all = p.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** @return the reason it can't open for them here, or null */
    public static String refuses(ServerPlayer sp) {
        ResourceKey<Level> d = sp.level().dimension();
        if (d != LEVEL && d != Level.OVERWORLD) {
            return "item.ssbleach.garganta_key.not_here"; // no slipping out of a Nightmare
        }
        if (d == Level.OVERWORLD && !sp.isCreative() && !PlayerSoulApi.rank(sp).atLeast(Rank.AWAKENED)) {
            return "item.ssbleach.garganta_key.rank";
        }
        return null;
    }

    /** Steps through the tear, whichever side they're on. */
    public static boolean cross(ServerPlayer sp) {
        ServerLevel hueco = sp.server.getLevel(LEVEL);
        if (hueco == null || refuses(sp) != null) {
            return false;
        }
        sp.stopRiding();
        if (sp.level().dimension() == LEVEL) {
            CompoundTag b = kept(sp).getCompound(BACK);
            ServerLevel home = sp.server.overworld();
            BlockPos at = b.contains("x") ? new BlockPos(b.getInt("x"), b.getInt("y"), b.getInt("z")) : home.getSharedSpawnPos();
            home.getChunk(at);
            // The spot may have been built over since.
            if (!home.noCollision(sp.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(at)))) {
                at = home.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            }
            move(sp, home, Vec3.atBottomCenterOf(at));
            return true;
        }
        CompoundTag b = new CompoundTag();
        b.putInt("x", sp.getBlockX());
        b.putInt("y", sp.getBlockY());
        b.putInt("z", sp.getBlockZ());
        kept(sp).put(BACK, b);
        move(sp, hueco, landing(hueco, sp.getBlockX() / 2, sp.getBlockZ() / 2));
        // Time to look around, and more of it if a blank sword has questions first.
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ZanpakutoEvents.isAsked(sp) ? QUIZ_TICKS : SAFE_TICKS, 4, false, false, true));
        return true;
    }

    private static Vec3 landing(ServerLevel w, int x, int z) {
        for (int ring = 0; ring < 6; ring++) {
            for (int i = 0; i < Math.max(1, ring * 6); i++) {
                double a = i * Math.PI * 2 / Math.max(1, ring * 6);
                BlockPos c = new BlockPos(x + (int) (Math.cos(a) * ring * 5), 0, z + (int) (Math.sin(a) * ring * 5));
                w.getChunk(c);
                BlockPos p = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
                if (w.getBlockState(p.below()).is(ModBlocks.PALE_SAND.get())) {
                    return Vec3.atBottomCenterOf(p);
                }
            }
        }
        BlockPos p = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        return Vec3.atBottomCenterOf(p);
    }

    private static void move(ServerPlayer sp, ServerLevel to, Vec3 at) {
        sp.changeDimension(to, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity e, ServerLevel dest, Function<ServerLevel, PortalInfo> normal) {
                return new PortalInfo(at, Vec3.ZERO, e.getYRot(), e.getXRot());
            }

            @Override
            public Entity placeEntity(Entity e, ServerLevel from, ServerLevel dest, float yaw, Function<Boolean, Entity> put) {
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

    /** The quiz is over: the long protection it came with isn't needed any more. */
    public static void quizDone(ServerPlayer sp) {
        MobEffectInstance safe = sp.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (sp.level().dimension() == LEVEL && safe != null && safe.getAmplifier() == 4) {
            sp.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SAFE_TICKS, 4, false, false, true));
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Hollow h) || h.level().dimension() != LEVEL || !(e.getSource().getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        CompoundTag k = kept(sp);
        if (h instanceof GrandFisher) {
            k.putInt(COUNT, 0);
            return;
        }
        int n = k.getInt(COUNT) + 1;
        k.putInt(COUNT, n);
        if (n >= HUNTS && light(sp, 26)) {
            k.putInt(COUNT, 0);
        } else if (n == HUNTS / 2) {
            sp.displayClientMessage(Component.translatable("entity.ssbleach.grand_fisher.near"), true);
        }
    }

    /** Lets Grand Fisher hang its light out near this player. */
    public static boolean light(ServerPlayer sp, double far) {
        ServerLevel w = sp.serverLevel();
        if (!w.getEntitiesOfClass(GrandFisher.class, sp.getBoundingBox().inflate(160), GrandFisher::isAlive).isEmpty()) {
            return false;
        }
        for (int i = 0; i < 24; i++) {
            double a = w.random.nextDouble() * Math.PI * 2;
            BlockPos p = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(sp.getX() + Math.cos(a) * far, 0, sp.getZ() + Math.sin(a) * far));
            if (!w.hasChunkAt(p) || w.getBlockState(p.below()).isAir() || Math.abs(p.getY() - sp.getY()) > 20) {
                continue;
            }
            GrandFisher f = ModEntities.GRAND_FISHER.get().create(w);
            if (f == null) {
                return false;
            }
            f.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, w.random.nextFloat() * 360, 0);
            f.finalizeSpawn(w, w.getCurrentDifficultyAt(p), net.minecraft.world.entity.MobSpawnType.EVENT, null, null);
            w.addFreshEntity(f);
            sp.sendSystemMessage(Component.translatable("entity.ssbleach.grand_fisher.light"));
            sp.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1, 0.6f);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("hueco").requires(s -> s.hasPermission(2)).executes(c -> cross(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("fisher").requires(s -> s.hasPermission(2)).executes(c -> light(c.getSource().getPlayerOrException(), 26) ? 1 : 0)));
    }
}
