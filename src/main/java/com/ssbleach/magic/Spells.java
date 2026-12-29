package com.ssbleach.magic;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.item.ModItems;
import com.ssbleach.net.Net;
import com.ssbleach.palace.Voice;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Talk.Option;
import com.ssbleach.seireitei.Talk.Page;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Which spells somebody knows, saying them, and learning them from the archivist. What they do is in {@link Ways}. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Spells {
    public static final ResourceLocation SPELL = SsBleach.id("spell");
    private static final String KEY = "ssbleach_spells", K = "spell.ssbleach.", T = "talk.ssbleach.archivist.spells.";
    private static final UUID SLOW = UUID.fromString("0f6f0d6e-5a0b-4b0c-8a53-0f7f6b9f1c21");
    /** A blow worth this much of their health, and they lose their place. */
    static final float BREAKS = 0.15f;

    /** Somebody halfway through a sentence. */
    private record Saying(Spell spell, int since, int needs, Conjured circle) {
    }

    private static final Map<UUID, Saying> SAYING = new HashMap<>();

    private Spells() {
    }

    // ---- what's remembered

    static CompoundTag tag(Player p) {
        CompoundTag k = Realms.kept(p);
        if (!k.contains(KEY)) {
            k.put(KEY, new CompoundTag());
        }
        return k.getCompound(KEY);
    }

    public static boolean knows(Player p, Spell s) {
        return tag(p).getBoolean("knows_" + s.id());
    }

    static int casts(Player p, Spell s) {
        return tag(p).getInt("casts_" + s.id());
    }

    public static int level(Player p, Spell s) {
        return Spell.level(casts(p, s));
    }

    private static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    static int resting(ServerPlayer sp, Spell s) {
        return (int) Math.max(0, tag(sp).getLong("rest_" + s.id()) - now(sp));
    }

    public static boolean saying(ServerPlayer sp) {
        return SAYING.containsKey(sp.getUUID());
    }

    static void learn(ServerPlayer sp, Spell s) {
        tag(sp).putBoolean("knows_" + s.id(), true);
        Realms.mark(sp, "spell");
        sp.sendSystemMessage(Component.translatable(K + "learned", s.whole()).withStyle(ChatFormatting.GOLD));
        sp.playNotifySound(Sounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1, 1);
        sync(sp);
    }

    /** @param times how often they've said it already: enough of them, and it's by heart. Null for all of them. @return how many there were */
    public static int teach(ServerPlayer sp, Spell which, boolean heart) {
        int n = 0;
        for (Spell s : Spell.values()) {
            if (which == null || s == which) {
                n++;
                if (!knows(sp, s)) {
                    learn(sp, s);
                }
                if (heart) {
                    tag(sp).putInt("casts_" + s.id(), Math.max(casts(sp, s), Spell.CASTS[Spell.CASTS.length - 1]));
                }
            }
        }
        if (heart) {
            Realms.mark(sp, "by_heart");
        }
        sync(sp);
        return n;
    }

    public static void rested(ServerPlayer sp) {
        for (Spell s : Spell.values()) {
            tag(sp).remove("rest_" + s.id());
        }
        sync(sp);
    }

    /** Tells the player's own game what they know, how well, and how long each still rests. */
    static void sync(ServerPlayer sp) {
        int n = Spell.values().length;
        int[] casts = new int[n], rests = new int[n];
        for (Spell s : Spell.values()) {
            casts[s.ordinal()] = knows(sp, s) ? casts(sp, s) : -1;
            rests[s.ordinal()] = resting(sp, s);
        }
        Net.spells(sp, casts, rests);
    }

    // ---- saying it

    private static void say(ServerPlayer sp, String key, Object... with) {
        sp.displayClientMessage(Component.translatable(K + key, with), true);
    }

    /** @return why they can't, or null; it has already been said */
    private static boolean refuses(ServerPlayer sp, Spell s) {
        if (!sp.isAlive() || sp.isSpectator() || Voice.blocks(sp, SPELL)) {
            return true;
        }
        if (PlayerSoulApi.rank(sp).ordinal() < s.rank.ordinal()) {
            say(sp, "rank", com.shadowslavemod.soul.Rank.valueOf(s.rank.name()).name().charAt(0) + s.rank.name().substring(1).toLowerCase(java.util.Locale.ROOT));
            return true;
        }
        int left = resting(sp, s);
        if (left > 0) {
            say(sp, "resting", s.title(), (left + 19) / 20);
            return true;
        }
        if (!sp.isCreative() && PlayerSoulApi.essence(sp) < s.cost(level(sp, s))) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) Math.ceil(s.cost(level(sp, s)))), true);
            return true;
        }
        return false;
    }

    /** From the player's game, so nothing in it is trusted. */
    public static boolean begin(ServerPlayer sp, int which) {
        stop(sp);
        Spell s = Spell.at(which);
        if (s == null || !knows(sp, s) || refuses(sp, s)) {
            return false;
        }
        Conjured c = Conjured.seal(sp.serverLevel(), sp.position(), 1.5, 8, s.color, 0xFFFFFF, 0.3f, 1200);
        SAYING.put(sp.getUUID(), new Saying(s, sp.tickCount, s.chant(level(sp, s)), c));
        var speed = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SLOW);
        speed.addTransientModifier(new AttributeModifier(SLOW, "Saying a spell", -0.4, AttributeModifier.Operation.MULTIPLY_TOTAL));
        sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.CHANT.get(), SoundSource.PLAYERS, 0.8f, s.way == Spell.Way.BREAKING ? 0.9f : s.way == Spell.Way.BINDING ? 1 : 1.15f);
        return true;
    }

    static void stop(ServerPlayer sp) {
        Saying was = SAYING.remove(sp.getUUID());
        if (was != null) {
            was.circle.finish();
            sp.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SLOW);
        }
    }

    /** They've let go. */
    public static boolean cast(ServerPlayer sp, boolean really) {
        Saying x = SAYING.get(sp.getUUID());
        stop(sp);
        if (x == null || !really || refuses(sp, x.spell)) {
            return false;
        }
        Spell s = x.spell;
        int level = level(sp, s);
        float said = Math.min(1, (sp.tickCount - x.since + 1) / (float) x.needs);
        if (!Ways.cast(sp, s, Spell.strength(level, said) * com.ssbleach.combat.Power.scale(sp), said)) {
            say(sp, "nobody");
            return false;
        }
        if (!sp.isCreative()) {
            PlayerSoulApi.spend(sp, s.cost(level), SPELL);
        }
        CompoundTag t = tag(sp);
        t.putLong("rest_" + s.id(), now(sp) + s.rest);
        if (said >= 0.5f || level == Spell.BY_HEART) { // nobody learns anything by mumbling
            t.putInt("casts_" + s.id(), casts(sp, s) + 1);
            int is = level(sp, s);
            if (is > level) {
                sp.sendSystemMessage(Component.translatable(K + (is == Spell.BY_HEART ? "heart" : "better"), s.title(), is, Spell.BY_HEART).withStyle(ChatFormatting.GOLD));
                sp.playNotifySound(Sounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1, 1);
                if (is == Spell.BY_HEART) {
                    Realms.mark(sp, "by_heart");
                }
            }
        }
        sp.swing(InteractionHand.MAIN_HAND, true);
        sp.displayClientMessage(s.whole().append(Component.literal(said >= 1 || level == Spell.BY_HEART ? "!" : ".")), true);
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Voice.used(sp, SPELL);
        }
        sync(sp);
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) {
            return;
        }
        Saying x = SAYING.get(sp.getUUID());
        if (x == null) {
            return;
        }
        int t = sp.tickCount - x.since;
        if (!sp.isAlive() || sp.isSpectator() || t < 0 || t > x.needs + 600 || x.circle.level() != sp.level()) {
            stop(sp);
            return;
        }
        x.circle.setPos(sp.position());
        float far = Math.min(1, t / (float) x.needs);
        x.circle.setSize(1.2f + 1.3f * far);
        x.circle.setTall(0.3f + 1.2f * far);
        if (t % 3 == 0) {
            Vec3 h = hand(sp);
            sp.serverLevel().sendParticles(Spark.glow(x.spell.color, 0.25f + 0.35f * far), h.x, h.y, h.z, 1 + Math.round(2 * far), 0.12, 0.12, 0.12, 0.01);
        }
        if (t == x.needs) {
            sp.playNotifySound(Sounds.SPELL_READY.get(), SoundSource.PLAYERS, 0.8f, 1);
        }
    }

    /** Where it gathers. */
    static Vec3 hand(ServerPlayer sp) {
        return sp.getEyePosition().add(sp.getLookAngle().scale(0.9)).add(Vec3.directionFromRotation(0, sp.getYRot() + 90).scale(0.35)).add(0, -0.35, 0);
    }

    /** They're made to lose their place. */
    public static void hush(ServerPlayer sp) {
        if (saying(sp)) {
            stop(sp);
            say(sp, "broken");
            Net.hush(sp);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent e) {
        if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer sp && saying(sp) && e.getAmount() >= sp.getMaxHealth() * BREAKS) {
            hush(sp);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            stop(sp);
        }
    }

    // ---- the archivist teaches

    private static Option option(String id, Object... with) {
        return new Option("spells:" + id, Component.translatable(T + "ask." + id, with));
    }

    /** The first page: what's on the shelf. */
    public static Page shelf(ServerPlayer sp, String text) {
        List<Option> out = new ArrayList<>();
        for (Spell s : Spell.values()) {
            if (!knows(sp, s) && PlayerSoulApi.rank(sp).ordinal() >= s.rank.ordinal()) {
                out.add(new Option("spells:about_" + s.id(), Component.translatable(K + "way." + s.way.name().toLowerCase(java.util.Locale.ROOT), s.number, Component.translatable(s.key()))));
            }
        }
        long locked = java.util.Arrays.stream(Spell.values()).filter(s -> PlayerSoulApi.rank(sp).ordinal() < s.rank.ordinal()).count();
        MutableComponent c = Component.translatable(T + (text != null ? text : out.isEmpty() ? locked > 0 ? "later" : "all" : "shelf"));
        if (locked > 0 && !out.isEmpty()) {
            c.append("\n\n").append(Component.translatable(T + "more", locked));
        }
        out.add(option("back"));
        return new Page(c, out);
    }

    /** @return the next page; null means that it's nothing to do with spells */
    public static Page picked(ServerPlayer sp, String id) {
        if (id.startsWith("about_")) {
            Spell s = Spell.named(id.substring(6));
            if (s == null || knows(sp, s)) {
                return shelf(sp, null);
            }
            MutableComponent c = Component.translatable(s.key() + ".desc").append("\n\n").append(Component.translatable(T + "facts", s.cost, (s.rest + 10) / 20)).append("\n").append(s.shards == 0 ? Component.translatable(T + "free") : Component.translatable(T + "price", s.shards, s.dust));
            return new Page(c, List.of(new Option("spells:learn_" + s.id(), Component.translatable(T + "ask.learn")), option("shelf")));
        }
        if (id.startsWith("learn_")) {
            Spell s = Spell.named(id.substring(6));
            if (s == null || knows(sp, s) || PlayerSoulApi.rank(sp).ordinal() < s.rank.ordinal()) {
                return shelf(sp, null);
            }
            Item shard = ModItems.MASK_SHARD.get(), dust = ModItems.REISHI_DUST.get();
            if (!sp.isCreative()) {
                if (sp.getInventory().countItem(shard) < s.shards || sp.getInventory().countItem(dust) < s.dust) {
                    return shelf(sp, "poor");
                }
                take(sp, shard, s.shards);
                take(sp, dust, s.dust);
            }
            boolean first = !Realms.done(sp, "spell");
            learn(sp, s);
            return shelf(sp, first ? "first" : "taught");
        }
        return id.equals("shelf") ? shelf(sp, null) : null;
    }

    private static void take(ServerPlayer sp, Item item, int n) {
        for (int i = 0; i < sp.getInventory().getContainerSize() && n > 0; i++) {
            var s = sp.getInventory().getItem(i);
            if (s.is(item)) {
                int k = Math.min(n, s.getCount());
                s.shrink(k);
                n -= k;
            }
        }
    }

    // ---- by hand

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("spells").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            int n = 0;
            for (Spell s : Spell.values()) {
                if (knows(sp, s)) {
                    n++;
                    int l = level(sp, s), at = casts(sp, s);
                    sp.sendSystemMessage(s.whole().append(Component.literal("  ")).append((l == Spell.BY_HEART ? Component.translatable(K + "line.heart") : Component.translatable(K + "line", l, Spell.BY_HEART, Spell.CASTS[l] - at)).withStyle(ChatFormatting.GRAY)));
                }
            }
            if (n == 0) {
                sp.sendSystemMessage(Component.translatable(K + "none"));
            }
            return n;
        }).then(Commands.literal("learn").requires(s -> s.hasPermission(2)).then(Commands.argument("spell", StringArgumentType.word()).suggests((c, b) -> {
            List<String> all = new ArrayList<>(java.util.Arrays.stream(Spell.values()).map(Spell::id).toList());
            all.add("all");
            return SharedSuggestionProvider.suggest(all, b);
        }).executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            String id = StringArgumentType.getString(c, "spell");
            int n = 0;
            for (Spell s : Spell.values()) {
                if ((id.equals("all") || id.equals(s.id())) && !knows(sp, s)) {
                    learn(sp, s);
                    n++;
                }
            }
            return n;
        })))));
    }
}
