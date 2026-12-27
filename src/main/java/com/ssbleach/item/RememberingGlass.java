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

/** Remembers everyone you've beaten. Sneak and use it to pick one, and use it to fight them again. */
public final class RememberingGlass extends Item {
    public static final float COST = 40;
    public static final int REST = 1200;
    /** What each fight leaves on a player, and who it was. */
    public static final List<String[]> ALL = List.of(new String[] {"fisher", "grand_fisher"}, new String[] {"king", "shirotsuno"}, new String[] {"zero", "kazoe"}, new String[] {"meridian", "meridian"}, new String[] {"omoshi", "omoshi"}, new String[] {"toi", "toi"});
    private static final String AT = "at";

    public RememberingGlass(Properties p) {
        super(p);
    }

    private static Component name(int k) {
        return Component.translatable("entity.ssbleach." + ALL.get(k)[1]);
    }

    private static int at(ItemStack s) {
        return s.hasTag() ? Math.floorMod(s.getTag().getInt(AT), ALL.size()) : ALL.size() - 1;
    }

    /** The next one this player has beaten, going round. -1 if there's nobody. */
    public static int next(Player p, int from) {
        for (int i = 1; i <= ALL.size(); i++) {
            int k = Math.floorMod(from + i, ALL.size());
            if (Realms.done(p, ALL.get(k)[0])) {
                return k;
            }
        }
        return -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer sp)) {
            return InteractionResultHolder.consume(s);
        }
        int k = at(s);
        if (sp.isShiftKeyDown() || !Realms.done(sp, ALL.get(k)[0])) {
            k = next(sp, k);
            if (k < 0) {
                sp.displayClientMessage(Component.translatable("item.ssbleach.remembering_glass.empty"), true);
                return InteractionResultHolder.fail(s);
            }
            s.getOrCreateTag().putInt(AT, k);
            sp.displayClientMessage(Component.translatable("item.ssbleach.remembering_glass.shows", name(k)), true);
            sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8f + k * 0.1f);
            return InteractionResultHolder.success(s);
        }
        String no = refuses(sp, k);
        if (no == null && !recall(sp, k)) {
            no = "item.ssbleach.remembering_glass.busy";
        }
        if (no != null) {
            sp.displayClientMessage(Component.translatable(no, (int) COST), true);
            return InteractionResultHolder.fail(s);
        }
        if (!sp.isCreative()) {
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - COST);
        }
        sp.getCooldowns().addCooldown(this, REST);
        Vec3 at = sp.getEyePosition().add(sp.getLookAngle());
        sp.serverLevel().sendParticles(Spark.glow(0xBFD4FF, 2), at.x, at.y, at.z, 30, 0.3, 0.3, 0.3, 0.08);
        level.playSound(null, sp.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.5f);
        return InteractionResultHolder.success(s);
    }

    private static String refuses(ServerPlayer sp, int k) {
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
        if (!sp.isCreative() && PlayerSoulApi.essence(sp) < COST) {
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
            default -> Palace.summon(w, sp);
        };
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.remembering_glass.desc", (int) COST).withStyle(ChatFormatting.GRAY));
        if (s.hasTag()) {
            out.add(Component.translatable("item.ssbleach.remembering_glass.shows", name(at(s))).withStyle(ChatFormatting.GOLD));
        }
    }
}
