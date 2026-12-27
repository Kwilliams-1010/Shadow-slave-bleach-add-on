package com.ssbleach.zanpakuto;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.ssbleach.combat.Power;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The sword itself. Everything that makes it one player's own is in its tag. */
public final class ZanpakutoItem extends SwordItem {
    private static final String BLADE = "zanpakuto", OWNER = "owner", OWNER_NAME = "owner_name", SERIAL = "serial", STEPS = "steps", FINAL = "final";
    private static final UUID SPEED_ID = UUID.fromString("0c6c4c54-52a5-4dbb-9d4b-6f5f1d5a7c11");

    public ZanpakutoItem(Properties p) {
        super(Tiers.DIAMOND, 3, -2.4f, p);
    }

    static ItemStack create(Zanpakuto z, ServerPlayer owner, int serial) {
        ItemStack s = new ItemStack(com.ssbleach.item.ModItems.ZANPAKUTO.get());
        CompoundTag t = s.getOrCreateTag();
        t.put(BLADE, write(z));
        t.putUUID(OWNER, owner.getUUID());
        t.putString(OWNER_NAME, owner.getGameProfile().getName());
        t.putInt(SERIAL, serial);
        t.putInt(STEPS, Power.steps(owner));
        t.putBoolean(FINAL, com.ssbleach.realm.Realms.done(owner, com.ssbleach.palace.Trials.FORGE));
        return s;
    }

    /** The same sword after a smith has worked on it. */
    static void rewrite(ItemStack s, Zanpakuto z) {
        s.getOrCreateTag().put(BLADE, write(z));
    }

    /** Kanagu's trial brings a blade to its last shape. */
    public static boolean finished(ItemStack s) {
        return s.getItem() instanceof ZanpakutoItem && s.hasTag() && s.getTag().getBoolean(FINAL);
    }

    public static void finishAll(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) {
            if (ownedBy(s, p)) {
                s.getTag().putBoolean(FINAL, true);
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return finished(s) || super.isFoil(s);
    }

    static CompoundTag write(Zanpakuto z) {
        CompoundTag t = new CompoundTag();
        t.putString("name", z.name());
        t.putString("meaning", z.meaning());
        t.putString("phrase", z.phrase());
        t.putString("element", z.element().name());
        t.putString("style", z.style().name());
        t.putString("trait", z.trait().name());
        t.putInt("color", z.color());
        t.putInt("bonus", z.bonusDamage());
        t.putInt("temper", z.temper());
        t.putInt("look", z.look());
        return t;
    }

    @Nullable
    static Zanpakuto read(CompoundTag t) {
        try {
            return new Zanpakuto(t.getString("name"), t.getString("meaning"), t.getString("phrase"), Element.valueOf(t.getString("element")),
                    com.ssbleach.zanpakuto.Style.valueOf(t.getString("style")), Trait.valueOf(t.getString("trait")), t.getInt("color"), t.getInt("bonus"), t.getInt("temper"), t.getInt("look"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    public static Zanpakuto of(ItemStack s) {
        return s.getItem() instanceof ZanpakutoItem && s.hasTag() && s.getTag().contains(BLADE) ? read(s.getTag().getCompound(BLADE)) : null;
    }

    public static boolean ownedBy(ItemStack s, Entity e) {
        return s.getItem() instanceof ZanpakutoItem && s.hasTag() && s.getTag().hasUUID(OWNER) && s.getTag().getUUID(OWNER).equals(e.getUUID());
    }

    /** False for a copy left behind after the blade was called back, or after the owner's blade was reset. */
    static boolean real(ItemStack s, Level level) {
        return s.hasTag() && s.getTag().hasUUID(OWNER) && level.getServer() != null
                && ZanpakutoStore.get(level.getServer()).serial(s.getTag().getUUID(OWNER)) == s.getTag().getInt(SERIAL);
    }

    @Override
    public void inventoryTick(ItemStack s, Level level, Entity holder, int slot, boolean selected) {
        if (level.isClientSide || holder.tickCount % 20 != 0) {
            return;
        }
        if (s.hasTag() && s.getTag().contains(BLADE) && !real(s, level)) {
            s.setCount(0);
            return;
        }
        if (holder instanceof Player p && ownedBy(s, p)) {
            int steps = Power.steps(p);
            if (s.getTag().getInt(STEPS) != steps) {
                s.getTag().putInt(STEPS, steps);
            }
            if (!finished(s) && holder instanceof ServerPlayer sp && com.ssbleach.realm.Realms.done(sp, com.ssbleach.palace.Trials.FORGE)) {
                s.getTag().putBoolean(FINAL, true);
            }
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack s, ItemEntity e) {
        if (!e.level().isClientSide && e.tickCount % 20 == 0 && s.hasTag() && s.getTag().contains(BLADE) && !real(s, e.level())) {
            e.discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        Zanpakuto z = of(s);
        if (z == null || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(s);
        }
        if (player instanceof ServerPlayer sp) {
            if (!ownedBy(s, sp)) {
                sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.not_yours"), true);
                return InteractionResultHolder.fail(s);
            }
            boolean done = sp.isShiftKeyDown() ? Release.bankai(sp, z) : Release.shikai(sp, z);
            return done ? InteractionResultHolder.success(s) : InteractionResultHolder.fail(s);
        }
        return InteractionResultHolder.consume(s);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack s) {
        Zanpakuto z = slot == EquipmentSlot.MAINHAND ? of(s) : null;
        if (z == null) {
            return super.getAttributeModifiers(slot, s);
        }
        // 7 damage at Dormant, plus the forging's luck, the Heavy trait and one for each rank after.
        double damage = 6 + z.bonusDamage() + z.temper() + (z.trait() == Trait.HEAVY ? 2 : 0) + s.getTag().getInt(STEPS) + (finished(s) ? com.ssbleach.palace.Voice.EDGE : 0);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Zanpakuto damage", damage, Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Zanpakuto speed", -2.4, Operation.ADDITION));
        if (z.trait() == Trait.SWIFT) {
            b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID, "Zanpakuto swiftness", 0.1, Operation.MULTIPLY_TOTAL));
        }
        return b.build();
    }

    @Override
    public boolean isDamageable(ItemStack s) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || from.getItem() != to.getItem();
    }

    @Override
    public Component getName(ItemStack s) {
        Zanpakuto z = of(s);
        return z == null ? super.getName(s) : Component.literal(z.name()).withStyle(Style.EMPTY.withColor(z.color()));
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        Zanpakuto z = of(s);
        if (z == null) {
            out.add(Component.translatable("zanpakuto.ssbleach.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        out.add(Component.literal(z.meaning()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        out.add(Component.translatable("zanpakuto.ssbleach.kind", Component.translatable(z.element().key()), Component.translatable(z.style().key())).withStyle(ChatFormatting.GRAY));
        out.add(Component.literal("\"" + z.phrase() + "!\"").withStyle(Style.EMPTY.withColor(z.color())));
        out.add(Component.translatable("zanpakuto.ssbleach.shikai", Component.translatable(z.style().key() + ".desc")).withStyle(ChatFormatting.BLUE));
        out.add(Component.translatable(z.element().key() + ".desc").withStyle(ChatFormatting.BLUE));
        out.add(Component.translatable(z.trait().key() + ".desc").withStyle(ChatFormatting.BLUE));
        out.add(Component.translatable("zanpakuto.ssbleach.bankai").withStyle(ChatFormatting.DARK_GRAY));
        if (finished(s)) {
            out.add(Component.translatable("zanpakuto.ssbleach.final").withStyle(ChatFormatting.GOLD));
        }
        if (z.temper() > 0) {
            out.add(Component.translatable("zanpakuto.ssbleach.temper", z.temper()).withStyle(ChatFormatting.GOLD));
        }
        out.add(Component.translatable("zanpakuto.ssbleach.owner", s.getTag().getString(OWNER_NAME)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
