package com.ssbleach.zanpakuto;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What happens in the world while a rare blade shows itself. The camera is the owner's alone (client/SceneView.java); everything it films, others see too. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Scenes {
    /** How far through it the blade opens. */
    public static final float PEAK = 0.62f;
    private static final String OFF = "scenes_off";

    private static final class Running {
        final Zanpakuto blade;
        final Vec3 at;
        final float yaw;
        final int length;
        final boolean shields;
        Runnable then;
        int t;

        Running(Zanpakuto blade, Vec3 at, float yaw, int length, boolean shields, Runnable then) {
            this.blade = blade;
            this.at = at;
            this.yaw = yaw;
            this.length = length;
            this.shields = shields;
            this.then = then;
        }

        void open() {
            Runnable r = then;
            then = null;
            if (r != null) {
                r.run();
            }
        }
    }

    private static final Map<UUID, Running> NOW = new HashMap<>();

    private Scenes() {
    }

    public static boolean in(ServerPlayer sp) {
        return NOW.containsKey(sp.getUUID());
    }

    public static boolean wanted(ServerPlayer sp) {
        return !Realms.kept(sp).getBoolean(OFF);
    }

    public static void want(ServerPlayer sp, boolean yes) {
        Realms.kept(sp).putBoolean(OFF, !yes);
    }

    /**
     * @param shields whether nothing can touch them, or they it, until it's over
     * @param then    what the blade does when it opens. It always happens, even if the scene is cut short
     * @return false if there's no scene, and whatever {@code then} was is still to be done
     */
    static boolean begin(ServerPlayer sp, Zanpakuto z, Rarity r, boolean shields, Runnable then) {
        if (r.scene == 0 || in(sp) || !wanted(sp) || sp instanceof FakePlayer && !DEV || !sp.isAlive() || sp.isPassenger()) {
            return false;
        }
        NOW.put(sp.getUUID(), new Running(z, sp.position(), sp.getYRot(), r.scene, shields, then));
        Net.scene(sp, r.scene, r.ordinal(), z, sp.getYRot());
        return true;
    }

    /** For the self test, whose player has no screen. */
    static boolean DEV;

    /** Over, one way or another. */
    public static void end(ServerPlayer sp) {
        Running s = NOW.remove(sp.getUUID());
        if (s != null) {
            Net.sceneOver(sp);
            if (sp.isAlive()) {
                s.open();
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp) {
            tick(sp);
        }
    }

    static void tick(ServerPlayer sp) {
        Running s = NOW.get(sp.getUUID());
        if (s == null) {
            return;
        }
        int t = s.t++, peak = Math.round(s.length * PEAK);
        if (t >= s.length || sp.position().distanceToSqr(s.at) > 16) { // done, or something carried them off
            end(sp);
            return;
        }
        sp.setDeltaMovement(Vec3.ZERO);
        sp.resetFallDistance();
        if (sp.position().distanceToSqr(s.at) > 0.01) {
            if (sp.connection != null) {
                sp.connection.teleport(s.at.x, s.at.y, s.at.z, s.yaw, 0);
            } else {
                sp.setPos(s.at);
            }
        }
        play(sp, s, t, peak);
        if (t == peak) {
            s.open();
        }
    }

    // ---- what each element does with its moment

    private static void piece(ServerLevel level, Vec3 at, Zanpakuto z, int how, int life, double size) {
        int light = z.element() == Element.FLAME ? 0xFFD98A : 0xFFFFFF;
        Conjured.make(level, Conjured.Kind.ART, at, level.random.nextFloat() * 360, null, life, (float) size, null).art(z.element().ordinal(), how, Arts.pale(z), light);
    }

    private static void sound(ServerPlayer sp, SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), s, SoundSource.PLAYERS, loud, pitch);
    }

    /** From the middle: out along the ground, at an angle from where they face. */
    private static Vec3 spot(Running s, double degrees, double far, double up) {
        double d = Mth.wrapDegrees(degrees);
        if (Math.abs(d) < 42) { // nothing grows between them and the camera
            d = d < 0 ? d - 42 : d + 42;
        }
        double a = Math.toRadians(s.yaw + d);
        return s.at.add(-Math.sin(a) * far, up, Math.cos(a) * far);
    }

    private static void play(ServerPlayer sp, Running s, int t, int peak) {
        ServerLevel level = sp.serverLevel();
        Zanpakuto z = s.blade;
        boolean grand = s.length >= Rarity.AGELESS.scene;
        int left = s.length - t;
        if (t == 0) {
            sound(sp, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 0.6f);
        }
        if (t == 5) {
            Conjured.seal(level, s.at, grand ? 6 : 4.5, z.element().ordinal(), z.color(), 0xFFFFFF, 1.2f, left);
            sound(sp, SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.6f);
        }
        if (t > 8 && t < peak && t % 2 == 0) { // light runs in towards the blade
            Vec3 p = spot(s, level.random.nextInt(360), 2.5 + level.random.nextDouble() * 3, 0.2 + level.random.nextDouble() * 2.6), d = s.at.add(0, 1.6, 0).subtract(p).scale(0.11);
            level.sendParticles(com.ssbleach.fx.Spark.glow(z.color(), 1.6f), p.x, p.y, p.z, 0, d.x, d.y, d.z, 1);
        }
        // eight beats, from a quarter of the way in until just before it opens
        int first = Math.round(s.length * 0.24f), gap = Math.max(2, (peak - 6 - first) / 8), beat = t >= first && (t - first) % gap == 0 ? (t - first) / gap : -1;
        if (beat >= 0 && beat < 8) {
            int stay = left + 6;
            switch (z.element()) {
                case FLAME -> { // fires light one after another, in a ring
                    piece(level, spot(s, beat * 45, 4.6, 0), z, Conjured.RISE, stay, 1 + 0.06 * beat);
                    sound(sp, SoundEvents.FIRECHARGE_USE, 0.7f, 0.6f + beat * 0.07f);
                }
                case ICE -> { // it grows outward in four lines
                    for (int k = 0; k < 4; k++) {
                        if (beat % 2 == 0) {
                            piece(level, spot(s, 45 + k * 90 + (beat % 4) * 9, 2.6 + beat * 0.7, 0), z, Conjured.RISE, stay, 0.6 + beat * 0.12);
                        }
                    }
                    sound(sp, SoundEvents.GLASS_BREAK, 0.8f, 0.5f + beat * 0.08f);
                }
                case STORM -> { // it walks round them
                    piece(level, spot(s, beat * 135, 6 - beat * 0.35, 0), z, Conjured.STRIKE, 10, 0.9);
                    sound(sp, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9f, 0.8f + beat * 0.06f);
                }
                case WIND -> {
                    piece(level, spot(s, beat * 45, 5 - beat * 0.2, 0.1), z, Conjured.SPIN, stay, 0.5 + beat * 0.07);
                    sound(sp, SoundEvents.PHANTOM_FLAP, 1, 0.6f + beat * 0.08f);
                }
                case SHADOW -> { // it closes in
                    piece(level, spot(s, beat * 45 + 22, 6.4 - beat * 0.36, 0), z, Conjured.RISE, stay, 0.75);
                    sound(sp, SoundEvents.SCULK_CLICKING, 1, 0.5f + beat * 0.05f);
                }
                case MOON -> { // one great moon behind them, and small ones round about
                    piece(level, beat == 0 ? spot(s, 180, 4.2, 0.6) : spot(s, 180 + (beat % 2 == 0 ? 1 : -1) * (22 + beat * 15), 5.2, 0.5 + (beat % 3) * 0.8), z, beat == 0 ? Conjured.RISE : Conjured.SPIN, stay, beat == 0 ? 2.1 : 0.42);
                    sound(sp, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.6f + beat * 0.09f);
                }
                case BLOOD -> {
                    piece(level, spot(s, beat * 137.5, 2.4 + beat * 0.5, 0), z, Conjured.RISE, stay, 0.7 + 0.05 * beat);
                    sound(sp, SoundEvents.CHORUS_FLOWER_GROW, 1, 0.5f + beat * 0.06f);
                }
                case STONE -> { // a wall goes up behind them
                    piece(level, spot(s, 180 + (beat % 2 == 0 ? 1 : -1) * (beat + 1) / 2 * 24, 4.8, 0), z, Conjured.RISE, stay, 1.35 - 0.06 * beat);
                    sound(sp, SoundEvents.DEEPSLATE_BREAK, 1.3f, 0.5f + beat * 0.03f);
                }
            }
        }
        if (t == peak - 8) {
            sound(sp, SoundEvents.BEACON_ACTIVATE, 1.4f, 0.8f);
        }
        if (t == peak) {
            Conjured.seal(level, s.at, grand ? 11 : 8, z.element().ordinal(), z.color(), 0xFFFFFF, grand ? 9 : 6, left + 4);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                level.sendParticles(com.ssbleach.fx.Spark.glow(i % 3 == 0 ? 0xFFFFFF : z.color(), 2), s.at.x, s.at.y + 0.6, s.at.z, 0, Math.cos(a) * 0.55, 0.08 + 0.06 * (i % 4), Math.sin(a) * 0.55, 1);
            }
            sound(sp, SoundEvents.TRIDENT_THUNDER, 1.5f, 1.1f);
            sound(sp, SoundEvents.BELL_RESONATE, 1.4f, 0.7f);
        }
        if (grand && t == peak + 14) { // it isn't finished yet
            for (int k = 0; k < 6; k++) {
                piece(level, spot(s, 55 + k * 50, 8, 0), z, z.element() == Element.STORM ? Conjured.STRIKE : Conjured.RISE, z.element() == Element.STORM ? 12 : left, 1.3);
            }
            sound(sp, SoundEvents.BELL_BLOCK, 1.6f, 0.5f);
        }
    }

    // ---- nothing interrupts it

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        Running s = NOW.get(e.getEntity().getUUID());
        if (s != null && e.getEntity() instanceof ServerPlayer sp && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (s.shields) {
                e.setCanceled(true);
            } else {
                end(sp);
            }
        } else if (e.getSource().getEntity() instanceof ServerPlayer sp && in(sp)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent e) {
        NOW.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("scenes")
                .then(Commands.literal("on").executes(c -> say(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("off").executes(c -> say(c.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("play").executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    Component no = show(sp);
                    if (no != null) {
                        c.getSource().sendFailure(no);
                        return 0;
                    }
                    return 1;
                }))));
    }

    private static int say(ServerPlayer sp, boolean yes) {
        want(sp, yes);
        sp.sendSystemMessage(Component.translatable(yes ? "scene.ssbleach.on" : "scene.ssbleach.off"));
        return 1;
    }

    /** Only to look at. Anything that hits them ends it. @return why not, or null */
    static Component show(ServerPlayer sp) {
        Zanpakuto z = ZanpakutoItem.of(sp.getMainHandItem());
        if (z == null || !ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            return Component.translatable("art.ssbleach.hold");
        }
        if (!wanted(sp)) {
            return Component.translatable("scene.ssbleach.off");
        }
        Rarity r = Rarity.of(sp.getMainHandItem());
        return begin(sp, z, r == Rarity.STEADY ? Rarity.RADIANT : r, false, null) ? null : Component.translatable("scene.ssbleach.busy");
    }
}
