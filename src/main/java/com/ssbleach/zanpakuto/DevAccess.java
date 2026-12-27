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
                out.add(new Zanpakuto("Test", "Test", "Test", e, s, Trait.HEAVY, e.color, 0, 0, 0));
            }
        }
        return out;
    }

    /** Blades as the quiz would make them. */
    public static List<net.minecraft.world.item.ItemStack> made(int count) {
        java.util.Random r = new java.util.Random(11);
        List<Zanpakuto> out = new ArrayList<>();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int i = 0; i < count; i++) {
            byte[] a = new byte[Quiz.QUESTIONS];
            Zanpakuto z;
            do {
                for (int k = 0; k < a.length; k++) {
                    a[k] = (byte) r.nextInt(Quiz.ANSWERS);
                }
                z = Zanpakuto.forge(a, r.nextLong(), names::contains);
            } while (z.element().ordinal() != i % 8);
            names.add(z.name());
            out.add(z);
        }
        return stacks(out);
    }

    public static List<net.minecraft.world.item.ItemStack> stacks() {
        return stacks(oneOfEach());
    }

    private static List<net.minecraft.world.item.ItemStack> stacks(List<Zanpakuto> all) {
        return all.stream().map(z -> {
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

    public static boolean shoot(ServerPlayer sp, net.minecraft.world.item.ItemStack s, int drawn) {
        return ZanpakutoItem.shoot(sp, s, ZanpakutoItem.of(s), drawn);
    }

    public static int form(net.minecraft.world.item.ItemStack s) {
        return ZanpakutoItem.form(s);
    }
}
