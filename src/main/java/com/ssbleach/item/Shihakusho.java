package com.ssbleach.item;

import com.shadowslavemod.api.event.EssenceSpendEvent;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Captains;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The black robes, and the Captain's Haori that goes over them. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Shihakusho extends ArmorItem {
    /** With the full set, Flash Step rests this share of its usual time. */
    public static final float FLASH_STEP_REST = 0.75f;
    /** In the Haori, a captain's Bankai drains this share of its usual essence, and your own Bankai lasts this much longer. */
    public static final float HAORI_UPKEEP = 0.5f, HAORI_BANKAI = 1.5f;

    private enum Cloth implements ArmorMaterial {
        ROBES;

        @Override
        public int getDurabilityForType(Type t) {
            return switch (t) {
                case HELMET -> 330;
                case CHESTPLATE -> 480;
                case LEGGINGS -> 450;
                case BOOTS -> 390;
            };
        }

        @Override
        public int getDefenseForType(Type t) {
            return switch (t) {
                case HELMET, BOOTS -> 3;
                case CHESTPLATE -> 8;
                case LEGGINGS -> 6;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.MENOS_CLOTH.get());
        }

        @Override
        public String getName() {
            return "ssbleach:shihakusho";
        }

        @Override
        public float getToughness() {
            return 1;
        }

        @Override
        public float getKnockbackResistance() {
            return 0;
        }
    }

    /** How many times Tetsu can rivet one piece, and what each time adds to its armor and toughness. */
    public static final int MOST_RIVETS = 3;
    private static final String RIVETS = "ssbleach_rivets";

    private static final String SQUAD = "ssbleach_squad";

    private final boolean haori;

    public Shihakusho(Type type, boolean haori, Item.Properties p) {
        super(Cloth.ROBES, type, p);
        this.haori = haori;
    }

    public static boolean wearsSet(LivingEntity e) {
        return worn(e, EquipmentSlot.CHEST) && worn(e, EquipmentSlot.LEGS) && worn(e, EquipmentSlot.FEET);
    }

    public static boolean wearsHaori(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CAPTAINS_HAORI.get()) || wearsCloak(e);
    }

    public static boolean wearsCloak(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CLOAK_OF_THREADS.get());
    }

    /** The cloak lets you down gently. Hold sneak to drop. */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        LivingEntity w = e.getEntity();
        if (w instanceof net.minecraft.world.entity.player.Player p && wearsCloak(p) && !p.onGround() && !p.isShiftKeyDown() && !p.getAbilities().flying && !p.isFallFlying() && !p.isInWater() && p.getDeltaMovement().y < 0) {
            if (p.getDeltaMovement().y < -0.16) {
                p.setDeltaMovement(p.getDeltaMovement().multiply(1, 0, 1).add(0, Math.max(-0.16, p.getDeltaMovement().y * 0.8), 0));
            }
            p.resetFallDistance();
        }
    }

    public static int rivets(ItemStack s) {
        return s.hasTag() ? Math.min(MOST_RIVETS, s.getTag().getInt(RIVETS)) : 0;
    }

    public static void rivet(ItemStack s) {
        s.getOrCreateTag().putInt(RIVETS, rivets(s) + 1);
    }

    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack s) {
        var base = super.getAttributeModifiers(slot, s);
        int n = rivets(s);
        if (n == 0 || slot != getEquipmentSlot()) {
            return base;
        }
        java.util.UUID id = java.util.UUID.nameUUIDFromBytes(("ssbleach rivets " + slot.getName()).getBytes());
        return com.google.common.collect.ImmutableMultimap.<net.minecraft.world.entity.ai.attributes.Attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier>builder().putAll(base)
                .put(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "Rivets", n, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION))
                .put(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS, new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, "Rivets", n, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION)).build();
    }

    private static boolean worn(LivingEntity e, EquipmentSlot slot) {
        return e.getItemBySlot(slot).getItem() instanceof Shihakusho;
    }

    @SubscribeEvent
    public static void onEssence(EssenceSpendEvent e) {
        if (e.getSource() == EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP && Captains.BANKAIS.contains(e.getWhat()) && wearsHaori(e.player())) {
            e.setAmount(e.getAmount() * HAORI_UPKEEP);
        }
    }

    /** Whose captain it was made for, or null for one off the forge. */
    @Nullable
    public static com.ssbleach.squad.Squad squad(ItemStack s) {
        return s.is(ModItems.CAPTAINS_HAORI.get()) && s.hasTag() ? com.ssbleach.squad.Squad.named(s.getTag().getString(SQUAD)) : null;
    }

    /** From now on it's that squad's coat: its color, its sign on the back, and it doesn't wear out. */
    public static ItemStack of(ItemStack s, com.ssbleach.squad.Squad q) {
        s.getOrCreateTag().putString(SQUAD, q.id());
        s.setDamageValue(0);
        return s;
    }

    @Override
    public boolean isDamageable(ItemStack s) {
        return squad(s) == null && super.isDamageable(s);
    }

    @Override
    public boolean isDamaged(ItemStack s) {
        return squad(s) == null && super.isDamaged(s);
    }

    /** A captain who puts on a plain one makes it their squad's, and one who has changed squads changes the coat. */
    @Override
    public void onArmorTick(ItemStack s, Level level, net.minecraft.world.entity.player.Player p) {
        if (haori && !level.isClientSide && p.tickCount % 40 == 7 && p instanceof net.minecraft.server.level.ServerPlayer sp && s.is(ModItems.CAPTAINS_HAORI.get())) {
            com.ssbleach.squad.Squad q = com.ssbleach.squad.Squads.of(sp);
            if (q != null && com.ssbleach.squad.Squads.seat(sp) == com.ssbleach.squad.Squads.CAPTAIN && q != squad(s)) {
                of(s, q);
                s.resetHoverName();
                sp.displayClientMessage(Component.translatable("item.ssbleach.captains_haori.made", q.title()), true);
            }
        }
    }

    @Override
    public Component getName(ItemStack s) {
        com.ssbleach.squad.Squad q = squad(s);
        return q == null ? super.getName(s) : Component.translatable("item.ssbleach.captains_haori.of", q.title());
    }

    @Override
    public String getArmorTexture(ItemStack s, Entity e, EquipmentSlot slot, @Nullable String type) {
        return "ssbleach:textures/models/armor/" + (s.is(ModItems.CLOAK_OF_THREADS.get()) ? "cloak" : haori ? "haori" + (squad(s) == null ? "" : "_" + squad(s).id()) : slot == EquipmentSlot.LEGS ? "hakama" : "robe") + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> out) {
        out.accept(new com.ssbleach.client.RobeClient());
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        if (haori) {
            out.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.BLUE));
        }
        if (rivets(s) > 0) {
            out.add(Component.translatable("item.ssbleach.shihakusho.rivets", rivets(s), MOST_RIVETS).withStyle(ChatFormatting.GOLD));
        }
        out.add(Component.translatable("item.ssbleach.shihakusho.set").withStyle(ChatFormatting.GRAY));
    }
}
