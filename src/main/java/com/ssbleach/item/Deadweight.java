package com.ssbleach.item;

import com.ssbleach.fx.Sounds;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What Omoshi leaves: a weight on a chain. Throw it at somebody and they come to you. Throw it at a wall and you go to the wall. */
public final class Deadweight extends Item {
    static final float COST = 12;
    static final int REST = 30;
    static final double REACH = 22, SPEED = 1.9;

    private final Multimap<Attribute, AttributeModifier> hand;

    public Deadweight(Properties p) {
        super(p);
        hand = ImmutableMultimap.of(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 11, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -3, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack s) {
        return slot == EquipmentSlot.MAINHAND ? hand : super.getAttributeModifiers(slot, s);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp && !fling(sp)) {
            sp.displayClientMessage(Component.translatable("item.ssbleach.deadweight.empty", (int) COST), true);
            return InteractionResultHolder.fail(s);
        }
        p.getCooldowns().addCooldown(this, REST);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    /** @return false if they haven't the essence */
    public static boolean fling(ServerPlayer sp) {
        if (!sp.isCreative()) {
            if (PlayerSoulApi.essence(sp) < COST) {
                return false;
            }
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - COST);
        }
        ServerLevel sl = sp.serverLevel();
        Vec3 dir = sp.getLookAngle(), from = sp.getEyePosition().add(dir.scale(0.6)).add(0, -0.3, 0);
        float damage = 8 * Power.scale(sp);
        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), Sounds.WAVE.get(), SoundSource.PLAYERS, 1.4f, Sounds.near(0.6f));
        Conjured chain = Conjured.make(sl, Conjured.Kind.CHAIN, from, 0, sp, 60, 0.11f, null).painted(0xFFFFFF, 0, 1);
        Conjured.make(sl, Conjured.Kind.SINKER, from.add(0, -0.3, 0), 0, sp, 60, 0.42f, k -> {
            Vec3 hand = sp.getEyePosition().add(sp.getLookAngle().yRot(-0.5f).scale(0.6)).add(0, -0.45, 0), at = k.position(), to = at.add(dir.scale(SPEED));
            chain.setPos(hand);
            chain.point(at.add(0, 0.35, 0).subtract(hand).normalize(), (float) at.add(0, 0.35, 0).distanceTo(hand));
            if (!sp.isAlive() || sp.level() != sl || at.distanceTo(hand) > REACH) {
                chain.discard();
                return false;
            }
            HitResult wall = sl.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, k));
            Vec3 end = wall.getLocation();
            LivingEntity hit = sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, end).inflate(0.7), e -> e != sp && Foes.is(sp, e)).stream().filter(e -> e.getBoundingBox().inflate(0.45).contains(at) || e.getBoundingBox().inflate(0.45).clip(at, end).isPresent()).findFirst().orElse(null);
            if (hit != null) {
                hit.hurt(sl.damageSources().playerAttack(sp), damage);
                double held = hit.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                if (held < 0.95) {
                    yank(hit, sp.position().subtract(hit.position()), 1 - 0.6 * held);
                } else { // too heavy to move: you go to it instead
                    yank(sp, hit.position().subtract(sp.position()), 1);
                }
                ring(sl, end);
                chain.discard();
                return false;
            }
            if (wall.getType() != HitResult.Type.MISS) {
                yank(sp, end.subtract(sp.position()), 1);
                ring(sl, end);
                chain.discard();
                return false;
            }
            k.setDeltaMovement(dir.scale(SPEED));
            return true;
        }).painted(0xFF9A3C, 0, 1);
        return true;
    }

    private static void yank(LivingEntity who, Vec3 way, double share) {
        double far = way.length();
        if (far > 1.5) {
            Vec3 by = way.normalize().scale(Math.min(2.1, 0.45 + far * 0.105) * share);
            who.setDeltaMovement(by.x, Math.max(0.28, by.y + 0.24), by.z);
            who.hurtMarked = true;
            who.fallDistance = 0;
        }
    }

    private static void ring(ServerLevel sl, Vec3 at) {
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7f, 0.8f);
        sl.sendParticles(Spark.glow(0xFF9A3C, 1.2f), at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.08);
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity foe, LivingEntity by) {
        by.level().playSound(null, foe.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1, 0.6f);
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack s, net.minecraft.world.item.enchantment.Enchantment e) {
        return e.category == net.minecraft.world.item.enchantment.EnchantmentCategory.WEAPON || super.canApplyAtEnchantingTable(s, e);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.ssbleach.deadweight.desc", (int) COST).withStyle(ChatFormatting.GRAY));
    }
}
