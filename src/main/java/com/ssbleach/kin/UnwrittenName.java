package com.ssbleach.kin;

import com.ssbleach.item.ModItems;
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

/** A name tag with nothing on it. Use it to be something else. It's only used up if you go through with it. */
public final class UnwrittenName extends Item {
    public UnwrittenName(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer sp) {
            if (com.ssbleach.zanpakuto.ZanpakutoStore.get(sp.server).of(sp.getUUID()).isEmpty()) {
                sp.displayClientMessage(Component.translatable("kin.ssbleach.no_blade"), true);
                return InteractionResultHolder.fail(p.getItemInHand(hand));
            }
            Kindred.again(sp);
        }
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
    }

    static boolean spend(ServerPlayer sp) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(ModItems.UNWRITTEN_NAME.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.unwritten_name.desc").withStyle(ChatFormatting.GRAY));
    }
}
