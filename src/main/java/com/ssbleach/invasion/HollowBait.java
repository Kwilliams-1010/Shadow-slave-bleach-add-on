package com.ssbleach.invasion;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Crush it, and they come. */
public final class HollowBait extends Item {
    public HollowBait(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            int tier = Invasions.tier(sp);
            String wrong = Invasions.start(sp, Invasions.kind(tier, sp.getRandom()), tier, 300);
            if (wrong != null) {
                sp.displayClientMessage(Component.translatable(wrong), true);
                return InteractionResultHolder.fail(s);
            }
            if (!sp.isCreative()) {
                s.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.hollow_bait.desc").withStyle(ChatFormatting.GRAY));
    }
}
