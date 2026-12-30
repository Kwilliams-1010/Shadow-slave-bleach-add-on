package com.ssbleach.rematch;

import com.ssbleach.SsBleach;
import com.ssbleach.item.RememberingGlass;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What somebody keeps from beating one of them when it was worse than it ever was: one thing each, for good, and twice as much of it at the end. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Lessons {
    public static final int FIRST = 3, SECOND = 5;
    static final int FISHER = 0, KING = 1, KAZOE = 2, MERIDIAN = 3, OMOSHI = 4, TOI = 5, HITOTSU = 6, KUDAKI = 7;

    private Lessons() {
    }

    /** 0, 1 or 2. */
    public static int of(ServerPlayer sp, int boss) {
        int b = Rematches.best(sp, boss);
        return b >= SECOND ? 2 : b >= FIRST ? 1 : 0;
    }

    static void learned(ServerPlayer p, int k, int level) {
        String key = Rematches.K + "lesson." + RememberingGlass.ALL.get(k)[1];
        p.sendSystemMessage(Component.translatable(Rematches.K + (level == SECOND ? "lesson.more" : "lesson"), Component.translatable(key), Component.translatable(key + "." + (level == SECOND ? 2 : 1))).withStyle(ChatFormatting.LIGHT_PURPLE));
        apply(p);
    }

    private static void set(ServerPlayer sp, Attribute what, String name, double much, AttributeModifier.Operation how) {
        var a = sp.getAttribute(what);
        if (a == null) {
            return;
        }
        UUID id = UUID.nameUUIDFromBytes(("ssbleach lesson " + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        AttributeModifier was = a.getModifier(id);
        if (was != null && was.getAmount() == much) {
            return;
        }
        if (was != null) {
            a.removeModifier(id);
        }
        if (much > 0) {
            a.addTransientModifier(new AttributeModifier(id, "Lesson: " + name, much, how));
        }
    }

    static void apply(ServerPlayer sp) {
        set(sp, Attributes.ATTACK_DAMAGE, "king", 0.04 * of(sp, KING), AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(sp, Attributes.MOVEMENT_SPEED, "meridian", 0.04 * of(sp, MERIDIAN), AttributeModifier.Operation.MULTIPLY_BASE);
        set(sp, Attributes.MAX_HEALTH, "hitotsu", 0.05 * of(sp, HITOTSU), AttributeModifier.Operation.MULTIPLY_BASE);
        set(sp, Attributes.ARMOR, "omoshi", 2 * of(sp, OMOSHI), AttributeModifier.Operation.ADDITION);
        set(sp, Attributes.KNOCKBACK_RESISTANCE, "omoshi stands", 0.15 * of(sp, OMOSHI), AttributeModifier.Operation.ADDITION);
    }

    /** How much of a sword move's rest is left out. */
    public static float sooner(ServerPlayer sp) {
        return 0.075f * of(sp, KAZOE);
    }

    /** How much sooner a form is ready again. */
    public static float again(ServerPlayer sp) {
        return 0.1f * of(sp, KUDAKI);
    }

    /** How much of what a sword move costs comes back. */
    public static float cheaper(ServerPlayer sp) {
        return 0.075f * of(sp, TOI);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.tickCount % 40 == 9) {
            apply(sp);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.getHealth() < sp.getMaxHealth() * 0.4f) {
            int n = of(sp, FISHER);
            if (n > 0) {
                e.setAmount(e.getAmount() * (1 - 0.1f * n));
            }
        }
    }
}
