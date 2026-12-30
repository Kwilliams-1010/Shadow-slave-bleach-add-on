package com.ssbleach.item;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Spark;
import com.ssbleach.plummet.Plummet;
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
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A weight on a string, for finding out which way is down. Let it hang and it goes on hanging, right through the floor. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class PlumbLine extends Item {
    public static final int DROP = 50, REST = 200;

    public PlumbLine(Properties p) {
        super(p);
    }

    /** Sneak with it in the Plummet and it swings the other way: up the chains. From up there it leads home. */
    private static boolean goesUp(ServerPlayer sp) {
        return sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL || sp.level().dimension() == Plummet.LEVEL && sp.isShiftKeyDown();
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return DROP;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            boolean up = goesUp(sp), room = !up && (sp.level().dimension() == com.ssbleach.nine.Room.LEVEL || com.ssbleach.nine.Room.below(sp));
            String no = room ? null : up ? com.ssbleach.palace.Palace.refuses(sp) : Plummet.refuses(sp);
            s.getOrCreateTag().putBoolean("up", up && sp.level().dimension() == Plummet.LEVEL);
            if (no != null) {
                sp.displayClientMessage(Component.translatable(no), true);
                return InteractionResultHolder.fail(s);
            }
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.CHAIN_FALL, SoundSource.PLAYERS, 2, 0.6f);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack s, int left) {
        if (level instanceof ServerLevel sl) { // the floor glows under you, in a ring that closes
            double t = (DROP - left) / (double) DROP, r = 2.2 - 1.6 * t;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + t * 5;
                sl.sendParticles(Spark.glow(0xFF9A3C, 1.1f), who.getX() + Math.cos(a) * r, who.getY() + 0.1, who.getZ() + Math.sin(a) * r, 1, 0.04, 0.02, 0.04, 0.01);
            }
            if (left % 10 == 0) {
                sl.playSound(null, who.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.5f, 0.9f - 0.5f * (float) t);
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity who) {
        if (who instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, REST);
            if (s.hasTag() && s.getTag().getBoolean("up") || goesUp(sp)) {
                com.ssbleach.palace.Palace.climb(sp);
            } else if (sp.level().dimension() == com.ssbleach.nine.Room.LEVEL || com.ssbleach.nine.Room.below(sp)) { // it hadn't got to the end
                com.ssbleach.nine.Room.cross(sp);
            } else {
                Plummet.cross(sp);
            }
        }
        return s;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getAmount() > 0 && sp.getUseItem().getItem() instanceof PlumbLine) {
            sp.stopUsingItem();
            sp.displayClientMessage(Component.translatable("item.ssbleach.plumb_line.broken"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.plumb_line.desc").withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.ssbleach.plumb_line.further").withStyle(ChatFormatting.GRAY));
    }
}
