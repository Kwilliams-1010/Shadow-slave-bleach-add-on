package com.ssbleach.nine;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Hollow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the two chapters about the nine pieces share: what's left behind by whoever ate them and whoever made them, and the ones who walk where they're called. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Nine {
    public static final ResourceLocation FACES = SsBleach.id("gathered_faces"), TENTH = SsBleach.id("tenth_piece");
    private static final String WALKS = "ssbleach_walks";

    private Nine() {
    }

    public static void register() {
        for (RegistrationResult r : new RegistrationResult[] {
                MemoryApi.register(MemoryDefinition.builder(FACES).item(FACES).rarity("legendary").color(0xB48CFF).attribute(new ResourceLocation("generic.max_health"), 4, Operation.ADDITION, EquipmentSlot.OFFHAND).build()),
                MemoryApi.register(MemoryDefinition.builder(TENTH).item(TENTH).rarity("legendary").color(0xE6D8FF).attribute(new ResourceLocation("generic.attack_damage"), 0.06, Operation.MULTIPLY_TOTAL, EquipmentSlot.OFFHAND).build())}) {
            if (!r.ok()) {
                SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
            }
        }
    }

    /** They get one, unless they've read it. */
    public static void book(ServerPlayer p, String id) {
        try {
            ResourceLocation at = SsBleach.id(id);
            LoreBooks.Book b = LoreBooks.get(at);
            if (b != null && !LoreBooks.hasSeen(p, at)) {
                ItemStack s = LoreBooks.stack(b);
                if (!p.getInventory().add(s)) {
                    p.drop(s, false);
                }
            }
        } catch (LinkageError changed) {
            SsBleach.LOG.warn("Shadow Slave's lore has changed: no book ({})", id, changed);
        }
    }

    // ---- the ones who walk

    public static boolean walking(Entity e) {
        return e.getPersistentData().getBoolean(WALKS);
    }

    /** It doesn't look at anybody any more. It only walks. */
    public static void walks(Hollow h, ServerLevel w, float power) {
        h.finalizeSpawn(w, w.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null, null);
        h.targetSelector.removeAllGoals(g -> true);
        h.goalSelector.removeAllGoals(g -> true);
        h.setTarget(null);
        h.getPersistentData().putBoolean(WALKS, true);
        h.setPersistenceRequired();
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(26 * power + 0.3 * h.getMaxHealth());
        h.setHealth(h.getMaxHealth());
        h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.27);
        h.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(110);
    }

    /** On, towards there. */
    public static void on(Hollow h, Vec3 to, double speed) {
        h.setTarget(null);
        if (h.getNavigation().isDone() || h.tickCount % 40 < 5) {
            Vec3 way = to.subtract(h.position());
            Vec3 next = way.length() > 24 ? h.position().add(way.scale(24 / way.length())) : to; // a stretch at a time
            if (!h.getNavigation().moveTo(next.x, next.y, next.z, speed / 0.62)) {
                h.getMoveControl().setWantedPosition(next.x, next.y, next.z, speed / 0.62);
            }
        }
    }

    /** Nobody finds their way back into a line once the world's been away. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.loadedFromDisk() && walking(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    static void puff(ServerLevel w, Vec3 at, int color, float size) {
        Conjured.make(w, Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 16, size, null).painted(color, 0xFFFFFF, 1);
    }
}
