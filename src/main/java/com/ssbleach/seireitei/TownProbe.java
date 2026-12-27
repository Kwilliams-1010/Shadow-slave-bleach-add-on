package com.ssbleach.seireitei;

/** Lets the tests look inside. Left out of the jar. */
public final class TownProbe {
    public static net.minecraft.world.level.block.state.BlockState at(int x, int y, int z) {
        return Town.at(x, y, z);
    }

    public static void roll(net.minecraft.server.level.ServerLevel town) {
        Seireitei.callTheRoll(town);
    }

    public static net.minecraft.world.item.trading.MerchantOffers offers() {
        return Shop.offers();
    }

    public static net.minecraft.network.chat.Component teach(net.minecraft.server.level.ServerPlayer sp, Townsfolk smith) {
        return Smith.teach(sp, smith);
    }

    private TownProbe() {
    }
}
