package com.ssbleach.ichigo;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.aspect.AspectPassive;
import com.shadowslavemod.api.event.AbilityActivateEvent;
import com.shadowslavemod.api.event.TransformationEvent;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.item.Shihakusho;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What runs all the time: the Hollow (mask and flaw), the seal, and Zangetsu's quicker charge. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class IchigoPassive implements AspectPassive {
    static final float MASK_DAMAGE = 1.5f, TAKEOVER_DAMAGE = 1.4f, MASK_LIFESTEAL = 0.2f, MASK_LIFESTEAL_MOST = 4f;
    private static final Map<UUID, Long> CHARGING = new HashMap<>();

    static boolean chargeStarted(ServerPlayer sp) {
        CHARGING.put(sp.getUUID(), HollowState.now(sp));
        Ichigo.sound(sp, Sounds.WAVE.get(), 0.6f, Sounds.near(1.4f));
        return true;
    }

    @Override
    public void tick(ServerPlayer sp) {
        if (HollowState.tryTakeOver(sp)) {
            AbilityApi.stop(sp, "hollow");
            Ichigo.say(sp, "aspect.ssbleach.ichigo.takeover");
            Ichigo.sound(sp, Sounds.HOLLOW_ROAR.get(), 1f, Sounds.near(0.8f));
        }
        if (sp.tickCount % 5 == 0 && (HollowState.masked(sp) || HollowState.takenOver(sp))) {
            Ichigo.maskParticles(sp);
        }
        Long began = CHARGING.get(sp.getUUID());
        if (began != null) {
            if (!Ichigo.GETSUGA.equals(AbilityApi.running(sp))) {
                CHARGING.remove(sp.getUUID());
            } else if (Ichigo.holdsZangetsu(sp) && HollowState.now(sp) - began >= Ichigo.GETSUGA_CHARGE_ZANGETSU) {
                AbilityApi.release(sp, Ichigo.GETSUGA);
            }
        }
    }

    @Override
    public void tickSecond(ServerPlayer sp) {
        // The mask eats a point of health a second, but it never kills.
        float eats = com.ssbleach.kin.Mastery.eats(sp); // and less, the better they know each other
        if (sp.isAlive() && eats > 0 && HollowState.masked(sp) && sp.getHealth() > 2f) {
            sp.setHealth(Math.max(2f, sp.getHealth() - eats));
        }
    }

    @Override
    public float onDealDamage(ServerPlayer sp, LivingEntity target, DamageSource source, float amount) {
        boolean masked = HollowState.masked(sp);
        float out = amount * (masked ? MASK_DAMAGE : HollowState.takenOver(sp) ? TAKEOVER_DAMAGE : 1f);
        if (masked && sp.isAlive()) {
            sp.heal(Math.min(MASK_LIFESTEAL_MOST, Math.min(out, target.getHealth()) * MASK_LIFESTEAL));
        }
        return out;
    }

    @Override
    public void onRemoved(ServerPlayer sp) {
        CHARGING.remove(sp.getUUID());
        HollowState.removeMask(sp);
    }

    /** @return true (and says why) if Ichigo's powers won't answer right now */
    private static boolean silenced(ServerPlayer sp) {
        if (!Ichigo.ASPECT.equals(PlayerSoulApi.aspect(sp))) {
            return false;
        }
        long seal = HollowState.sealLeft(sp);
        if (seal > 0) {
            Ichigo.say(sp, "aspect.ssbleach.ichigo.sealed", (seal + 19) / 20);
            return true;
        }
        if (HollowState.takenOver(sp)) {
            Ichigo.say(sp, "aspect.ssbleach.ichigo.takeover.locked");
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void beforeAbility(AbilityActivateEvent.Pre e) {
        if (silenced(e.player())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void beforeForm(TransformationEvent.Start.Pre e) {
        if (silenced(e.player())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void afterAbility(AbilityActivateEvent.Post e) {
        ServerPlayer sp = e.player();
        if (!Ichigo.FLASH_STEP.equals(e.getAbility()) || e.getSlot() < 0) {
            return;
        }
        boolean bankai = Ichigo.inBankai(sp), robes = Shihakusho.wearsSet(sp);
        if (bankai || robes) {
            int rest = bankai ? Ichigo.FLASH_STEP_BANKAI_COOLDOWN : PlayerSoulApi.slotCooldown(sp, e.getSlot());
            PlayerSoulApi.setSlotCooldown(sp, e.getSlot(), Math.max(1, Math.round(rest * (robes ? Shihakusho.FLASH_STEP_REST : 1f))));
        }
    }
}
