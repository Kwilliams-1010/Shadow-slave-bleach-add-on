package com.ssbleach.ichigo;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.ability.AbilityContext;
import com.shadowslavemod.api.ability.AbilityDefinition;
import com.shadowslavemod.api.aspect.AspectDefinition;
import com.shadowslavemod.api.aspect.AspectRegistryApi;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.api.transform.TransformationDefinition;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.Foes;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.combat.Power;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.item.ModItems;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The Ichigo Aspect: its five abilities, its Bankai and the Zangetsu Memory. */
public final class Ichigo {
    public static final ResourceLocation ASPECT = SsBleach.id("ichigo");
    public static final ResourceLocation GETSUGA = SsBleach.id("getsuga_tensho");
    public static final ResourceLocation FLASH_STEP = SsBleach.id("flash_step");
    public static final ResourceLocation REIATSU = SsBleach.id("reiatsu");
    public static final ResourceLocation HOLLOW_MASK = SsBleach.id("hollow_mask");
    public static final int MASK_SLOT = 3;
    public static final ResourceLocation FINAL_GETSUGA = SsBleach.id("final_getsuga");
    public static final ResourceLocation BANKAI = SsBleach.id("tensa_zangetsu");
    public static final ResourceLocation ZANGETSU = SsBleach.id("zangetsu");

    public static final int GETSUGA_CHARGE = 30;
    /** With Zangetsu in hand a full charge takes two thirds of the time. */
    public static final int GETSUGA_CHARGE_ZANGETSU = 20;
    public static final int FLASH_STEP_BANKAI_COOLDOWN = 15;
    static final double FLASH_STEP_RANGE = 10;
    static final double REIATSU_RADIUS = 8;

    private static final int BLUE = 0x5CC4FF, WHITE = 0xF2FAFF, RED = 0xC8102E, BLACK = 0x0A0A10;

    private Ichigo() {
    }

    public static void register() {
        note(AbilityApi.register(AbilityDefinition.charged(GETSUGA, GETSUGA_CHARGE).cost(20).cooldown(100).minRank(Rank.SLEEPER)
                .onStart(c -> IchigoPassive.chargeStarted(c.player())).onActivate(Ichigo::getsuga).build()));
        note(AbilityApi.register(AbilityDefinition.instant(FLASH_STEP).cost(12).cooldown(80).minRank(Rank.AWAKENED)
                .onActivate(Ichigo::flashStep).build()));
        note(AbilityApi.register(AbilityDefinition.instant(REIATSU).cost(35).cooldown(400).minRank(Rank.ASCENDED)
                .onActivate(Ichigo::reiatsu).build()));
        note(AbilityApi.register(AbilityDefinition.instant(HOLLOW_MASK).cost(60).cooldown(1200).minRank(Rank.TRANSCENDENT)
                .onActivate(Ichigo::hollowMask).build()));
        note(AbilityApi.register(AbilityDefinition.charged(FINAL_GETSUGA, 40).cost(150).cooldown(3600).minRank(Rank.SUPREME)
                .minCharge(1f).onStart(Ichigo::finalStart).onActivate(Ichigo::finalGetsuga).build()));

        note(TransformationApi.register(TransformationDefinition.builder(BANKAI).minRank(Rank.TRANSCENDENT)
                .cost(40).upkeep(4).duration(1200).cooldown(2400)
                .modifier(Attributes.MOVEMENT_SPEED, 0.4, Operation.MULTIPLY_TOTAL)
                .modifier(Attributes.ATTACK_DAMAGE, 6, Operation.ADDITION)
                .modifier(Attributes.ATTACK_SPEED, 0.3, Operation.MULTIPLY_TOTAL)
                .onStart(Ichigo::bankaiStart).onTick(Ichigo::bankaiTick).build()));

        note(AspectRegistryApi.register(AspectDefinition.builder(ASPECT).rank(Rank.SUPREME).weight(2).rare(true)
                .ability(0, GETSUGA).ability(1, FLASH_STEP).ability(2, REIATSU).ability(MASK_SLOT, HOLLOW_MASK).ability(4, FINAL_GETSUGA)
                .passive(new IchigoPassive()).transformation(BANKAI).build()));

        note(MemoryApi.register(MemoryDefinition.builder(ZANGETSU).item(ZANGETSU).rarity("epic").color(BLUE)
                .attribute(new ResourceLocation("generic.attack_damage"), 2, Operation.ADDITION, EquipmentSlot.MAINHAND)
                // Until Hueco Mundo and its Adjuchas exist, the blade turns up on Shadow Stalkers.
                .drop(new ResourceLocation("shadowslave", "shadow_stalker"), 0.02f).build()));
    }

    private static void note(RegistrationResult r) {
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    public static boolean inBankai(ServerPlayer sp) {
        return BANKAI.equals(TransformationApi.current(sp));
    }

    static boolean holdsZangetsu(ServerPlayer sp) {
        return sp.getMainHandItem().is(ModItems.ZANGETSU.get());
    }

    private static boolean getsuga(AbilityContext c) {
        ServerPlayer sp = c.player();
        float charge = holdsZangetsu(sp) ? Math.min(1f, (c.ticks() + 1f) / GETSUGA_CHARGE_ZANGETSU) : c.charge();
        boolean bankai = inBankai(sp);
        float damage = (6 + 10 * charge) * Power.scale(sp) * (bankai ? 1.3f : 1f);
        SlashWave.Shape shape = new SlashWave.Shape(1.6, 16 + 12 * charge, 1.5 + 1.5 * charge, 0.9);
        SlashWaves.launch(new SlashWave(sp, shape, damage, bankai ? RED : BLUE, bankai ? BLACK : WHITE, e -> { }));
        sound(sp, Sounds.WAVE.get(), 1.2f, bankai ? 0.8f : 1);
        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return true;
    }

    private static boolean flashStep(AbilityContext c) {
        if (FlashStep.dash(c.player(), FLASH_STEP_RANGE)) {
            return true;
        }
        say(c.player(), "ability.ssbleach.flash_step.blocked");
        return false;
    }

    private static boolean reiatsu(AbilityContext c) {
        ServerPlayer sp = c.player();
        List<LivingEntity> near = Foes.around(sp, sp.position(), REIATSU_RADIUS);
        if (near.isEmpty()) {
            say(sp, "ability.ssbleach.reiatsu.nobody");
            return false;
        }
        float scale = Power.scale(sp);
        for (LivingEntity e : near) {
            boolean weak = e.getMaxHealth() <= 20 * scale;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, weak ? 3 : 1), sp);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, weak ? 1 : 0), sp);
            e.hurt(sp.damageSources().indirectMagic(sp, sp), (weak ? 10 : 4) * scale);
        }
        ServerLevel level = sp.serverLevel();
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            level.sendParticles(SlashWave.dust(BLUE, 1.8f), sp.getX() + Math.cos(a) * REIATSU_RADIUS, sp.getY() + 0.2,
                    sp.getZ() + Math.sin(a) * REIATSU_RADIUS, 2, 0.1, 0.8, 0.1, 0);
        }
        sound(sp, Sounds.HEARTBEAT.get(), 2f, Sounds.near(0.6f));
        return true;
    }

    private static boolean hollowMask(AbilityContext c) {
        ServerPlayer sp = c.player();
        if (HollowState.masked(sp)) { // off again, and that costs nothing
            HollowState.removeMask(sp);
            say(sp, "mask.ssbleach.off");
            return false;
        }
        HollowState.wearMask(sp);
        com.ssbleach.kin.Mastery.tell(sp, false);
        sound(sp, Sounds.MASK_ON.get(), 1, 1);
        return true;
    }

    /** It comes without being asked. */
    public static boolean maskItself(ServerPlayer sp) {
        if (!ASPECT.equals(PlayerSoulApi.aspect(sp)) || PlayerSoulApi.rank(sp).ordinal() < Rank.TRANSCENDENT.ordinal() || PlayerSoulApi.slotCooldown(sp, MASK_SLOT) > 0 || HollowState.sealLeft(sp) > 0 || HollowState.takenOver(sp)) {
            return false;
        }
        HollowState.wearMask(sp);
        com.ssbleach.kin.Mastery.tell(sp, true);
        sound(sp, Sounds.MASK_ON.get(), 1, 1);
        sound(sp, Sounds.HOLLOW_ROAR.get(), 0.8f, 1.15f);
        return true;
    }

    private static boolean finalStart(AbilityContext c) {
        say(c.player(), "ability.ssbleach.final_getsuga.gather");
        sound(c.player(), Sounds.BANKAI.get(), 1.2f, 1);
        return true;
    }

    private static boolean finalGetsuga(AbilityContext c) {
        ServerPlayer sp = c.player();
        SlashWaves.launch(new SlashWave(sp, new SlashWave.Shape(2.4, 48, 6, 2.5), 60 * Power.scale(sp), BLACK, RED, e -> { }));
        sound(sp, Sounds.LAST_BLOW.get(), 1.4f, 1);
        TransformationApi.end(sp, "final_getsuga");
        HollowState.seal(sp);
        say(sp, "ability.ssbleach.final_getsuga.sealed");
        return true;
    }

    private static void bankaiStart(ServerPlayer sp) {
        com.ssbleach.zanpakuto.Scenes.aspect(sp, "ichigo");
        ServerLevel level = sp.serverLevel();
        level.sendParticles(SlashWave.dust(BLACK, 2f), sp.getX(), sp.getY() + 1, sp.getZ(), 80, 0.8, 1.2, 0.8, 0);
        level.sendParticles(SlashWave.dust(RED, 1.6f), sp.getX(), sp.getY() + 1, sp.getZ(), 40, 1.1, 1.2, 1.1, 0);
        sound(sp, SoundEvents.WITHER_SPAWN, 0.5f, 1.6f);
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.translatable("transformation.ssbleach.tensa_zangetsu")));
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.translatable("transformation.ssbleach.bankai")));
    }

    private static void bankaiTick(ServerPlayer sp, int ticks) {
        if (ticks % 4 == 0) {
            sp.serverLevel().sendParticles(SlashWave.dust(ticks % 8 == 0 ? RED : BLACK, 1.1f), sp.getX(), sp.getY() + 0.8, sp.getZ(), 3, 0.3, 0.6, 0.3, 0);
        }
    }

    static void maskParticles(ServerPlayer sp) {
        sp.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, sp.getX(), sp.getEyeY(), sp.getZ(), 6, 0.25, 0.2, 0.25, 0);
        sp.serverLevel().sendParticles(SlashWave.dust(RED, 0.8f), sp.getX(), sp.getEyeY(), sp.getZ(), 2, 0.3, 0.2, 0.3, 0);
    }

    static void say(ServerPlayer sp, String key, Object... args) {
        sp.displayClientMessage(Component.translatable(key, args), true);
    }

    static void sound(ServerPlayer sp, SoundEvent s, float volume, float pitch) {
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), s, SoundSource.PLAYERS, volume, pitch);
    }
}
