package com.ssbleach.captain;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.creature.CreatureDef;
import com.shadowslavemod.creature.Creatures;
import com.ssbleach.combat.Foes;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.ichigo.Ichigo;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** What the captains' powers share: hitting, freezing, and telling the player things. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Captains {
    /** Every named Bankai. The Captain's Haori helps with all of them. */
    public static final Set<ResourceLocation> BANKAIS = new HashSet<>(Set.of(Ichigo.BANKAI));

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SsBleach.ID);
    public static final RegistryObject<MobEffect> FROZEN = EFFECTS.register("frozen", () -> new Frozen(0xBFE9FF)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7d2f2c5e-5a0c-4bd8-93f1-2b0d7c1f6a11", -1, Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.FLYING_SPEED, "7d2f2c5e-5a0c-4bd8-93f1-2b0d7c1f6a12", -1, Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> BOUND = EFFECTS.register("bound", () -> new Frozen(0xFFE08A)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7d2f2c5e-5a0c-4bd8-93f1-2b0d7c1f6a13", -1, Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.FLYING_SPEED, "7d2f2c5e-5a0c-4bd8-93f1-2b0d7c1f6a14", -1, Operation.MULTIPLY_TOTAL));

    /** Can't move at all, whatever the reason. */
    private static final class Frozen extends MobEffect {
        Frozen(int color) {
            super(MobEffectCategory.HARMFUL, color);
        }

        @Override
        public boolean isDurationEffectTick(int left, int level) {
            return true;
        }

        @Override
        public void applyEffectTick(LivingEntity e, int level) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(0, Math.min(0, v.y), 0);
            if (e instanceof Mob m) {
                m.getNavigation().stop();
            }
        }
    }

    private Captains() {
    }

    public static void note(RegistrationResult r) {
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    static void say(ServerPlayer sp, String key, Object... with) {
        sp.displayClientMessage(Component.translatable(key, with), true);
    }

    static void sound(ServerPlayer sp, Vec3 at, SoundEvent s, float volume, float pitch) {
        sp.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch);
    }

    public static void title(ServerPlayer sp, String form) {
        if (com.ssbleach.zanpakuto.Scenes.in(sp)) { // the scene says it
            return;
        }
        sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("transformation.ssbleach." + form)));
        sp.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("transformation.ssbleach.bankai")));
    }

    /** Hits as the player, and isn't swallowed by the pause after another hit. */
    static boolean hit(ServerPlayer sp, LivingEntity e, float damage) {
        e.invulnerableTime = 0;
        return com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.POWERS, () -> e.hurt(sp.damageSources().playerAttack(sp), damage));
    }

    static List<LivingEntity> enemies(ServerPlayer sp, Vec3 at, double r) {
        return Foes.around(sp, at, r);
    }

    public static boolean strong(LivingEntity e) {
        try {
            CreatureDef d = e instanceof Mob m ? Creatures.def(m) : null;
            return d != null && d.boss();
        } catch (LinkageError changed) {
            return e.getMaxHealth() > 250;
        }
    }

    /** Stops them where they are. Bosses only slow down, and players break out quickly. */
    public static void freeze(ServerPlayer sp, LivingEntity e, int ticks, boolean flower) {
        if (!e.isAlive() || e.hasEffect(FROZEN.get()) && !flower) {
            return;
        }
        if (strong(e)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2), sp);
            return;
        }
        int t = e instanceof Player ? Math.min(30, ticks) : ticks;
        e.addEffect(new MobEffectInstance(FROZEN.get(), t, 0, false, false), sp);
        e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze()));
        e.clearFire();
        Conjured.make((ServerLevel) e.level(), flower ? Conjured.Kind.FLOWER : Conjured.Kind.CASE, e.position(), 0, e, t + 6, 1, c -> c.tickCount < 3 || e.hasEffect(FROZEN.get()));
        e.playSound(SoundEvents.GLASS_PLACE, 1, 0.7f);
    }

    /** Pins someone where they stand. @return false for a boss, which only slows down */
    public static boolean bind(ServerPlayer sp, LivingEntity e, int ticks) {
        if (strong(e)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2), sp);
            return false;
        }
        e.addEffect(new MobEffectInstance(BOUND.get(), e instanceof Player ? Math.min(40, ticks) : ticks, 0, false, false), sp);
        return true;
    }

    /** Someone who can't move can't hit either. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getSource().getDirectEntity() instanceof LivingEntity by && (by.hasEffect(FROZEN.get()) || by.hasEffect(BOUND.get()))) {
            e.setCanceled(true);
        }
    }

    /** The top of the ground near a height, or null if there's none within four blocks. */
    static Vec3 ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int h = (int) Math.floor(y) + 2; h >= y - 4; h--) {
            var s = level.getBlockState(p.set(Math.floor(x), h, Math.floor(z))).getCollisionShape(level, p);
            if (!s.isEmpty() && level.getBlockState(p.set(Math.floor(x), h + 1, Math.floor(z))).getCollisionShape(level, p).isEmpty()) {
                return new Vec3(x, h + s.max(net.minecraft.core.Direction.Axis.Y), z);
            }
        }
        return null;
    }

    static void burst(ServerLevel level, Spark s, Vec3 at, int n, double spread, double speed) {
        level.sendParticles(s, at.x, at.y, at.z, n, spread, spread, spread, speed);
    }
}
