package com.ssbleach.item;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.palace.Palace;
import com.ssbleach.palace.Skyhold;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.realm.Realms;
import com.ssbleach.watch.LongWatch;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Remembers everyone you've beaten. See Rematches for what comes of that. */
public final class RememberingGlass extends Item {
    public static final float COST = 40;
    public static final int REST = 1200;
    /** What each fight leaves on a player, and who it was. */
    public static final List<String[]> ALL = List.of(new String[] {"fisher", "grand_fisher"}, new String[] {"king", "shirotsuno"}, new String[] {"zero", "kazoe"}, new String[] {"meridian", "meridian"}, new String[] {"omoshi", "omoshi"}, new String[] {"toi", "toi"}, new String[] {"hitotsu", "hitotsu"}, new String[] {"kudaki", "kudaki"});
    public RememberingGlass(Properties p) {
        super(p);
    }

    /** It opens, and shows everybody they've beaten. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            if (ALL.stream().noneMatch(a -> Realms.done(sp, a[0]))) {
                sp.displayClientMessage(Component.translatable("item.ssbleach.remembering_glass.empty"), true);
                return InteractionResultHolder.fail(s);
            }
            com.ssbleach.net.Net.glass(sp, com.ssbleach.rematch.Rematches.look(sp));
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    /** It has done what it does, and needs a while. */
    public static void broke(ServerPlayer sp) {
        sp.getCooldowns().addCooldown(com.ssbleach.item.ModItems.REMEMBERING_GLASS.get(), REST);
        Vec3 at = sp.getEyePosition().add(sp.getLookAngle());
        sp.serverLevel().sendParticles(Spark.glow(0xBFD4FF, 2), at.x, at.y, at.z, 30, 0.3, 0.3, 0.3, 0.08);
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.5f);
    }

    /** What's in the way of it here, or null. */
    public static String refuses(ServerPlayer sp, float cost) {
        ServerLevel w = sp.serverLevel();
        if (w.getDifficulty() == Difficulty.PEACEFUL) {
            return "item.ssbleach.remembering_glass.peaceful";
        }
        if (com.ssbleach.seireitei.Seireitei.LEVEL == w.dimension() || w.dimension() == com.ssbleach.seam.Seam.LEVEL) {
            return "item.ssbleach.remembering_glass.not_here";
        }
        if (w.dimension() == Palace.LEVEL && sp.position().distanceTo(Skyhold.THRONE) > 20) {
            return "item.ssbleach.remembering_glass.not_here"; // the king's room is the only one with space
        }
        if (!sp.isCreative() && PlayerSoulApi.essence(sp) < cost) {
            return "item.ssbleach.remembering_glass.essence";
        }
        // they're big: it wants open ground round you
        BlockPos p = sp.blockPosition();
        for (int a = 0; a < 8; a++) {
            Vec3 at = sp.position().add(Math.cos(a * Math.PI / 4) * 6, 3, Math.sin(a * Math.PI / 4) * 6);
            if (!w.getBlockState(BlockPos.containing(at)).getCollisionShape(w, p).isEmpty() && a % 2 == 0) {
                return "item.ssbleach.remembering_glass.room";
            }
        }
        return null;
    }

    /** Brings one of them back, a little way in front. */
    public static boolean recall(ServerPlayer sp, int k) {
        ServerLevel w = sp.serverLevel();
        Vec3 at = sp.position().add(Vec3.directionFromRotation(0, sp.getYRot()).scale(10));
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i < 8 && !w.getBlockState(p.below()).blocksMotion(); i++) {
            p.move(0, -1, 0);
        }
        for (int i = 0; i < 8 && w.getBlockState(p).blocksMotion(); i++) {
            p.move(0, 1, 0);
        }
        at = Vec3.atBottomCenterOf(p);
        if (!w.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(80), m -> m.isAlive() && ALL.stream().anyMatch(a -> net.minecraft.world.entity.EntityType.getKey(m.getType()).equals(SsBleach.id(a[1])))).isEmpty()) {
            return false;
        }
        return switch (ALL.get(k)[0]) {
            case "fisher" -> {
                Mob m = ModEntities.GRAND_FISHER.get().create(w);
                if (m == null) {
                    yield false;
                }
                m.moveTo(at.x, at.y, at.z, sp.getYRot() + 180, 0);
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(p), MobSpawnType.EVENT, null, null);
                m.setTarget(sp);
                yield w.addFreshEntity(m);
            }
            case "king" -> MenosForest.summon(sp, 10);
            case "zero" -> CourtOfZero.summon(w, at, sp);
            case "meridian" -> LongWatch.summon(w, at, sp);
            case "omoshi" -> Plummet.summon(w, sp);
            case "hitotsu" -> com.ssbleach.nine.Hall.summon(w, at, sp, 0);
            case "kudaki" -> com.ssbleach.nine.Room.summon(w, at, sp);
            default -> Palace.summon(w, sp);
        };
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.remembering_glass.desc").withStyle(ChatFormatting.GRAY));
    }
}
