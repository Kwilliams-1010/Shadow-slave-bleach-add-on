package com.ssbleach.seireitei;

import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.item.ModItems;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/** The trader takes Mask Shards and Reishi Dust. */
final class Shop implements Merchant {
    private final Townsfolk keeper;
    private final MerchantOffers offers = offers();
    private Player buyer;

    private Shop(Townsfolk keeper) {
        this.keeper = keeper;
    }

    static void open(ServerPlayer sp, Townsfolk keeper) {
        Shop s = new Shop(keeper);
        s.setTradingPlayer(sp);
        s.openTradingScreen(sp, keeper.getName(), 0);
    }

    static MerchantOffers offers() {
        MerchantOffers o = new MerchantOffers();
        ItemLike shard = ModItems.MASK_SHARD.get(), dust = ModItems.REISHI_DUST.get();
        sell(o, shard, 6, null, 0, ModItems.GARGANTA_KEY.get(), 1);
        sell(o, shard, 10, dust, 4, ModItems.SOUL_PHONE.get(), 1);
        sell(o, shard, 3, null, 0, ModItems.HELL_BUTTERFLY.get(), 1);
        sell(o, shard, 3, null, 0, dust, 2);
        sell(o, dust, 3, null, 0, shard, 2);
        sell(o, shard, 4, null, 0, ModItems.SOUL_CANDY.get(), 2);
        sell(o, shard, 5, dust, 2, ModItems.MENOS_CLOTH.get(), 1);
        sell(o, ModItems.INTACT_MASK.get(), 1, null, 0, dust, 16);
        sell(o, shard, 3, null, 0, Items.ENDER_PEARL, 1);
        sell(o, shard, 6, dust, 3, ModItems.HOLLOW_BAIT.get(), 1);
        sell(o, shard, 12, dust, 8, ModItems.REMEMBERING_GLASS.get(), 1);
        sell(o, ModItems.RIFT_SPLINTER.get(), 1, null, 0, dust, 10);
        sell(o, ModItems.RIFT_SPLINTER.get(), 6, null, 0, ModItems.GRAIN_OF_ZERO.get(), 1);
        // The same things the town is built from
        sell(o, shard, 1, null, 0, ModBlocks.PLASTER.get(), 24);
        sell(o, shard, 1, null, 0, ModBlocks.TIMBER.get(), 24);
        sell(o, shard, 1, null, 0, ModBlocks.TIMBER_PLANKS.get(), 32);
        sell(o, shard, 1, null, 0, ModBlocks.ROOF_TILES.get(), 24);
        sell(o, shard, 1, null, 0, ModBlocks.ROOF_RIDGE.get(), 16);
        sell(o, shard, 1, null, 0, ModBlocks.PAVING.get(), 32);
        sell(o, shard, 1, null, 0, ModBlocks.SHOJI.get(), 16);
        sell(o, shard, 1, null, 0, ModBlocks.TATAMI.get(), 24);
        sell(o, shard, 1, null, 0, ModBlocks.PAPER_LANTERN.get(), 6);
        sell(o, shard, 1, null, 0, ModBlocks.STONE_LANTERN.get(), 4);
        sell(o, shard, 2, null, 0, ModBlocks.SCROLL_SHELF.get(), 8);
        sell(o, shard, 1, null, 0, ModBlocks.RAKED_GRAVEL.get(), 32);
        sell(o, shard, 1, null, 0, ModBlocks.BLOSSOM_LEAVES.get(), 24);
        sell(o, shard, 1, null, 0, ModBlocks.BLOSSOM_LOG.get(), 24);
        return o;
    }

    private static void sell(MerchantOffers o, ItemLike a, int na, @Nullable ItemLike b, int nb, ItemLike what, int n) {
        o.add(new MerchantOffer(new ItemStack(a, na), b == null ? ItemStack.EMPTY : new ItemStack(b, nb), new ItemStack(what, n), 9999, 0, 0));
    }

    @Override
    public void setTradingPlayer(@Nullable Player p) {
        buyer = p;
    }

    /** Null once they walk off, which closes the screen. */
    @Nullable
    @Override
    public Player getTradingPlayer() {
        return buyer != null && keeper.isAlive() && buyer.level() == keeper.level() && buyer.distanceToSqr(keeper) < 100 ? buyer : null;
    }

    @Override
    public MerchantOffers getOffers() {
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers o) {
    }

    @Override
    public void notifyTrade(MerchantOffer o) {
        o.increaseUses();
    }

    @Override
    public void notifyTradeUpdated(ItemStack s) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return false;
    }
}
