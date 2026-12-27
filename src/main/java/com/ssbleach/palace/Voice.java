package com.ssbleach.palace;

import com.shadowslavemod.api.event.AbilityActivateEvent;
import com.shadowslavemod.api.event.EssenceSpendEvent;
import com.shadowslavemod.api.event.TransformationEvent;
import com.shadowslavemod.api.transform.TransformationApi;
import com.ssbleach.SsBleach;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What players are leaning on, what's been taken from them, and what the five keepers gave them for good. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Voice {
    /** Lessons: how much of a form's upkeep is left, extra health, how much harder a form hits, and what a finished sword gains. */
    public static final float UPKEEP = 0.75f, FORM = 1.15f, FINISHED = 1.25f;
    public static final int HEALTH = 6, EDGE = 4;
    private static final UUID FED = UUID.nameUUIDFromBytes("ssbleach fed by Dama".getBytes());

    private record Taken(ResourceLocation what, long until) {
    }

    private static final Map<UUID, Map<ResourceLocation, Integer>> USED = new HashMap<>();
    private static final Map<UUID, Taken> TAKEN = new HashMap<>();
    private static final Set<UUID> SEALED = new HashSet<>();

    private Voice() {
    }

    // ---- what it hears

    /** Someone used a power. Zanpakuto call this themselves, since they aren't anyone's Aspect. */
    public static void used(ServerPlayer sp, ResourceLocation what) {
        USED.computeIfAbsent(sp.getUUID(), k -> new HashMap<>()).merge(what, 1, Integer::sum);
    }

    /** What they've used most since the last time it listened, or null. */
    public static ResourceLocation favourite(ServerPlayer sp) {
        Map<ResourceLocation, Integer> all = USED.getOrDefault(sp.getUUID(), Map.of());
        return all.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    public static void forget(ServerPlayer sp) {
        USED.remove(sp.getUUID());
        TAKEN.remove(sp.getUUID());
    }

    public static void take(ServerPlayer sp, ResourceLocation what, int ticks) {
        TAKEN.put(sp.getUUID(), new Taken(what, sp.server.overworld().getGameTime() + ticks));
        Map<ResourceLocation, Integer> all = USED.get(sp.getUUID());
        if (all != null) {
            all.remove(what); // next time it listens for something else
        }
    }

    public static boolean giveBack(ServerPlayer sp) {
        return TAKEN.remove(sp.getUUID()) != null;
    }

    public static ResourceLocation missing(ServerPlayer sp) {
        Taken t = TAKEN.get(sp.getUUID());
        return t != null && t.until > sp.server.overworld().getGameTime() ? t.what : null;
    }

    static void seal(ServerPlayer sp, boolean on) {
        if (on && SEALED.add(sp.getUUID())) {
            if (TransformationApi.isActive(sp)) {
                TransformationApi.end(sp, "sealed");
            }
        } else if (!on) {
            SEALED.remove(sp.getUUID());
        }
    }

    public static boolean sealed(ServerPlayer sp) {
        return SEALED.contains(sp.getUUID());
    }

    /** True if they can't do this now. Tells them why. */
    public static boolean blocks(ServerPlayer sp, ResourceLocation what) {
        String key = sealed(sp) ? "trial.ssbleach.quiet.sealed" : what.equals(missing(sp)) ? "entity.ssbleach.toi.has_it" : null;
        if (key != null) {
            sp.displayClientMessage(Component.translatable(key), true);
        }
        return key != null;
    }

    public static Component name(ResourceLocation what) {
        return Component.translatable("ability." + what.getNamespace() + "." + what.getPath());
    }

    @SubscribeEvent
    public static void before(AbilityActivateEvent.Pre e) {
        if (blocks(e.player(), e.getAbility())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void beforeForm(TransformationEvent.Start.Pre e) {
        if (sealed(e.player())) {
            blocks(e.player(), SsBleach.id("form"));
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void after(AbilityActivateEvent.Post e) {
        if (e.player().level().dimension() == Palace.LEVEL || missing(e.player()) != null) {
            used(e.player(), e.getAbility());
        }
    }

    // ---- what the keepers teach

    @SubscribeEvent
    public static void onEssence(EssenceSpendEvent e) {
        if (e.getSource() == EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP && Realms.done(e.player(), Trials.SPRINGS)) {
            e.setAmount(e.getAmount() * UPKEEP);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && Realms.done(sp, Trials.QUIET) && TransformationApi.isActive(sp)) {
            e.setAmount(e.getAmount() * FORM);
        }
    }

    /** The feast stays with you. It has to be put back on after every death and every login. */
    public static void feed(ServerPlayer sp) {
        AttributeInstance a = sp.getAttribute(Attributes.MAX_HEALTH);
        if (a != null) {
            boolean want = Realms.done(sp, Trials.FEAST);
            if (want && a.getModifier(FED) == null) {
                a.addTransientModifier(new AttributeModifier(FED, "Dama's cooking", HEALTH, AttributeModifier.Operation.ADDITION));
            } else if (!want) {
                a.removeModifier(FED);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            feed(sp);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            boolean full = !e.isEndConquered();
            feed(sp);
            if (full) {
                sp.setHealth(sp.getMaxHealth());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        USED.remove(e.getEntity().getUUID());
        TAKEN.remove(e.getEntity().getUUID());
        SEALED.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        USED.clear();
        TAKEN.clear();
        SEALED.clear();
    }
}
