package com.ssbleach.kin;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Spark;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The one ordinary thing a Keepsaker cares about. In their hand it's a weapon, and it gets better as they do. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Keepsake {
    private static final String TAG = "ssbleach_keepsake";
    private static final UUID HARD = UUID.fromString("4f0f7a1c-7f0e-4c53-9f0f-2a9f3d1d6b01"), QUICK = UUID.fromString("4f0f7a1c-7f0e-4c53-9f0f-2a9f3d1d6b02");
    static final double FAR = 8;

    private Keepsake() {
    }

    static boolean mine(ItemStack s, Player p) {
        return s.hasTag() && s.getTag().contains(TAG) && s.getTag().getCompound(TAG).hasUUID("owner") && s.getTag().getCompound(TAG).getUUID("owner").equals(p.getUUID());
    }

    static boolean held(ServerPlayer sp) {
        return Kindred.of(sp) == Kin.KEEPSAKER && mine(sp.getMainHandItem(), sp);
    }

    /** Something that isn't a weapon, a tool or a piece of armour already. */
    static boolean ordinary(ItemStack s) {
        return !s.isEmpty() && !(s.getItem() instanceof ZanpakutoItem) && !s.isDamageableItem() && !s.hasTag() && s.getItem().getDefaultAttributeModifiers(EquipmentSlot.MAINHAND).isEmpty() && !s.isEdible()
                && !(s.getItem() instanceof BlockItem b && b.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock);
    }

    private static ItemStack find(ServerPlayer sp) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            if (mine(sp.getInventory().getItem(i), sp)) {
                return sp.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    /** @return true if they're holding it. If they aren't, this may be where they choose it. */
    static boolean ready(ServerPlayer sp) {
        if (held(sp)) {
            return true;
        }
        ItemStack old = find(sp), s = sp.getMainHandItem();
        if (!old.isEmpty() && !sp.isShiftKeyDown()) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.keepsaker.hold", old.getHoverName()), true);
            return false;
        }
        if (!ordinary(s)) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.keepsaker.ordinary"), true);
            return false;
        }
        if (!old.isEmpty()) {
            old.removeTagKey(TAG);
        }
        bond(sp);
        return false;
    }

    static void bond(ServerPlayer sp) {
        ItemStack one = sp.getMainHandItem().split(1), rest = sp.getMainHandItem().copy();
        one.getOrCreateTagElement(TAG).putUUID("owner", sp.getUUID());
        one.getTagElement(TAG).putInt("steps", Power.steps(sp));
        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, one);
        if (!rest.isEmpty()) {
            Kindred.give(sp, rest);
        }
        sp.displayClientMessage(Component.translatable("kin.ssbleach.keepsaker.bond", one.getHoverName()), true);
        sp.serverLevel().sendParticles(Spark.glow(Kin.KEEPSAKER.color, 1.8f), sp.getX(), sp.getY() + 1.1, sp.getZ(), 30, 0.4, 0.4, 0.4, 0.06);
        sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1, 1.4f);
        Kindred.did(sp, Kin.KEEPSAKER, 0, 1);
    }

    /** Goes where you look in one step, in the air as well, and hits whoever is in the way. */
    static boolean step(ServerPlayer sp) {
        ServerLevel w = sp.serverLevel();
        Vec3 look = sp.getLookAngle(), from = sp.position(), at = from;
        for (double d = 0.5; d <= FAR; d += 0.5) {
            Vec3 to = from.add(look.scale(d));
            if (!w.noCollision(sp, sp.getDimensions(sp.getPose()).makeBoundingBox(to).deflate(0.05)) || w.clip(new ClipContext(from.add(0, 1, 0), to.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getType() != HitResult.Type.MISS || !w.getWorldBorder().isWithinBounds(to.x, to.z)) {
                break;
            }
            at = to;
        }
        double went = at.distanceTo(from);
        if (went < 1) {
            sp.displayClientMessage(Component.translatable("ability.ssbleach.flash_step.blocked"), true);
            return false;
        }
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 0; i <= went * 2; i++) {
            Vec3 p = from.lerp(at, i / (went * 2));
            hit.addAll(Foes.around(sp, p, 1.6));
            w.sendParticles(Spark.glow(Kin.KEEPSAKER.color, 1.6f), p.x, p.y + 0.9, p.z, 3, 0.15, 0.35, 0.15, 0.01);
        }
        sp.teleportTo(at.x, at.y, at.z);
        sp.resetFallDistance();
        sp.setDeltaMovement(look.x * 0.35, Math.max(0.12, look.y * 0.4), look.z * 0.35);
        sp.hurtMarked = true;
        hit.forEach(e -> e.hurt(sp.damageSources().playerAttack(sp), 6 * Power.scale(sp)));
        w.playSound(null, sp.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1, 1.5f);
        Kindred.did(sp, Kin.KEEPSAKER, 2, (int) Math.round(went));
        return true;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent e) {
        ItemStack s = e.getItemStack();
        if (e.getSlotType() == EquipmentSlot.MAINHAND && s.hasTag() && s.getTag().contains(TAG)) {
            int steps = s.getTag().getCompound(TAG).getInt("steps");
            e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(HARD, "Keepsake", 7 + 1.5 * steps, AttributeModifier.Operation.ADDITION));
            e.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(QUICK, "Keepsake", -2.1, AttributeModifier.Operation.ADDITION));
        }
    }

    /** It keeps up with its owner's rank, and is only an ordinary thing again for anybody else. */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.tickCount % 20 == 11) {
            ItemStack s = sp.getMainHandItem();
            if (s.hasTag() && s.getTag().contains(TAG)) {
                boolean mine = mine(s, sp) && Kindred.of(sp) == Kin.KEEPSAKER;
                if (!mine) {
                    s.removeTagKey(TAG);
                } else if (s.getTag().getCompound(TAG).getInt("steps") != Power.steps(sp)) {
                    s.getTagElement(TAG).putInt("steps", Power.steps(sp));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        if (e.getItemStack().hasTag() && e.getItemStack().getTag().contains(TAG)) {
            e.getToolTip().add(1, Component.translatable("kin.ssbleach.keepsaker.tag").withStyle(ChatFormatting.GOLD));
        }
    }

    /** You don't lose it by dying. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            e.getDrops().removeIf(d -> {
                if (mine(d.getItem(), p)) {
                    net.minecraft.nbt.CompoundTag k = com.ssbleach.realm.Realms.kept(p);
                    k.put(TAG, d.getItem().save(new net.minecraft.nbt.CompoundTag()));
                    return true;
                }
                return false;
            });
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && com.ssbleach.realm.Realms.kept(sp).contains(TAG)) {
            Kindred.give(sp, ItemStack.of(com.ssbleach.realm.Realms.kept(sp).getCompound(TAG)));
            com.ssbleach.realm.Realms.kept(sp).remove(TAG);
        }
    }
}
