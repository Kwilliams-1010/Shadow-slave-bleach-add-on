package com.ssbleach.kin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.ichigo.HollowState;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.realm.Realms;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Getting used to a mask. The longer it has been worn, the longer it stays on, until it doesn't come off at all. A Maskbearer's and the Hollow Mask teach the same thing. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Mastery {
    /** Seconds it has to have been worn for each level; how long it then stays on; how long it rests. In between, every minute counts. */
    static final int[] WORN = {0, 120, 360, 900, 2100, 4200, 7200}, LASTS = {15, 30, 60, 120, 300, 600, 600}, RESTS = {60, 55, 50, 40, 30, 20, 0};
    /** How much health a second the Hollow Mask eats. */
    private static final float[] EATS = {1, 1, 0.8f, 0.6f, 0.4f, 0.2f, 0};
    public static final int LAST = WORN.length;
    /** What a fallen enemy is worth, in seconds, and a great one. */
    static final int KILL = 5, GREAT = 60;
    /** Longer than any world will last. */
    public static final long EVER = Long.MAX_VALUE / 4;
    private static final String KEY = "mask_worn", K = "mask.ssbleach.";

    private Mastery() {
    }

    public static int worn(Player p) {
        CompoundTag t = Kindred.tag(p);
        if (!t.contains(KEY)) { // whoever fought in theirs before this was counted hasn't lost anything
            t.putInt(KEY, Math.min(WORN[3], t.getInt("mask_kills") * KILL));
        }
        return t.getInt(KEY);
    }

    /** 1 to 7. */
    public static int level(Player p) {
        int w = worn(p), l = 1;
        while (l < LAST && w >= WORN[l]) {
            l++;
        }
        return l;
    }

    public static boolean forever(Player p) {
        return level(p) == LAST;
    }

    /** Ticks it stays on, if it's put on now. */
    public static int lasts(Player p) {
        return Evolution.is(p, Kin.BEARER, 1) ? plain(p) * 3 / 2 : plain(p);
    }

    private static int plain(Player p) {
        int l = level(p);
        if (l == LAST) {
            return LASTS[LAST - 1] * 20;
        }
        float way = (worn(p) - WORN[l - 1]) / (float) (WORN[l] - WORN[l - 1]);
        return Math.round((LASTS[l - 1] + (LASTS[l] - LASTS[l - 1]) * way) * 20);
    }

    /** When it comes off, if it's put on now. */
    public static long until(Player p, long now) {
        return forever(p) ? EVER : now + lasts(p);
    }

    /** How much of a mask there is to see: 0 for all of it, 1 for half, 2 for a piece over one eye. */
    static int part(Player p) {
        int l = level(p);
        return l >= 5 ? 0 : l >= 3 ? 1 : 2;
    }

    static int rests(Player p) {
        return RESTS[level(p) - 1] * 20;
    }

    public static float eats(Player p) {
        return EATS[level(p) - 1];
    }

    private static boolean wearing(ServerPlayer sp) {
        return Kindred.masked(sp) || HollowState.masked(sp);
    }

    static void add(ServerPlayer sp, int seconds) {
        int was = level(sp);
        if (was == LAST) {
            return;
        }
        Kindred.tag(sp).putInt(KEY, Math.min(WORN[LAST - 1], worn(sp) + seconds));
        int is = level(sp);
        if (is == was) {
            return;
        }
        sp.sendSystemMessage(Component.translatable(K + "up", is, LAST, name(is)).withStyle(ChatFormatting.GOLD));
        sp.sendSystemMessage(Component.translatable(K + (is == LAST ? "ever" : "lasts"), time(lasts(sp) / 20)).withStyle(ChatFormatting.GRAY));
        sp.playNotifySound(Sounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1, 1);
        sp.serverLevel().sendParticles(Spark.glow(Kin.BEARER.color, 2.4f), sp.getX(), sp.getEyeY(), sp.getZ(), 40, 0.4, 0.4, 0.4, 0.1);
        if (is == LAST) {
            Realms.mark(sp, "mask_forever");
            Kindred.stay(sp);
            HollowState.stay(sp);
        }
    }

    // ---- what it says

    private static Component name(int level) {
        return Component.translatable(K + "level." + level);
    }

    public static MutableComponent time(int seconds) {
        return seconds < 60 ? Component.translatable(K + "seconds", seconds) : seconds % 60 == 0 ? Component.translatable(K + "minutes", seconds / 60) : Component.translatable(K + "both", seconds / 60, seconds % 60);
    }

    /** One line: the level, how long it lasts, and how far it is to the next. From numbers, so that the screen can write it too. */
    public static Component line(int level, int lasts, int more) {
        return level >= LAST ? Component.translatable(K + "line.ever", level, LAST, name(level)) : Component.translatable(K + "line", level, LAST, name(level), time(lasts), time(more));
    }

    /** What {@link #line} needs. */
    static int[] numbers(Player p) {
        int l = level(p);
        return new int[] {l, lasts(p) / 20, l == LAST ? 0 : WORN[l] - worn(p)};
    }

    /** As it goes on. */
    public static void tell(ServerPlayer sp, boolean itself) {
        if (itself) {
            sp.sendSystemMessage(Component.translatable(K + "came").withStyle(ChatFormatting.GOLD));
        }
        sp.displayClientMessage(forever(sp) ? Component.translatable(K + "on.ever") : Component.translatable(K + "on", time(lasts(sp) / 20), level(sp), LAST), true);
    }

    // ---- events

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) {
            return;
        }
        if (sp.tickCount % 5 == 1 && Ichigo.ASPECT.equals(PlayerSoulApi.aspect(sp))) { // the Hollow Mask rests from when it comes off, so that it can be taken off at any time
            boolean on = HollowState.masked(sp), was = Kindred.tag(sp).getBoolean("hollow_on");
            if (on) {
                PlayerSoulApi.setSlotCooldown(sp, Ichigo.MASK_SLOT, 0);
            } else if (was) {
                PlayerSoulApi.setSlotCooldown(sp, Ichigo.MASK_SLOT, rests(sp) * 3 / 4);
                sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.MASK_ROT.get(), SoundSource.PLAYERS, 1, 1);
            }
            if (on != was) {
                Kindred.tag(sp).putBoolean("hollow_on", on);
            }
        }
        if (sp.tickCount % 20 == 11 && sp.isAlive() && !sp.isSpectator() && wearing(sp)) {
            add(sp, 1);
        }
    }

    /** How much they've been hurt lately, and when that was. */
    private static final java.util.Map<java.util.UUID, float[]> HURT = new java.util.HashMap<>();
    /** The share of their health they have to lose before it comes; less, if they're nearly done for; and for how long a blow is remembered. */
    static final float ENOUGH = 0.35f, NEARLY = 0.12f, LOW = 0.35f;
    static final int LATELY = 200;

    /** Hurt enough, and it comes by itself. It costs nothing, but it still has to have rested. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(net.minecraftforge.event.entity.living.LivingDamageEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0 || !(e.getEntity() instanceof ServerPlayer sp) || sp.isSpectator() || Kindred.of(sp) != Kin.BEARER && !Ichigo.ASPECT.equals(PlayerSoulApi.aspect(sp))) {
            return;
        }
        float[] h = HURT.computeIfAbsent(sp.getUUID(), k -> new float[2]);
        float now = sp.tickCount, most = sp.getMaxHealth(), left = sp.getHealth() - e.getAmount();
        h[0] = now < h[1] || now - h[1] > LATELY ? e.getAmount() : h[0] + e.getAmount();
        h[1] = now;
        if (wearing(sp)) {
            h[0] = 0;
        } else if (left > 0 && (h[0] >= most * ENOUGH || left < most * LOW && h[0] >= most * NEARLY)) {
            h[0] = 0;
            if (com.ssbleach.palace.Voice.blocks(sp, Kindred.POWER)) {
                return;
            }
            if (Kindred.of(sp) != Kin.BEARER || !Kindred.mask(sp, true)) {
                Ichigo.maskItself(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        HURT.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent e) {
        if (!e.isCanceled() && e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp && e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy && wearing(sp)) {
            add(sp, e.getEntity() instanceof Hollow h && h.getMaxHealth() >= 250 ? GREAT : KILL);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("mask").executes(c -> {
            int[] n = numbers(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> line(n[0], n[1], n[2]), false);
            return n[0];
        }).then(Commands.literal("level").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("level", IntegerArgumentType.integer(1, LAST)).executes(c -> {
            ServerPlayer who = EntityArgument.getPlayer(c, "player");
            set(who, IntegerArgumentType.getInteger(c, "level"));
            int[] n = numbers(who);
            c.getSource().sendSuccess(() -> Component.empty().append(who.getDisplayName()).append(": ").append(line(n[0], n[1], n[2])), true);
            return n[0];
        }))))));
    }

    public static void set(ServerPlayer sp, int level) {
        Kindred.tag(sp).putInt(KEY, WORN[level - 1]);
        if (level == LAST) {
            Realms.mark(sp, "mask_forever");
            Kindred.stay(sp);
            HollowState.stay(sp);
        } else { // one that was on for good isn't any more
            Kindred.loosen(sp);
            HollowState.loosen(sp);
        }
    }
}
