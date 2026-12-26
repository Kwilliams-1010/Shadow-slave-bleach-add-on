package com.ssbleach.item;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.seireitei.Seireitei;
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

/** Leads whoever lets it fly to the Seireitei, and home again. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class HellButterfly extends Item {
    public static final int FLIGHT = 40, REST = 200;

    public HellButterfly(Properties p) {
        super(p);
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return FLIGHT;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            String no = Seireitei.refuses(sp);
            if (no != null) {
                sp.displayClientMessage(Component.translatable(no), true);
                return InteractionResultHolder.fail(s);
            }
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1.4f);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack s, int left) {
        if (level instanceof ServerLevel sl) {
            // Two wings of light circling up around you
            double t = (FLIGHT - left) / (double) FLIGHT, r = 1.5 - t * 0.9;
            for (int i = 0; i < 6; i++) {
                double a = (FLIGHT - left + i * 0.17) * 0.42 + (i % 2) * Math.PI, y = 0.2 + t * 2 + Math.sin(a * 3) * 0.12;
                sl.sendParticles(SlashWave.dust(i % 3 == 0 ? 0xE8D8FF : 0x6A3CC8, 0.9f), who.getX() + Math.cos(a) * r, who.getY() + y, who.getZ() + Math.sin(a) * r, 1, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity who) {
        if (who instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, REST);
            Seireitei.cross(sp);
        }
        return s;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getAmount() > 0 && sp.getUseItem().getItem() instanceof HellButterfly) {
            sp.stopUsingItem();
            sp.displayClientMessage(Component.translatable("item.ssbleach.hell_butterfly.broken"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.hell_butterfly.desc").withStyle(ChatFormatting.GRAY));
    }
}
