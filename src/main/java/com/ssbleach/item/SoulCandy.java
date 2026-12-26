package com.ssbleach.item;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Gives back essence, at once. */
public final class SoulCandy extends Item {
    public static final int ESSENCE = 60, REST = 200;

    public SoulCandy(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            // Not wasted on someone who has no essence to restore, or is already full.
            if (PlayerSoulApi.essence(sp) >= PlayerSoulApi.maxEssence(sp)) {
                sp.displayClientMessage(Component.translatable("item.ssbleach.soul_candy.full"), true);
                return InteractionResultHolder.fail(s);
            }
            PlayerSoulApi.giveEssence(sp, ESSENCE);
            sp.getCooldowns().addCooldown(this, REST);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.3f);
            if (!sp.getAbilities().instabuild) {
                s.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.soul_candy.desc", ESSENCE).withStyle(ChatFormatting.GRAY));
    }
}
