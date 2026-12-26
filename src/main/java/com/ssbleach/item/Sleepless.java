package com.ssbleach.item;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Spark;
import com.ssbleach.watch.Shaft;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Meridian's bow. It needs no arrows: it draws them out of whoever holds it. */
public final class Sleepless extends Item {
    public static final int DRAW = 20;
    static final float COST = 10;

    public Sleepless(Properties p) {
        super(p);
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp && !sp.isCreative() && PlayerSoulApi.essence(sp) < COST) {
            sp.displayClientMessage(Component.translatable("item.ssbleach.sleepless.empty", (int) COST), true);
            return InteractionResultHolder.fail(s);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack s, int left) {
        if (level instanceof ServerLevel sl && 72000 - left == DRAW) {
            Vec3 p = who.getEyePosition().add(who.getLookAngle().scale(1.2));
            sl.sendParticles(Spark.glow(0xFFB0C4, 0.6f), p.x, p.y - 0.2, p.z, 6, 0.1, 0.1, 0.1, 0.02);
            sl.playSound(null, who.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.7f);
        }
    }

    @Override
    public void releaseUsing(ItemStack s, Level level, LivingEntity who, int left) {
        if (who instanceof ServerPlayer sp) {
            shoot(sp, 72000 - left);
        }
    }

    /** @return true if an arrow went */
    public static boolean shoot(ServerPlayer sp, int drawn) {
        float pull = Math.min(1, drawn / (float) DRAW);
        if (pull < 0.25f || !sp.isCreative() && PlayerSoulApi.essence(sp) < COST) {
            return false;
        }
        if (!sp.isCreative()) {
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - COST);
        }
        Vec3 look = sp.getLookAngle(), from = sp.getEyePosition().add(look.scale(0.7)).add(0, -0.15, 0);
        Shaft.loose(sp.serverLevel(), sp, from, look, 2 + 1.6 * pull, (4 + 9 * pull * pull) * Power.scale(sp), 0xFFB0C4, pull >= 1, e -> Foes.is(sp, e));
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1, 1.2f + 0.5f * pull);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.sleepless.desc", (int) COST).withStyle(ChatFormatting.GRAY));
    }
}
