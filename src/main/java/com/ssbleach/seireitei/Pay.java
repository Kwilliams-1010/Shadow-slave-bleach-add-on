package com.ssbleach.seireitei;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Counting and taking what a player carries. */
final class Pay {
    record Price(Item item, int count) {
    }

    private Pay() {
    }

    static boolean has(ServerPlayer sp, Price... prices) {
        if (sp.getAbilities().instabuild) {
            return true;
        }
        for (Price p : prices) {
            if (sp.getInventory().countItem(p.item) < p.count) {
                return false;
            }
        }
        return true;
    }

    /** Takes all of it or none of it. */
    static boolean take(ServerPlayer sp, Price... prices) {
        if (!has(sp, prices)) {
            return false;
        }
        if (!sp.getAbilities().instabuild) {
            for (Price p : prices) {
                sp.getInventory().clearOrCountMatchingItems(s -> s.is(p.item), p.count, sp.inventoryMenu.getCraftSlots());
            }
        }
        return true;
    }

    static void give(ServerPlayer sp, Item item, int count) {
        ItemStack s = new ItemStack(item, count);
        if (!sp.getInventory().add(s)) {
            sp.drop(s, false);
        }
    }
}
