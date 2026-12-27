package com.ssbleach.item;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A grain of Kazoe's sand. It turns the glass over: whoever carries one of the add-on's Aspects may choose again. */
public final class GrainOfZero extends Asauchi {
    public GrainOfZero(Properties p) {
        super(p);
    }

    @Override
    protected String refuses(ServerPlayer sp) {
        return PATHS.stream().anyMatch(p -> p.aspect().equals(PlayerSoulApi.aspect(sp))) ? null : "item.ssbleach.grain_of_zero.none";
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.grain_of_zero.desc").withStyle(ChatFormatting.GRAY));
    }
}
