package com.ssbleach.item;

import com.ssbleach.SsBleach;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SsBleach.ID);

    /** The body of the Zangetsu Memory. */
    public static final RegistryObject<Item> ZANGETSU = ITEMS.register("zangetsu",
            () -> new SwordItem(Tiers.NETHERITE, 4, -2.6f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** A player's own blade, shaped by the quiz. Never in a creative tab: a blank one belongs to nobody. */
    public static final RegistryObject<Item> ZANPAKUTO = ITEMS.register("zanpakuto",
            () -> new ZanpakutoItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {
    }

    public static void addToTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(ZANGETSU);
        }
    }
}
