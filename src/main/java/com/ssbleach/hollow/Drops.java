package com.ssbleach.hollow;

import com.ssbleach.SsBleach;
import com.ssbleach.zanpakuto.Scenes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** An ordinary monster of ours leaves one pile at the most, and it doesn't lie about for long: a server counts every pile there is, every tick. What's in it is in tools/drops.py. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Drops {
    /** A minute, where the game gives anything on the ground five. */
    public static final int LIES = 1200;

    /** How often it's the shards. */
    private static final float SHARDS = 0.5f;

    private Drops() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent e) {
        var id = EntityType.getKey(e.getEntity().getType());
        if (e.getEntity() instanceof Player || !id.getNamespace().equals(SsBleach.ID) || Scenes.bosses().contains(id.getPath()) || e.getEntity() instanceof VastoLorde) {
            return;
        }
        if (e.getEntity() instanceof Hollow h && h.eaten(e.getSource())) {
            e.getDrops().clear();
            return;
        }
        // Shadow Slave adds its shards, bones and parts to everything it counts as a creature, each in a pile of its own
        List<ItemEntity> plain = new ArrayList<>(e.getDrops().stream().filter(Drops::plain).toList());
        if (plain.isEmpty()) {
            return;
        }
        var r = e.getEntity().getRandom();
        List<ItemEntity> shards = plain.stream().filter(Drops::shard).toList(), rest = plain.stream().filter(d -> !shard(d)).toList(), ours = rest.stream().filter(d -> EntityType.getKey(e.getEntity().getType()).getNamespace().equals(ForgeRegistries.ITEMS.getKey(d.getItem().getItem()).getNamespace())).toList();
        rest = ours.isEmpty() ? rest : ours; // what they come here for goes before any old bone
        List<ItemEntity> from = rest.isEmpty() || !shards.isEmpty() && r.nextFloat() < SHARDS ? shards : rest;
        ItemEntity kept = from.get(r.nextInt(from.size()));
        if (rest.isEmpty() && r.nextFloat() >= SHARDS) { // shards alone don't come every time either
            kept = null;
        } else if (shard(kept)) {
            kept.getItem().setCount((kept.getItem().getCount() + 1) / 2);
        }
        for (ItemEntity d : plain) {
            if (d != kept) {
                e.getDrops().remove(d);
            }
        }
        if (kept != null) {
            kept.lifespan = Math.min(kept.lifespan, LIES);
        }
    }

    /** Something there's more than one of. Memories and weapons are always left. */
    private static boolean plain(ItemEntity d) {
        return d.getItem().getMaxStackSize() > 1;
    }

    private static boolean shard(ItemEntity d) {
        var id = ForgeRegistries.ITEMS.getKey(d.getItem().getItem());
        return id != null && id.getPath().endsWith("_soul_shard");
    }
}
