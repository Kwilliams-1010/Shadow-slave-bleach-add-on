package com.ssbleach.hueco;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.lore.LoreAreas;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.hollow.GrandFisher;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.realm.Realms;
import com.ssbleach.watch.LongWatch;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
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
    private static final String COUNT = "ssbleach_hunted";
    private static final int SAFE_TICKS = 160, QUIZ_TICKS = 2400;

    private HuecoMundo() {
    }

    /** The mod's own lore books turn up in our chests once it knows what this place is called. */
    public static void nameForLore() {
        try {
            LoreAreas.addResolver((level, at, out) -> {
                if (level.dimension() == LEVEL) {
                    out.add("ssbleach:white_desert");
                } else if (level.dimension() == Seireitei.LEVEL) {
                    out.add("ssbleach:seireitei");
                } else if (level.dimension() == MenosForest.LEVEL) {
                    out.add("ssbleach:menos_forest");
                } else if (level.dimension() == CourtOfZero.LEVEL) {
                    out.add("ssbleach:court_of_zero");
                } else if (level.dimension() == LongWatch.LEVEL) {
                    out.add("ssbleach:long_watch");
                    out.add("ssbleach:the_seam"); // nobody leaves books in a tunnel that's sewn shut behind you
                } else if (level.dimension() == com.ssbleach.plummet.Plummet.LEVEL) {
                    out.add("ssbleach:the_plummet");
                } else if (level.dimension() == com.ssbleach.nine.Hall.LEVEL) {
                    out.add("ssbleach:crowded_hall");
                } else if (level.dimension() == com.ssbleach.nine.Room.LEVEL) {
                    out.add("ssbleach:broken_room");
                } else if (level.dimension() == com.ssbleach.palace.Palace.LEVEL) {
                    out.add("ssbleach:falling_palace");
                }
            });
        } catch (LinkageError e) {
            SsBleach.LOG.warn("Shadow Slave's lore has changed: no lore books in Hueco Mundo's chests", e);
        }
    }

    /** @return the reason it can't open for them here, or null */
    public static String refuses(ServerPlayer sp) {
        ResourceKey<Level> d = sp.level().dimension();
        if (d == MenosForest.LEVEL) {
            return sp.isShiftKeyDown() ? CourtOfZero.refuses(sp) : null; // the way up is always open
        }
        if (d == CourtOfZero.LEVEL || d == LongWatch.LEVEL || d == com.ssbleach.plummet.Plummet.LEVEL || d == com.ssbleach.palace.Palace.LEVEL) {
            return null;
        }
        if (d == LEVEL && sp.isShiftKeyDown()) {
            return MenosForest.refuses(sp);
        }
        if (d != LEVEL && d != Level.OVERWORLD && d != Seireitei.LEVEL) {
            return "item.ssbleach.garganta_key.not_here"; // no slipping out of a Nightmare
        }
        return d == LEVEL ? null : com.ssbleach.realm.Ladder.shut(sp, LEVEL);
    }

    /** Steps through the tear, whichever side they're on. */
    public static boolean cross(ServerPlayer sp) {
        ServerLevel hueco = sp.server.getLevel(LEVEL);
        if (hueco == null || refuses(sp) != null) {
            return false;
        }
        if (sp.level().dimension() == MenosForest.LEVEL && sp.isShiftKeyDown()) {
            return CourtOfZero.enter(sp);
        }
        if (sp.level().dimension() == LongWatch.LEVEL || sp.level().dimension() == com.ssbleach.plummet.Plummet.LEVEL || sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Realms.goHome(sp);
            return true;
        }
        if (sp.level().dimension() == CourtOfZero.LEVEL) {
            Realms.move(sp, hueco, landing(hueco, 0, 0), sp.getYRot());
            return true;
        }
        if (sp.level().dimension() == MenosForest.LEVEL) {
            Realms.move(sp, hueco, landing(hueco, sp.getBlockX(), sp.getBlockZ()), sp.getYRot());
            return true;
        }
        if (sp.level().dimension() == LEVEL) {
            if (sp.isShiftKeyDown()) {
                return MenosForest.descend(sp);
            }
            Realms.goHome(sp);
            return true;
        }
        Realms.rememberHome(sp);
        Realms.move(sp, hueco, landing(hueco, sp.getBlockX() / 2, sp.getBlockZ() / 2), sp.getYRot());
        Realms.mark(sp, "hueco");
        // Time to look around, and more of it if a blank sword has questions first.
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ZanpakutoEvents.isAsked(sp) ? QUIZ_TICKS : SAFE_TICKS, 4, false, false, true));
        return true;
    }

    /** Nobody's first steps should be among the Menos: they come down in the desert, however far off that is. */
    private static BlockPos desert(ServerLevel w, int x, int z) {
        BlockPos at = new BlockPos(x, 80, z);
        if (w.getBiomeManager().getNoiseBiomeAtPosition(at).is(com.ssbleach.wide.WideFeatures.DESERT)) {
            return at;
        }
        var near = w.findClosestBiome3d(b -> b.is(com.ssbleach.wide.WideFeatures.DESERT), at, 3000, 32, 200);
        return near == null ? at : near.getFirst();
    }

    private static Vec3 landing(ServerLevel w, int x, int z) {
        BlockPos in = desert(w, x, z);
        x = in.getX();
        z = in.getZ();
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
        CompoundTag k = Realms.kept(sp);
        if (h instanceof GrandFisher) {
            Realms.mark(sp, "fisher");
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
            sp.playNotifySound(Sounds.GONG.get(), SoundSource.HOSTILE, 1, Sounds.near(0.6f));
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("hueco").requires(s -> s.hasPermission(2)).executes(c -> com.ssbleach.realm.Ladder.anyway(c.getSource().getPlayerOrException(), HuecoMundo::cross) ? 1 : 0))
                .then(Commands.literal("fisher").requires(s -> s.hasPermission(2)).executes(c -> light(c.getSource().getPlayerOrException(), 26) ? 1 : 0)));
    }
}
