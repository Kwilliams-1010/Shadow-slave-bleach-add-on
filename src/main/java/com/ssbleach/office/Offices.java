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

/** The add-on's own Aspects: whoever has one fights with their own zanpakutō. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Offices {
    private static final Banshee BELL = new Banshee();
    private static final Bloodspinner THORN = new Bloodspinner();
    private static final Wirewalker WIRE = new Wirewalker();
    public static final List<Calling> ALL = List.of(new Starcaller(), new Plaguekeeper(), new Headtaker(), BELL, THORN, WIRE, new Tidewright(), new Singularity(), new VoidEater(),
            new Impaler(), new Swordstorm(), new Hydra(), new Puppeteer(), new BoneColossus(), new NightTerror(),
            new Chainwarden(), new Harvester(), new Winterkill(), new Leviathan(), new Faultwalker(), new Faceless()); // new ones go at the end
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

    @SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        SWUNG.clear();
        ALL.forEach(Calling::forget);
    }
}
