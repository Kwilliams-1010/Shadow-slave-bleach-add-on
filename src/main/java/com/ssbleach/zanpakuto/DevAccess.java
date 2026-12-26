package com.ssbleach.zanpakuto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Lets the self test reach this package. Left out of the finished jar. */
public final class DevAccess {
    public static Zanpakuto mine(ServerPlayer sp) {
        return ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null);
    }

    public static Zanpakuto saveAndLoad(ServerPlayer sp) {
        return ZanpakutoStore.load(ZanpakutoStore.get(sp.server).save(new CompoundTag())).of(sp.getUUID()).orElseThrow();
    }

    public static List<Zanpakuto> oneOfEach() {
        List<Zanpakuto> out = new ArrayList<>();
        for (Style s : Style.values()) {
            for (Element e : Element.values()) {
                out.add(new Zanpakuto("Test", "Test", "Test", e, s, Trait.HEAVY, e.color, 0));
            }
        }
        return out;
    }

    public static List<net.minecraft.world.item.ItemStack> stacks() {
        return oneOfEach().stream().map(z -> {
            net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.ZANPAKUTO.get());
            s.getOrCreateTag().put("zanpakuto", ZanpakutoItem.write(z));
            s.getTag().putString("owner_name", "Tester");
            return s;
        }).toList();
    }

    /** A blade the store knows, so it doesn't fade out of the hand. */
    public static net.minecraft.world.item.ItemStack realBlade(ServerPlayer sp) {
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        store.put(sp.getUUID(), oneOfEach().get(1));
        return ZanpakutoItem.create(oneOfEach().get(1), sp, store.serial(sp.getUUID()));
    }

    public static boolean shikai(ServerPlayer sp, Zanpakuto z) {
        return Release.shikai(sp, z);
    }

    public static boolean bankai(ServerPlayer sp, Zanpakuto z) {
        return Release.bankai(sp, z);
    }

    private DevAccess() {
    }
}
