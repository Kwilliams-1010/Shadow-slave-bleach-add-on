package com.ssbleach.zanpakuto;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.combat.Foes;
import com.ssbleach.fx.Sounds;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Ladder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a zanpakutō can be told to do, and by which key. It has one set of moves asleep, another in Shikai and a third in Bankai; the same five keys
 * always mean whichever set is out.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Moves {
    public static final int ASLEEP = 0, SHIKAI = 1, BANKAI = 2;
    /** Not moves, but they come through the same door. */
    public static final int KEY_SHIKAI = 8, KEY_BANKAI = 9, KEY_AWAY = 101;

    /** @param after chapters of the story it waits for; @param rest ticks until it can be done again */
    public record Move(String id, Rank rank, int after, int cost, int rest) {
        public ResourceLocation where() {
            return SsBleach.id("own_" + id);
        }
    }

    private static final List<List<Move>> SETS = List.of(
            List.of(new Move("first_step", Rank.SLEEPER, 0, 8, 60), new Move("turned_blade", Rank.SLEEPER, 0, 5, 80)),
            List.of(new Move("shikai", Rank.SLEEPER, 0, Release.SHIKAI_COST, Release.SHIKAI_COOLDOWN), new Move("art", Arts.ART_RANK, Ladder.ART, Arts.ART_COST, Arts.ART_REST),
                    new Move("weapon_art", Arts.WEAPON_RANK, Ladder.WEAPON_ART, Arts.WEAPON_COST, Arts.WEAPON_REST), new Move("second", Rank.ASCENDED, Ladder.ART, 25, 220)),
            List.of(new Move("kind_a", Rank.TRANSCENDENT, Ladder.BANKAI, 12, 50), new Move("kind_b", Rank.TRANSCENDENT, Ladder.BANKAI, 18, 130),
                    new Move("deep_a", Rank.TRANSCENDENT, Ladder.BANKAI, 15, 90), new Move("deep_b", Rank.TRANSCENDENT, Ladder.LAST_ACT, 20, 150), new Move("last", Rank.TRANSCENDENT, Ladder.LAST_ACT, Arts.LAST_COST, 0)));
    /** Until when a turned blade will turn something. */
    private static final Map<UUID, Integer> GUARD = new HashMap<>();
    private static final int WINDOW = 14, GAP = 6;
    private static final Map<UUID, Integer> PRESSED = new HashMap<>();
    /** What each of them was last told, so that it's only said again when it isn't true any more. */
    private static final Map<UUID, long[]> TOLD = new HashMap<>();

    private Moves() {
    }

    public static List<Move> set(int state) {
        return SETS.get(state);
    }

    public static int state(ServerPlayer sp) {
        return Release.inBankai(sp) ? BANKAI : Release.inShikai(sp) ? SHIKAI : ASLEEP;
    }

    /** What a move is called on this blade. Both sides can ask. @param real in a true Bankai */
    /** A name, and what it means. */
    static net.minecraft.network.chat.MutableComponent named(String key) {
        if (!net.minecraft.locale.Language.getInstance().has(key + ".means")) {
            return Component.translatable(key);
        }
        return Component.translatable("move.ssbleach.named", Component.translatable(key), Component.translatable(key + ".means"));
    }

    public static String key(ItemStack s, Zanpakuto z, int state, int slot, boolean real) {
        String kind = Manifest.of(z).name().toLowerCase(Locale.ROOT), el = z.element().name().toLowerCase(Locale.ROOT);
        return switch (state) {
            case ASLEEP -> "move.ssbleach." + SETS.get(0).get(slot).id();
            case SHIKAI -> slot == 0 ? z.style().key() : slot == 1 ? Arts.elementKey(z) : slot == 2 ? Arts.weaponKey(s, z) : "move.ssbleach.second." + el;
            default -> slot < 2 ? "move.ssbleach." + kind + "." + slot : slot < 4 ? "move.ssbleach.deep." + el + "." + (slot - 2) : real ? "true.ssbleach.blow." + el : Arts.lastKey(z);
        };
    }

    // ---- the keys

    /** Straight from somebody's keyboard, so nothing about it is taken for granted. */
    public static void press(ServerPlayer sp, int what) {
        if (!sp.isAlive() || sp.isSpectator() || Scenes.in(sp) || Clash.in(sp)) {
            return;
        }
        int since = sp.tickCount - PRESSED.getOrDefault(sp.getUUID(), -GAP);
        if (since >= 0 && since < GAP) {
            return;
        }
        PRESSED.put(sp.getUUID(), sp.tickCount);
        if (what != KEY_AWAY && what != Forms.KEY && Forms.on(sp) != Forms.Form.SAIGO && Forms.hushed(sp)) { // it said everything it had to say
            return;
        }
        if (what == KEY_SHIKAI) {
            Release.toggle(sp);
        } else if (what == KEY_AWAY) {
            ZanpakutoEvents.drawOrPutAway(sp);
        } else if (what == Forms.KEY) {
            Forms.press(sp);
        } else if (what == KEY_BANKAI) {
            if (Forms.on(sp) != null) {
                Arts.say(sp, "form.ssbleach.one");
                return;
            }
            Release.call(sp);
        } else {
            use(sp, what);
        }
        TOLD.remove(sp.getUUID());
        tell(sp);
    }

    /** The blade in their hand, if it's their own. Says so if it isn't. */
    static Zanpakuto held(ServerPlayer sp) {
        ItemStack s = sp.getMainHandItem();
        Zanpakuto z = ZanpakutoItem.ownedBy(s, sp) ? ZanpakutoItem.of(s) : null;
        if (z == null) {
            Arts.say(sp, "art.ssbleach.hold");
        }
        return z;
    }

    /** @return whether anything came of it */
    public static boolean use(ServerPlayer sp, int slot) {
        int state = state(sp);
        float had = PlayerSoulApi.essence(sp);
        if (!doIt(sp, slot)) {
            return false;
        }
        float sooner = com.ssbleach.rematch.Lessons.sooner(sp), back = com.ssbleach.rematch.Lessons.cheaper(sp);
        if (sooner > 0) {
            ResourceLocation what = SETS.get(state).get(slot).where();
            PlayerSoulApi.setCooldown(sp, what, Math.round(PlayerSoulApi.cooldown(sp, what) * (1 - sooner)));
        }
        if (back > 0 && had > PlayerSoulApi.essence(sp)) {
            PlayerSoulApi.giveEssence(sp, (had - PlayerSoulApi.essence(sp)) * back);
        }
        return true;
    }

    private static boolean doIt(ServerPlayer sp, int slot) {
        Zanpakuto z = held(sp);
        int state = state(sp);
        if (z == null || slot < 0 || slot >= SETS.get(state).size()) {
            return false;
        }
        if (state == SHIKAI && slot == 0) {
            return Release.shikai(sp, z);
        }
        if (state == SHIKAI && slot < 3) {
            return Arts.use(sp, slot == 2);
        }
        if (state == BANKAI && slot == 4) {
            return Ace.real(sp) ? Ace.finish(sp) : Arts.last(sp, z);
        }
        Move m = SETS.get(state).get(slot);
        float cost = m.cost * (z.trait() == Trait.CALM && state == SHIKAI ? 0.75f : 1);
        if (Ace.ending(sp) || com.ssbleach.combat.Ongoing.running(sp, "last") || !Release.ready(sp, m.where(), m.rank, m.after, cost)) {
            return false;
        }
        float power = Release.power(sp);
        double size = Ace.real(sp) ? 1.3 : 1;
        if (!switch (state) {
            case ASLEEP -> slot == 0 ? step(sp, z, power) : guard(sp);
            case SHIKAI -> Seconds.go(sp, z, power);
            default -> slot < 2 ? Manifest.order(sp, z, slot, size, power) : Deep.go(sp, z, slot - 2, size, power);
        }) {
            return false; // it has already said why
        }
        PlayerSoulApi.spend(sp, cost, m.where());
        PlayerSoulApi.setCooldown(sp, m.where(), rest(m, Ace.real(sp)));
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            com.ssbleach.palace.Voice.used(sp, m.where());
        }
        sp.swing(InteractionHand.MAIN_HAND, true);
        sp.displayClientMessage(named(key(sp.getMainHandItem(), z, state, slot, Ace.real(sp))).withStyle(c -> c.withColor(z.color())), true);
        return true;
    }

    public static int rest(Move m, boolean real) {
        return real ? m.rest * 2 / 3 : m.rest;
    }

    // ---- asleep

    /** Everybody somebody goes past on their way from here to there. */
    static List<LivingEntity> crossed(ServerPlayer sp, Vec3 from, Vec3 to, double r) {
        Set<LivingEntity> met = new HashSet<>();
        int n = Math.max(1, (int) Math.ceil(from.distanceTo(to)));
        for (int i = 0; i <= n; i++) {
            met.addAll(Foes.around(sp, from.lerp(to, i / (double) n), r));
        }
        return List.copyOf(met);
    }

    private static boolean step(ServerPlayer sp, Zanpakuto z, float power) {
        Vec3 from = sp.position();
        if (!FlashStep.dash(sp, 6)) {
            Arts.say(sp, "ability.ssbleach.flash_step.blocked");
            return false;
        }
        List<LivingEntity> met = crossed(sp, from, sp.position(), 1.7);
        Release.hit(sp, z, met, 7 * power);
        Arts.sound(sp.serverLevel(), sp.position(), met.isEmpty() ? Sounds.SLASH.get() : Sounds.CUT.get(), 1, Sounds.near(1.2f));
        return true;
    }

    private static boolean guard(ServerPlayer sp) {
        GUARD.put(sp.getUUID(), sp.tickCount + WINDOW);
        Arts.sound(sp.serverLevel(), sp.position(), Sounds.DRAW_STEEL.get(), 0.7f, Sounds.near(1.5f));
        return true;
    }

    static boolean guarding(ServerPlayer sp) {
        int until = GUARD.getOrDefault(sp.getUUID(), 0);
        return until >= sp.tickCount && until <= sp.tickCount + WINDOW;
    }

    /** What comes from the front while the blade is turned goes no further, and whoever sent it wishes they hadn't. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        Vec3 from = e.getSource().getSourcePosition();
        if (!(e.getEntity() instanceof ServerPlayer sp) || from == null || !guarding(sp) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                || Arts.flat(from.subtract(sp.position())).dot(Vec3.directionFromRotation(0, sp.getYRot())) <= 0.1) {
            return;
        }
        Zanpakuto z = ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) ? ZanpakutoItem.of(sp.getMainHandItem()) : null;
        if (z == null) {
            return;
        }
        e.setCanceled(true);
        GUARD.remove(sp.getUUID());
        sp.invulnerableTime = 12;
        PlayerSoulApi.setCooldown(sp, SETS.get(0).get(1).where(), 25); // it's ready again sooner if it was any use
        TOLD.remove(sp.getUUID());
        Vec3 at = sp.getEyePosition().add(sp.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        sp.serverLevel().sendParticles(com.ssbleach.fx.Spark.glow(0xFFF2C8, 1.4f), at.x, at.y, at.z, 26, 0.1, 0.15, 0.1, 0.22);
        Arts.ripple(sp, z, sp.position(), 2.6);
        Arts.sound(sp.serverLevel(), at, Sounds.CLASH.get(), 1.2f, Sounds.near(1.2f));
        if (e.getSource().getEntity() instanceof LivingEntity by && by != sp && Foes.is(sp, by)) {
            by.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), sp);
            by.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1), sp);
            if (by.distanceTo(sp) < 6) {
                float back = 9 * Release.power(sp);
                com.ssbleach.combat.Ongoing.start(sp, "turned", t -> { // a moment later, so that one blow isn't inside another
                    if (t == 1 && by.isAlive()) {
                        Release.hit(sp, z, List.of(by), back);
                        by.knockback(0.8, sp.getX() - by.getX(), sp.getZ() - by.getZ());
                    }
                    return t < 1;
                }, () -> { });
            }
        }
    }

    // ---- what their screen shows

    /**
     * state, true Bankai, which moves are open (bits), the game time each kind of release is ready again, when Bankai is over, whether Bankai is open, and
     * then when each move is ready again
     */
    public static long[] look(ServerPlayer sp) {
        long now = sp.level().getGameTime();
        int state = state(sp), ch = sp.isCreative() ? 99 : Ladder.chapter(sp), open = 0;
        Rank rank = PlayerSoulApi.rank(sp);
        List<Move> set = SETS.get(state);
        long[] v = new long[7 + set.size()];
        for (int i = 0; i < set.size(); i++) {
            Move m = set.get(i);
            open |= rank.atLeast(m.rank) && ch >= m.after ? 1 << i : 0;
            v[7 + i] = ready(sp, m.where(), now);
        }
        v[0] = state;
        v[1] = Ace.real(sp) ? 1 : 0;
        v[2] = open;
        v[3] = rank.atLeast(Rank.SLEEPER) ? 1 : 0;
        v[4] = ready(sp, SsBleach.id("own_bankai"), now);
        v[5] = state == BANKAI ? now + Release.left(sp) : 0;
        v[6] = rank.atLeast(Rank.TRANSCENDENT) && ch >= Ladder.BANKAI ? 1 : 0;
        return v;
    }

    private static long ready(ServerPlayer sp, ResourceLocation what, long now) {
        int cd = PlayerSoulApi.cooldown(sp, what);
        return cd > 0 ? now + cd : 0;
    }

    static void tell(ServerPlayer sp) {
        if (!ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            return;
        }
        long[] now = look(sp), was = TOLD.get(sp.getUUID());
        boolean same = was != null && was.length == now.length;
        for (int i = 0; same && i < now.length; i++) {
            same = Math.abs(now[i] - was[i]) <= (i >= 4 && i != 6 ? 3 : 0) || i >= 4 && i != 6 && now[i] == 0 && was[i] <= sp.level().getGameTime() + 3;
        }
        if (!same) {
            TOLD.put(sp.getUUID(), now);
            Net.moves(sp, now);
        }
    }

    private static void forget(UUID id) {
        GUARD.remove(id);
        PRESSED.remove(id);
        TOLD.remove(id);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        forget(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onWorld(PlayerEvent.PlayerChangedDimensionEvent e) {
        TOLD.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        forget(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        GUARD.clear();
        PRESSED.clear();
        TOLD.clear();
    }
}
