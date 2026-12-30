package com.ssbleach.nine;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What Hitotsu leaves: nine of the ones he ate. They go round you, and one by one they go for whoever's nearest. */
public final class Gathered extends Item {
    static final float COST = 25;
    public static final int REST = 900, FACES = 9;
    static final float BITE = 11;

    public Gathered(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp && !call(sp)) {
            sp.displayClientMessage(Component.translatable("item.ssbleach.gathered_faces.empty", (int) COST), true);
            return InteractionResultHolder.fail(s);
        }
        p.getCooldowns().addCooldown(this, REST);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    /** @return false if they haven't the essence */
    public static boolean call(ServerPlayer sp) {
        if (!sp.isCreative()) {
            if (PlayerSoulApi.essence(sp) < COST) {
                return false;
            }
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - COST);
        }
        ServerLevel w = sp.serverLevel();
        float bite = BITE * Power.scale(sp);
        w.playSound(null, sp.blockPosition(), Sounds.HOLLOW_VOICE.get(), SoundSource.PLAYERS, 1.6f, 0.7f);
        for (int i = 0; i < FACES; i++) {
            int n = i;
            LivingEntity[] prey = {null};
            Conjured.make(w, Conjured.Kind.ORB, sp.position().add(0, 1.4, 0), 0, null, 400, 0.24f, k -> {
                if (!sp.isAlive() || sp.level() != w) {
                    return false;
                }
                if (prey[0] == null) {
                    double a = n * Math.PI * 2 / FACES + k.tickCount * 0.09;
                    k.setPos(sp.getX() + Math.cos(a) * 1.7, sp.getY() + 1.5 + 0.25 * Math.sin(a * 2 + k.tickCount * 0.05), sp.getZ() + Math.sin(a) * 1.7);
                    if (k.tickCount > 14 + n * 6 && k.tickCount % 4 == 0) {
                        List<LivingEntity> all = Foes.around(sp, sp.position(), 14);
                        prey[0] = all.isEmpty() ? null : all.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).orElse(null);
                    }
                    return true;
                }
                Vec3 to = prey[0].position().add(0, prey[0].getBbHeight() * 0.6, 0), way = to.subtract(k.position());
                if (!prey[0].isAlive()) {
                    prey[0] = null;
                    return true;
                }
                w.sendParticles(Spark.glow(0xB48CFF, 1.1f), k.getX(), k.getY(), k.getZ(), 1, 0.03, 0.03, 0.03, 0.01);
                if (way.length() < 1.1) {
                    prey[0].invulnerableTime = 0;
                    prey[0].hurt(w.damageSources().playerAttack(sp), bite);
                    sp.heal(1);
                    w.playSound(null, k.blockPosition(), Sounds.MASK_CRACK.get(), SoundSource.PLAYERS, 0.8f, 1.4f);
                    return false;
                }
                k.setPos(k.position().add(way.normalize().scale(Math.min(way.length(), 1.0))));
                return true;
            }).painted(0xB48CFF, 0xF2EAFF, 1);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.gathered_faces.desc", (int) COST).withStyle(ChatFormatting.GRAY));
    }
}
