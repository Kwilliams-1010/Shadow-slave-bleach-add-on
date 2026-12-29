package com.ssbleach.zanpakuto;

import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.memory.MemoryHooks;
import com.shadowslavemod.memory.Memories;
import com.shadowslavemod.memory.MemoryDef;
import com.shadowslavemod.memory.MemoryEntry;
import com.shadowslavemod.soul.SoulData;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Captains;
import com.ssbleach.realm.Ladder;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * A zanpakutō kept in the soul: one Memory that is everybody's own blade. Shadow Slave makes the sword, and this makes it the right one.
 * Where there's no room in the soul, or no soul to speak of, the sword goes on being a thing you carry.
 */
public final class Bond {
    /** Shadow Slave won't let a Memory whose name begins like this be traded away or broken up for shards, and nobody should be able to do that to a zanpakutō. */
    public static final ResourceLocation ID = SsBleach.id("relic_zanpakuto");
    private static final String TOLD = "own_memory_told", HAD = "own_tier_had";
    /** What this computer's player's own blade looks like, for the picture in the Soul Sea. Only the client writes it. */
    static CompoundTag mine;

    private Bond() {
    }

    public static void register() {
        Captains.note(MemoryApi.register(MemoryDefinition.builder(ID).item(SsBleach.id("zanpakuto")).rarity("epic").color(0xE8ECFF).hooks(new MemoryHooks() {
            @Override
            public void onSummoned(ServerPlayer sp, int tier, int level) {
                bless(sp);
            }
        }).build()));
    }

    /** Made by the Memory, whether or not it knows yet whose it is. */
    static boolean of(ItemStack s) {
        CompoundTag m = s.getTagElement("shadowslave_memory");
        return m != null && ID.toString().equals(m.getString("id"));
    }

    /** Damage for each level it has gained, and how much more its powers do. Five levels make a tier, and there are eight tiers. */
    static final float EDGE = 0.6f, POWER = 0.02f;

    /** How many times it has grown: 0 for a new one, and for a sword that isn't a Memory. */
    public static int grown(ItemStack s) {
        CompoundTag m = of(s) ? s.getTagElement("shadowslave_memory") : null;
        return m == null ? 0 : 5 * Math.max(0, m.getInt("tier") - 1) + Math.max(0, m.getInt("level") - 1);
    }

    static int tier(ItemStack s) {
        CompoundTag m = of(s) ? s.getTagElement("shadowslave_memory") : null;
        return m == null ? 1 : Math.max(1, m.getInt("tier"));
    }

    static float power(ItemStack s) {
        return 1 + POWER * grown(s);
    }

    private static SoulData soul(ServerPlayer sp) {
        return ShadowSlaveApi.untethered(sp) ? null : ShadowSlaveApi.soul(sp).filter(d -> d.getRank().isInfected()).orElse(null);
    }

    private static int index(SoulData d) {
        List<MemoryEntry> all = d.getMemories();
        for (int i = 0; i < all.size(); i++) {
            if (ID.equals(all.get(i).id)) {
                return i;
            }
        }
        return -1;
    }

    /** It can be called out of the soul: it's there, and not only put away in the vault. */
    public static boolean kept(ServerPlayer sp) {
        SoulData d = soul(sp);
        return d != null && index(d) >= 0;
    }

    /**
     * A blade can't be reforged past where its owner is in the story. Shadow Slave has no way to say no to that, so this puts it back at once, and what it cost with it.
     * One that was already past it when this began to matter stays where it is.
     */
    static void hold(ServerPlayer sp) {
        SoulData d = soul(sp);
        MemoryEntry e = d == null ? null : d.ownedMemory(ID);
        if (e == null) {
            return;
        }
        var t = com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, SsBleach.ID);
        if (!t.contains(HAD)) {
            t.putInt(HAD, e.tier);
        }
        int most = Math.max(Ladder.tier(sp), t.getInt(HAD));
        if (e.tier <= most || sp.isCreative()) {
            return;
        }
        while (e.tier > most) {
            e.tier--;
            sp.getInventory().placeItemBackInInventory(new ItemStack(Memories.reforgeItem(e.tier), Memories.reforgeCost(e.tier)));
        }
        e.level = 5;
        e.xp = 0;
        Memories.refreshSummoned(sp, e);
        bless(sp);
        com.shadowslavemod.soul.SoulDataHelper.refresh(sp);
        sp.sendSystemMessage(Component.translatable("zanpakuto.ssbleach.held", Ladder.deed(Ladder.chapter(sp) + 1)).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
    }

    /** Gives a blade its place in the soul, and swaps the one in their hands for it. */
    static void settle(ServerPlayer sp) {
        SoulData d = soul(sp);
        if (d == null) {
            return;
        }
        boolean owns = ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent();
        MemoryEntry e = d.ownedMemory(ID);
        if (!owns) {
            if (e != null) { // the blade was taken away, so its memory goes too
                int i = index(d);
                if (i >= 0) {
                    Memories.dismiss(sp, i);
                }
                com.shadowslavemod.soul.SoulDataHelper.modify(sp, x -> {
                    x.getMemories().removeIf(m -> ID.equals(m.id));
                    x.getVault().removeIf(m -> ID.equals(m.id));
                });
                com.shadowslavemod.soul.SoulDataHelper.refresh(sp);
            }
            return;
        }
        if (e == null) {
            if (!ShadowSlaveApi.grantMemory(sp, ID, 1)) {
                return;
            }
            var t = com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, SsBleach.ID);
            if (!t.getBoolean(TOLD)) {
                t.putBoolean(TOLD, true);
                sp.sendSystemMessage(Component.translatable(index(d) >= 0 ? "zanpakuto.ssbleach.memory" : "zanpakuto.ssbleach.memory.full"));
            }
        }
        int i = index(d);
        if (i < 0 || Memories.isPresent(sp, d.getMemories().get(i))) {
            return;
        }
        Inventory inv = sp.getInventory();
        for (int k = 0; k < inv.getContainerSize(); k++) {
            ItemStack s = inv.getItem(k);
            if (ZanpakutoItem.ownedBy(s, sp) && !of(s) && ZanpakutoItem.real(s, sp.level())) {
                inv.setItem(k, ItemStack.EMPTY);
                if (call(sp)) {
                    into(inv, k);
                } else if (inv.getItem(k).isEmpty()) {
                    inv.setItem(k, s); // not now, then
                }
                return;
            }
        }
    }

    private static void into(Inventory inv, int slot) {
        for (int k = 0; k < inv.getContainerSize(); k++) {
            if (k != slot && of(inv.getItem(k)) && inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, inv.getItem(k));
                inv.setItem(k, ItemStack.EMPTY);
                return;
            }
        }
    }

    /** As if it had been fed and reforged this far, wherever its owner is in the story. @return false if they have no blade in their soul */
    public static boolean grow(ServerPlayer sp, int tier, int level) {
        settle(sp);
        SoulData d = soul(sp);
        MemoryEntry e = d == null ? null : d.ownedMemory(ID);
        if (e == null) {
            return false;
        }
        com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, SsBleach.ID).putInt(HAD, tier);
        e.tier = tier;
        e.level = level;
        e.xp = 0;
        Memories.refreshSummoned(sp, e);
        bless(sp);
        com.shadowslavemod.soul.SoulDataHelper.refresh(sp);
        return true;
    }

    /** Tier times ten and its level, or 0. */
    public static int stands(ServerPlayer sp) {
        SoulData d = soul(sp);
        MemoryEntry e = d == null ? null : d.ownedMemory(ID);
        return e == null ? 0 : e.tier * 10 + e.level;
    }

    /** Back into the soul. @return false if that isn't where it's kept */
    static boolean dismiss(ServerPlayer sp) {
        SoulData d = soul(sp);
        int i = d == null ? -1 : index(d);
        if (i < 0 || !Memories.isPresent(sp, d.getMemories().get(i))) {
            return false;
        }
        Memories.dismiss(sp, i);
        return true;
    }

    /** @return true if it came */
    static boolean call(ServerPlayer sp) {
        SoulData d = soul(sp);
        int i = d == null ? -1 : index(d);
        if (i < 0) {
            return false;
        }
        Memories.summon(sp, i);
        bless(sp);
        return Memories.isPresent(sp, d.getMemories().get(i));
    }

    private static void bless(ServerPlayer sp) {
        Inventory inv = sp.getInventory();
        for (int k = 0; k < inv.getContainerSize(); k++) {
            if (of(inv.getItem(k))) {
                bless(sp, inv.getItem(k));
            }
        }
    }

    /** Turns the plain sword of the Memory into this player's own, and keeps what the Memory has grown. */
    static void bless(ServerPlayer sp, ItemStack s) {
        if (ZanpakutoItem.of(s) != null || !sp.getUUID().equals(MemoryDef.owner(s))) {
            return;
        }
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        Zanpakuto z = store.of(sp.getUUID()).orElse(null);
        if (z == null) {
            return;
        }
        store.nextSerial(sp.getUUID()); // whatever else was going round is a memory now, in the other sense
        CompoundTag t = s.getOrCreateTag(), made = ZanpakutoItem.create(z, sp, store.serial(sp.getUUID())).getTag();
        ListTag grown = new ListTag();
        for (Tag g : t.getList("AttributeModifiers", Tag.TAG_COMPOUND)) {
            String name = ((CompoundTag) g).getString("AttributeName");
            if (!((CompoundTag) g).getString("Name").startsWith("Weapon modifier") && !((CompoundTag) g).getString("Name").startsWith("Tool modifier") && !name.isEmpty()) {
                grown.add(g.copy());
            }
        }
        t.remove("AttributeModifiers"); // or the game would never ask the blade itself
        if (t.contains("display")) {
            t.getCompound("display").remove("Name");
        }
        for (String k : made.getAllKeys()) {
            t.put(k, made.get(k).copy());
        }
        if (!grown.isEmpty()) {
            t.put(ZanpakutoItem.GROWN, grown);
        }
        ZanpakutoItem.show(sp, s);
    }

    /** The client's own blade, seen in its own hands. */
    public static void seen(ItemStack s) {
        if (s.hasTag() && s.getTag().contains("zanpakuto")) {
            mine = s.getTag().getCompound("zanpakuto").copy();
        }
    }

    /** Somebody else's world: somebody else's blade. */
    public static void forget() {
        mine = null;
    }
}
