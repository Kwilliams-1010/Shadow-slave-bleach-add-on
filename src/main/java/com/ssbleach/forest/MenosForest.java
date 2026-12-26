package com.ssbleach.forest;

import com.shadowslavemod.api.RegistrationResult;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.memory.MemoryDefinition;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.hollow.Adjuchas;
import com.ssbleach.hollow.MenosGrande;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Shirotsuno;
import com.ssbleach.realm.Realms;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The way down to the Forest of Menos and up again, and when its king comes. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class MenosForest {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, SsBleach.id("menos_forest"));
    public static final ResourceLocation BLADE = SsBleach.id("shirotsuno_blade");
    /** Menos Grande and Adjuchas a player has to kill before the king comes. */
    public static final int SUBJECTS = 6;
    private static final String COUNT = "ssbleach_subjects";

    private MenosForest() {
    }

    public static void register() {
        RegistrationResult r = MemoryApi.register(MemoryDefinition.builder(BLADE).item(BLADE).rarity("epic").color(0xFF6A5A)
                .attribute(new ResourceLocation("generic.movement_speed"), 0.12, Operation.MULTIPLY_BASE, EquipmentSlot.MAINHAND).build());
        if (!r.ok()) {
            SsBleach.LOG.error("Shadow Slave refused {}: {}", r.id(), r.message());
        }
    }

    /** @return the reason the sand won't let them through, or null */
    public static String refuses(ServerPlayer sp) {
        if (sp.isCreative()) {
            return null;
        }
        return !Realms.done(sp, "fisher") ? "item.ssbleach.garganta_key.sealed" : !PlayerSoulApi.rank(sp).atLeast(Rank.ASCENDED) ? "item.ssbleach.garganta_key.ascended" : null;
    }

    public static boolean descend(ServerPlayer sp) {
        ServerLevel w = sp.server.getLevel(LEVEL);
        if (w == null) {
            return false;
        }
        Realms.move(sp, w, landing(w, sp.getBlockX(), sp.getBlockZ()), sp.getYRot());
        Realms.mark(sp, "forest");
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 4, false, false, true));
        return true;
    }

    /** An open spot on the floor, or null: room for something this wide all round it. */
    public static Vec3 open(ServerLevel w, int x, int z, double wide, double tall) {
        w.getChunk(x >> 4, z >> 4);
        int y = ForestFeatures.floor(w, x, z);
        if (y < 0) {
            return null;
        }
        Vec3 at = new Vec3(x + 0.5, y, z + 0.5);
        return w.noCollision(new AABB(at.x - wide / 2, y + 1.2, at.z - wide / 2, at.x + wide / 2, y + 1.2 + tall, at.z + wide / 2)) ? at : null;
    }

    private static Vec3 landing(ServerLevel w, int x, int z) {
        for (int i = 0; i < 80; i++) {
            double a = i * 2.4, far = 2.2 * Math.sqrt(i);
            Vec3 at = open(w, x + (int) (Math.cos(a) * far), z + (int) (Math.sin(a) * far), 3.4, 2);
            if (at != null) {
                return at;
            }
        }
        BlockPos p = new BlockPos(x, 24, z);
        BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 2, 1)).forEach(b -> w.removeBlock(b, false));
        return Vec3.atBottomCenterOf(p);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (e.getEntity().level().dimension() != LEVEL || !(e.getSource().getEntity() instanceof ServerPlayer sp) || !(e.getEntity() instanceof MenosGrande || e.getEntity() instanceof Adjuchas)) {
            return;
        }
        CompoundTag k = Realms.kept(sp);
        int n = k.getInt(COUNT) + 1;
        k.putInt(COUNT, n);
        if (n >= SUBJECTS && summon(sp, 24)) {
            k.putInt(COUNT, 0);
        } else if (n == SUBJECTS / 2) {
            sp.displayClientMessage(Component.translatable("entity.ssbleach.shirotsuno.near"), true);
        }
    }

    /** The king comes for this player. */
    public static boolean summon(ServerPlayer sp, double far) {
        ServerLevel w = sp.serverLevel();
        if (!w.getEntitiesOfClass(Shirotsuno.class, sp.getBoundingBox().inflate(160), Shirotsuno::isAlive).isEmpty()) {
            return false;
        }
        for (int i = 0; i < 48; i++) {
            double a = w.random.nextDouble() * Math.PI * 2, d = far - i * 0.25;
            Vec3 at = w.dimension() == LEVEL ? open(w, (int) Math.floor(sp.getX() + Math.cos(a) * d), (int) Math.floor(sp.getZ() + Math.sin(a) * d), 4, 4.5) : sp.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
            if (at == null) {
                continue;
            }
            Shirotsuno s = ModEntities.SHIROTSUNO.get().create(w);
            if (s == null) {
                return false;
            }
            s.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(at.x - sp.getX(), sp.getZ() - at.z)), 0);
            s.finalizeSpawn(w, w.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null, null);
            s.setTarget(sp);
            w.addFreshEntity(s);
            sp.sendSystemMessage(Component.translatable("entity.ssbleach.shirotsuno.comes"));
            sp.playNotifySound(SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.HOSTILE, 1, 0.6f);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("forest").requires(s -> s.hasPermission(2)).executes(c -> {
                    Realms.rememberHome(c.getSource().getPlayerOrException());
                    return descend(c.getSource().getPlayerOrException()) ? 1 : 0;
                }))
                .then(Commands.literal("king").requires(s -> s.hasPermission(2)).executes(c -> summon(c.getSource().getPlayerOrException(), 24) ? 1 : 0)));
    }
}
