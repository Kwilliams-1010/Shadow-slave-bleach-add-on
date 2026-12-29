package com.ssbleach.seireitei;

import com.ssbleach.item.ModItems;
import com.ssbleach.item.Shihakusho;
import com.ssbleach.seireitei.Pay.Price;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Hardens a player's own zanpakutō, cuts it a new design, and mends everything else. */
final class Smith {
    private static final String K = "talk.ssbleach.smith.";
    private static final int LOOK = 8, TEACH = 16, PER_DUST = 150;

    private Smith() {
    }

    /** What the next tempering costs. */
    static Price[] price(int temper) {
        if (temper >= 4) {
            return temper == 4 ? new Price[]{new Price(ModItems.WATCH_SILVER.get(), 8), new Price(ModItems.REISHI_DUST.get(), 40)} : new Price[]{new Price(ModItems.WATCH_SILVER.get(), 16), new Price(ModItems.HOURGLASS_STEEL.get(), 6)};
        }
        if (temper >= 2) {
            return temper == 2 ? new Price[]{new Price(ModItems.HOURGLASS_STEEL.get(), 6), new Price(ModItems.REISHI_DUST.get(), 32)} : new Price[]{new Price(ModItems.HOURGLASS_STEEL.get(), 12), new Price(ModItems.INTACT_MASK.get(), 2)};
        }
        return temper == 0 ? new Price[]{new Price(ModItems.MASK_SHARD.get(), 8), new Price(ModItems.REISHI_DUST.get(), 12)} : new Price[]{new Price(ModItems.INTACT_MASK.get(), 1), new Price(ModItems.REISHI_DUST.get(), 24)};
    }

    static Component temperLabel(ServerPlayer sp) {
        Zanpakuto z = ZanpakutoEvents.carried(sp);
        return z != null && z.temper() < Zanpakuto.SMITH_LIMIT ? Component.translatable(K + "ask.temper.cost", prices(price(z.temper()))) : Component.translatable(K + "ask.temper");
    }

    static Component temper(ServerPlayer sp, Townsfolk smith) {
        Zanpakuto z = ZanpakutoEvents.carried(sp);
        if (z == null) {
            return Component.translatable(K + "no_blade");
        }
        if (z.temper() >= Zanpakuto.SMITH_LIMIT) {
            return Component.translatable(K + "temper.enough", z.name());
        }
        if (!Pay.take(sp, price(z.temper()))) {
            return Component.translatable(K + "short", prices(price(z.temper())));
        }
        ZanpakutoEvents.reforge(sp, z.tempered());
        work(smith);
        return Component.translatable(K + "temper.done", z.name(), z.temper() + 1, Zanpakuto.SMITH_LIMIT);
    }

    /** Wherever the last one is, he makes it again, and the last one fades. He doesn't ask for anything. */
    static Component lost(ServerPlayer sp, Townsfolk smith) {
        if (!ZanpakutoEvents.recall(sp)) {
            return Component.translatable(K + "lost.no");
        }
        work(smith);
        return Component.translatable(K + "lost.done");
    }

    static Component lookLabel(ServerPlayer sp) {
        return Component.translatable(K + "ask.look", LOOK);
    }

    static Component look(ServerPlayer sp, Townsfolk smith) {
        Zanpakuto z = ZanpakutoEvents.carried(sp);
        if (z == null) {
            return Component.translatable(K + "no_blade");
        }
        Price p = new Price(ModItems.REISHI_DUST.get(), LOOK);
        if (!Pay.take(sp, p)) {
            return Component.translatable(K + "short", prices(p));
        }
        ZanpakutoEvents.reforge(sp, z.recut());
        work(smith);
        return Component.translatable(K + "look.done", z.name());
    }

    static Component teachLabel(ServerPlayer sp) {
        Zanpakuto z = ZanpakutoEvents.carried(sp);
        return z == null ? Component.translatable(K + "ask.teach") : Component.translatable(K + "ask.teach.cost", Component.translatable(z.style().twin().key()), TEACH);
    }

    /** Every blade can be released in two ways. It only ever remembers one. */
    static Component teach(ServerPlayer sp, Townsfolk smith) {
        Zanpakuto z = ZanpakutoEvents.carried(sp);
        if (z == null) {
            return Component.translatable(K + "no_blade");
        }
        Price p = new Price(ModItems.REISHI_DUST.get(), TEACH);
        if (!Pay.take(sp, p)) {
            return Component.translatable(K + "short", prices(p));
        }
        Zanpakuto now = z.retaught();
        ZanpakutoEvents.reforge(sp, now);
        work(smith);
        return Component.translatable(K + "teach.done", z.name(), Component.translatable(now.style().key() + ".desc"), now.phrase());
    }

    /** The piece they're wearing that has the fewest rivets, or null. */
    private static ItemStack toRivet(ServerPlayer sp) {
        ItemStack best = null;
        for (ItemStack s : sp.getArmorSlots()) {
            if (s.getItem() instanceof Shihakusho && Shihakusho.rivets(s) < Shihakusho.MOST_RIVETS && (best == null || Shihakusho.rivets(s) < Shihakusho.rivets(best))) {
                best = s;
            }
        }
        return best;
    }

    private static Price[] rivetPrice(ItemStack s) {
        return Shihakusho.rivets(s) == 0 ? new Price[]{new Price(ModItems.FETTER_IRON.get(), 4)} : Shihakusho.rivets(s) == 2 ? new Price[]{new Price(ModItems.DAWN_THREAD.get(), 6), new Price(ModItems.FETTER_IRON.get(), 6)} : new Price[]{new Price(ModItems.FETTER_IRON.get(), 8), new Price(ModItems.WATCH_SILVER.get(), 3)};
    }

    static Component rivetLabel(ServerPlayer sp) {
        ItemStack s = toRivet(sp);
        return s == null ? Component.translatable(K + "ask.rivet") : Component.translatable(K + "ask.rivet.cost", s.getHoverName(), prices(rivetPrice(s)));
    }

    static Component rivet(ServerPlayer sp, Townsfolk smith) {
        ItemStack s = toRivet(sp);
        if (s == null) {
            return Component.translatable(K + "rivet.nothing");
        }
        Price[] p = rivetPrice(s);
        if (!Pay.take(sp, p)) {
            return Component.translatable(K + "short", prices(p));
        }
        Shihakusho.rivet(s);
        work(smith);
        return Component.translatable(K + "rivet.done", s.getHoverName(), Shihakusho.rivets(s), Shihakusho.MOST_RIVETS);
    }

    private static List<ItemStack> worn(ServerPlayer sp) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.isDamaged() && s.isRepairable()) {
                out.add(s);
            }
        }
        return out;
    }

    private static int mendCost(List<ItemStack> worn) {
        int total = worn.stream().mapToInt(ItemStack::getDamageValue).sum();
        return total == 0 ? 0 : Math.min(32, (total + PER_DUST - 1) / PER_DUST);
    }

    static Component mendLabel(ServerPlayer sp) {
        int cost = mendCost(worn(sp));
        return cost == 0 ? Component.translatable(K + "ask.mend") : Component.translatable(K + "ask.mend.cost", cost);
    }

    static Component mend(ServerPlayer sp, Townsfolk smith) {
        List<ItemStack> worn = worn(sp);
        if (worn.isEmpty()) {
            return Component.translatable(K + "mend.nothing");
        }
        Price p = new Price(ModItems.REISHI_DUST.get(), mendCost(worn));
        if (!Pay.take(sp, p)) {
            return Component.translatable(K + "short", prices(p));
        }
        worn.forEach(s -> s.setDamageValue(0));
        work(smith);
        return Component.translatable(K + "mend.done", worn.size());
    }

    private static Component prices(Price... all) {
        var out = Component.empty();
        for (int i = 0; i < all.length; i++) {
            out.append(i == 0 ? "" : ", ").append(all[i].count() + "× ").append(all[i].item().getDescription());
        }
        return out;
    }

    private static void work(Townsfolk smith) {
        if (smith.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            smith.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            sl.playSound(null, smith.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.8f, 1.1f);
            sl.sendParticles(ParticleTypes.CRIT, smith.getX(), smith.getY() + 1.1, smith.getZ(), 24, 0.4, 0.2, 0.4, 0.3);
        }
    }
}
