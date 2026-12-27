package com.ssbleach.office;

import com.shadowslavemod.api.event.AbilityActivateEvent;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The nine Aspects that belong to the town's own trades, from the lowest rank to the highest. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Offices {
    private static final BellRinger BELL = new BellRinger();
    private static final Thornwright THORN = new Thornwright();
    private static final Wirewalker WIRE = new Wirewalker();
    public static final List<Calling> ALL = List.of(new Lamplighter(), new Gravekeeper(), new KiteRunner(), BELL, THORN, WIRE, new Tidewright(), new Weighmaster(), new Wordless());
    /** Whom somebody swung their sword at, and when: their powers count as blows of the player too, and those aren't meant. */
    private static final Map<UUID, int[]> SWUNG = new HashMap<>();

    private Offices() {
    }

    public static void register() {
        ALL.forEach(Calling::register);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSwing(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !e.isCanceled()) {
            SWUNG.put(sp.getUUID(), new int[] {e.getTarget().getId(), sp.tickCount});
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof ServerPlayer sp) || e.isCanceled()) {
            return;
        }
        int[] at = SWUNG.get(sp.getUUID());
        if (at == null || at[0] != e.getEntity().getId() || at[1] != sp.tickCount) {
            return;
        }
        SWUNG.remove(sp.getUUID());
        LivingEntity who = e.getEntity();
        ResourceLocation mine = PlayerSoulApi.aspect(sp);
        if (BELL.id.equals(mine)) {
            BELL.struck(sp, who);
        } else if (THORN.id.equals(mine)) {
            THORN.struck(sp, e.getAmount());
        } else if (WIRE.id.equals(mine)) {
            WIRE.struck(sp, who, e.getAmount());
        }
    }

    @SubscribeEvent
    public static void afterAbility(AbilityActivateEvent.Post e) {
        if (e.getSlot() >= 0 && BELL.has(e.player())) {
            BELL.heard(e.player());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        SWUNG.remove(e.getEntity().getUUID());
    }
}
