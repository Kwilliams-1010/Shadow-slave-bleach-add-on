package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.ssbleach.SsBleach;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.net.Net;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** When the quiz opens, what its answers make, and how the blade stays with its owner. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class ZanpakutoEvents {
    /** Players the server has asked. Answers from anyone else are ignored. */
    private static final Set<UUID> ASKED = new HashSet<>();
    private static final Map<UUID, Integer> OPEN_IN = new HashMap<>();

    private ZanpakutoEvents() {
    }

    /** Every dimension this add-on makes counts as one of the Bleach realms. */
    public static boolean isRealm(ResourceKey<Level> dimension) {
        return dimension.location().getNamespace().equals(SsBleach.ID) && dimension != com.ssbleach.seam.Seam.LEVEL; // nobody stops to answer questions in there
    }

    public static boolean isAsked(ServerPlayer sp) {
        return ASKED.contains(sp.getUUID());
    }

    /** @return false if they already have a blade */
    public static boolean ask(ServerPlayer sp) {
        return ask(sp, 1);
    }

    /** @param wait ticks before the screen opens: someone who has just arrived is still looking at a loading screen */
    private static boolean ask(ServerPlayer sp, int wait) {
        if (ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent()) {
            return false;
        }
        ASKED.add(sp.getUUID());
        OPEN_IN.put(sp.getUUID(), wait);
        return true;
    }

    /** The quiz came back from the player's screen. */
    public static void answered(ServerPlayer sp, byte[] answers) {
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        if (!Quiz.valid(answers) || !ASKED.remove(sp.getUUID()) || store.of(sp.getUUID()).isPresent()) {
            return;
        }
        long seed = sp.getUUID().getMostSignificantBits() ^ sp.getUUID().getLeastSignificantBits() ^ sp.serverLevel().getSeed();
        Zanpakuto z = Zanpakuto.forge(answers, seed, store::nameTaken);
        store.put(sp.getUUID(), z);
        give(sp, z, store.serial(sp.getUUID()));
        Bond.settle(sp);
        com.ssbleach.realm.Realms.mark(sp, "named");
        com.ssbleach.kin.Kindred.hint(sp, answers);
        HuecoMundo.quizDone(sp);
        Rarity r = Rarity.of(z);
        if (!Scenes.born(sp, z)) {
            sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(z.meaning())));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal(z.name()).withStyle(s -> s.withColor(z.color()))));
        }
        sp.sendSystemMessage(Component.translatable("quiz.ssbleach.done", Component.literal(z.name()).withStyle(s -> s.withColor(z.color())), z.phrase()));
        if (r != Rarity.STEADY) {
            sp.sendSystemMessage(Component.translatable(r.key() + ".born").withStyle(s -> s.withColor(r.color)));
        }
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), Sounds.DRAW_STEEL.get(), SoundSource.PLAYERS, 1, 1);
    }

    private static void give(ServerPlayer sp, Zanpakuto z, int serial) {
        ItemStack s = ZanpakutoItem.create(z, sp, serial);
        if (!sp.getInventory().add(s)) {
            sp.drop(s, false);
        }
    }

    /** The blade this player has with them, or null. */
    public static Zanpakuto carried(ServerPlayer sp) {
        return carries(sp) ? ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null) : null;
    }

    /** Changes a player's blade everywhere it's written down. */
    public static void reforge(ServerPlayer sp, Zanpakuto now) {
        ZanpakutoStore.get(sp.server).change(sp.getUUID(), now);
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (ZanpakutoItem.ownedBy(s, sp) && ZanpakutoItem.real(s, sp.level())) {
                ZanpakutoItem.rewrite(s, now);
            }
        }
    }

    /** They have a blade, and it isn't on them. */
    public static boolean missing(ServerPlayer sp) {
        return !carries(sp) && ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent();
    }

    public static boolean carries(ServerPlayer sp) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (ZanpakutoItem.ownedBy(s, sp) && ZanpakutoItem.real(s, sp.level())) {
                return true;
            }
        }
        return false;
    }

    /** Set when somebody dies without their blade on them: it was put away, or it's in a chest, and that's where it stays. */
    private static final String LEFT = "ssbleach_blade_left";

    /** Sends the blade away until its owner calls it. Nothing else brings it back. @return false if they haven't got it with them */
    public static boolean putAway(ServerPlayer sp) {
        if (!carries(sp)) {
            return false;
        }
        Release.sleep(sp);
        if (!Bond.dismiss(sp)) {
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                if (ZanpakutoItem.ownedBy(sp.getInventory().getItem(i), sp)) {
                    sp.getInventory().setItem(i, ItemStack.EMPTY);
                }
            }
            ZanpakutoStore.get(sp.server).nextSerial(sp.getUUID());
        }
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), Sounds.DRAW_STEEL.get(), SoundSource.PLAYERS, 0.6f, 0.7f);
        return true;
    }

    /** The key for it: away if it's here, here if it's away. */
    static void drawOrPutAway(ServerPlayer sp) {
        if (Forms.on(sp) != null) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.not_now"), true);
        } else if (putAway(sp)) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.away"), true);
        } else if (recall(sp)) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.drawn"), true);
        } else {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.none"), true);
        }
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            com.ssbleach.realm.Realms.kept(sp).putBoolean(LEFT, !carries(sp));
        }
    }

    /** Brings the blade back to its owner's hands. Any copy left elsewhere fades. */
    public static boolean recall(ServerPlayer sp) {
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        Optional<Zanpakuto> z = store.of(sp.getUUID());
        if (z.isEmpty() || carries(sp)) {
            return false;
        }
        if (Bond.kept(sp)) {
            return Bond.call(sp);
        }
        store.nextSerial(sp.getUUID());
        give(sp, z.get(), store.serial(sp.getUUID()));
        return true;
    }

    @SubscribeEvent
    public static void onEnterRealm(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && isRealm(e.getTo()) && !com.ssbleach.realm.Ladder.leaving(sp)) {
            if (!ask(sp, 50) && ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent()) {
                com.ssbleach.realm.Realms.mark(sp, "named");
            }
        }
    }

    /** Logged out in the middle of the quiz: it opens again. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && isRealm(sp.level().dimension())) {
            ask(sp, 50);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && sp.isAlive()) {
            Bond.hold(sp);
            if (sp.tickCount % 4 == 0) {
                Moves.tell(sp);
            }
            if (sp.tickCount % 60 == 31) {
                Bond.settle(sp);
            }
        }
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && !OPEN_IN.isEmpty()) {
            Integer left = OPEN_IN.computeIfPresent(sp.getUUID(), (k, v) -> v - 1);
            if (left != null && left <= 0) {
                OPEN_IN.remove(sp.getUUID());
                Net.openQuiz(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ASKED.remove(e.getEntity().getUUID());
        OPEN_IN.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Player p) {
            e.getDrops().removeIf(d -> ZanpakutoItem.ownedBy(d.getItem(), p));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !e.isEndConquered()) {
            Release.sleep(sp);
            if (!com.ssbleach.realm.Realms.kept(sp).getBoolean(LEFT)) {
                recall(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            Zanpakuto z = ZanpakutoItem.of(sp.getMainHandItem());
            if (z != null && z.trait() == Trait.THIRST) {
                sp.heal(Math.min(3f, e.getAmount() * 0.1f));
            }
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach")
                .then(Commands.literal("quiz").executes(c -> {
                    if (ask(c.getSource().getPlayerOrException())) {
                        return 1;
                    }
                    c.getSource().sendFailure(Component.translatable("quiz.ssbleach.already"));
                    return 0;
                }).then(Commands.literal("reset").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer who = EntityArgument.getPlayer(c, "player");
                    boolean had = ZanpakutoStore.get(who.server).remove(who.getUUID());
                    c.getSource().sendSuccess(() -> Component.translatable(had ? "quiz.ssbleach.reset" : "quiz.ssbleach.reset.none", who.getDisplayName()), true);
                    return had ? 1 : 0;
                }))))
                .then(Commands.literal("zanpakuto").then(Commands.literal("away").executes(c -> {
                    if (putAway(c.getSource().getPlayerOrException())) {
                        c.getSource().sendSuccess(() -> Component.translatable("zanpakuto.ssbleach.away"), false);
                        return 1;
                    }
                    c.getSource().sendFailure(Component.translatable("zanpakuto.ssbleach.not_here"));
                    return 0;
                })).executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    if (recall(sp)) {
                        return 1;
                    }
                    c.getSource().sendFailure(Component.translatable(carries(sp) ? "zanpakuto.ssbleach.here" : "zanpakuto.ssbleach.none"));
                    return 0;
                })));
    }
}
