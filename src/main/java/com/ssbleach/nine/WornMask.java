package com.ssbleach.nine;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/** A mask that came off whole. Hold it over your face in the desert and nobody can tell you from the rest of the line. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class WornMask extends Item {
    public static final int WEAR = 44, REST = 160;

    public WornMask(Properties p) {
        super(p);
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return WEAR;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.SPYGLASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            String no = Hall.refuses(sp);
            if (no != null) {
                sp.displayClientMessage(Component.translatable(no), true);
                return InteractionResultHolder.fail(s);
            }
            level.playSound(null, sp.blockPosition(), Sounds.MASK_ON.get(), SoundSource.PLAYERS, 1, 0.7f);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack s, int left) {
        if (level instanceof ServerLevel w && left % 2 == 0) { // the rest of the line goes by
            double t = 1 - left / (double) WEAR, a = left * 0.7;
            w.sendParticles(Spark.glow(left % 4 == 0 ? 0xF2EAFF : 0xB48CFF, 1.8f), who.getX() + Math.cos(a) * (2.4 - t), who.getY() + 1.2 + 0.4 * Math.sin(a * 2), who.getZ() + Math.sin(a) * (2.4 - t), 3, 0.1, 0.3, 0.1, 0.02);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity who) {
        if (who instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, REST);
            boolean home = sp.level().dimension() == Hall.LEVEL;
            if (Hall.cross(sp) && !home && !sp.isCreative()) {
                s.shrink(1); // it stays on the floor of the hall, with the others
            }
        }
        return s;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getAmount() > 0 && sp.getUseItem().getItem() instanceof WornMask) {
            sp.stopUsingItem();
            sp.displayClientMessage(Component.translatable("item.ssbleach.intact_mask.broken"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.intact_mask.desc").withStyle(ChatFormatting.GRAY));
    }
}
