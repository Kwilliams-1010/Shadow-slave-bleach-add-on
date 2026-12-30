package com.ssbleach.nine;

import com.ssbleach.admin.BleachCommand;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.kin.Kindred;
import com.ssbleach.zanpakuto.Forms;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** What Kudaki leaves. There were nine pieces, and one more that he never told anybody about. It gives you more of what you've got: everything that's resting, isn't. */
public final class Tenth extends Item {
    /** Ten minutes, and how much of three hours it takes off. */
    public static final int REST = 12000, HOUR = 72000;

    public Tenth(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer sp) {
            more(sp);
        }
        p.getCooldowns().addCooldown(this, REST);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
    }

    public static void more(ServerPlayer sp) {
        BleachCommand.ready(sp);
        Kindred.rested(sp);
        Forms.sooner(sp, HOUR);
        sp.displayClientMessage(Component.translatable("item.ssbleach.tenth_piece.done").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        sp.serverLevel().sendParticles(Spark.glow(0xE6D8FF, 2.4f), sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.6, 1, 0.6, 0.1);
        sp.level().playSound(null, sp.blockPosition(), Sounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1.2f, 0.7f);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.tenth_piece.desc").withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.ssbleach.tenth_piece.desc.once").withStyle(ChatFormatting.GRAY));
    }
}
