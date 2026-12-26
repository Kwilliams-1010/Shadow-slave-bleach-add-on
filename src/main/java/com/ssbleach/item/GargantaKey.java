package com.ssbleach.item;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.hueco.HuecoMundo;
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
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tears the way to Hueco Mundo open, and back again. Hold it up and don't get hit. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class GargantaKey extends Item {
    public static final int OPENING = 50, REST = 400;

    public GargantaKey(Properties p) {
        super(p);
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return OPENING;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            String no = HuecoMundo.refuses(sp);
            if (no != null) {
                sp.displayClientMessage(Component.translatable(no), true);
                return InteractionResultHolder.fail(s);
            }
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity who, ItemStack s, int left) {
        if (level instanceof ServerLevel sl) {
            // A mouth opening in the air in front of you: a black line that widens, with a pale edge.
            float open = 1 - left / (float) OPENING;
            Vec3 look = Vec3.directionFromRotation(0, who.getYRot()), side = new Vec3(-look.z, 0, look.x), c = who.position().add(look.scale(1.9)).add(0, 1.15, 0);
            for (int i = 0; i < 12; i++) {
                double a = i / 12.0 * Math.PI * 2, x = Math.cos(a) * (0.1 + 1.0 * open), y = Math.sin(a) * (0.5 + 0.75 * open) + Math.sin(a * 7) * 0.09;
                Vec3 p = c.add(side.scale(x)).add(0, y, 0), q = c.add(side.scale(x * sl.random.nextDouble() * 0.85)).add(0, y * sl.random.nextDouble() * 0.85, 0);
                sl.sendParticles(SlashWave.dust(0xE8F0FF, 0.7f), p.x, p.y, p.z, 1, 0.01, 0.01, 0.01, 0);
                sl.sendParticles(SlashWave.dust(0x05060C, 1.3f), q.x, q.y, q.z, 1, 0.03, 0.03, 0.03, 0);
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity who) {
        if (who instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, REST);
            HuecoMundo.cross(sp);
        }
        return s;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getAmount() > 0 && sp.getUseItem().getItem() instanceof GargantaKey) {
            sp.stopUsingItem();
            sp.displayClientMessage(Component.translatable("item.ssbleach.garganta_key.broken"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.garganta_key.desc").withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.ssbleach.garganta_key.down").withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("item.ssbleach.garganta_key.court").withStyle(ChatFormatting.GRAY));
    }
}
