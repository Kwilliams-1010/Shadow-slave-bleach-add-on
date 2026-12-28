package com.ssbleach.item;

import com.ssbleach.hollow.Hollow;
import java.util.Comparator;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Says where the nearest Hollow is, and lights it up for a moment. */
public final class SoulPhone extends Item {
    public static final int REACH = 128, REST = 60;
    private static final String[] WAYS = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};

    public SoulPhone(Properties p) {
        super(p);
    }

    /** Names the direction from one place to another. Yaw 0 is south and turns towards the west. */
    public static String way(double dx, double dz) {
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        return WAYS[Math.floorMod((int) Math.round(yaw / 45), 8)];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            Hollow near = ((ServerLevel) level).getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(REACH), Hollow::isAlive).stream().min(Comparator.comparingDouble(h -> h.distanceToSqr(sp))).orElse(null);
            sp.getCooldowns().addCooldown(this, REST);
            if (near == null) {
                sp.displayClientMessage(Component.translatable("item.ssbleach.soul_phone.none", REACH), true);
                level.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6f, 0.7f);
            } else {
                near.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
                sp.displayClientMessage(Component.translatable("item.ssbleach.soul_phone.found", near.getName(), Math.round(near.distanceTo(sp)), Component.translatable("way.ssbleach." + way(near.getX() - sp.getX(), near.getZ() - sp.getZ()))), true);
                level.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.8f, 1.6f);
            }
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.soul_phone.desc").withStyle(ChatFormatting.GRAY));
    }
}
