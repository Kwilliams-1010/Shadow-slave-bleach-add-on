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

    private final boolean haori;

    public Shihakusho(Type type, boolean haori, Item.Properties p) {
        super(Cloth.ROBES, type, p);
        this.haori = haori;
    }

    public static boolean wearsSet(LivingEntity e) {
        return worn(e, EquipmentSlot.CHEST) && worn(e, EquipmentSlot.LEGS) && worn(e, EquipmentSlot.FEET);
    }

    public static boolean wearsHaori(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CAPTAINS_HAORI.get());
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

    @Override
    public String getArmorTexture(ItemStack s, Entity e, EquipmentSlot slot, @Nullable String type) {
        return "ssbleach:textures/models/armor/" + (haori ? "haori" : slot == EquipmentSlot.LEGS ? "hakama" : "robe") + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> out) {
        out.accept(new com.ssbleach.client.RobeClient());
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        if (haori) {
            out.add(Component.translatable("item.ssbleach.captains_haori.desc").withStyle(ChatFormatting.BLUE));
        }
        out.add(Component.translatable("item.ssbleach.shihakusho.set").withStyle(ChatFormatting.GRAY));
    }
}
