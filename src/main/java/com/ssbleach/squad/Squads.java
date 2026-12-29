package com.ssbleach.squad;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Talk;
import com.ssbleach.seireitei.Talk.Option;
import com.ssbleach.seireitei.Talk.Page;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Who is in which squad and in which seat, what that's worth, and what the registrar says about it. The missions themselves are in {@link Missions}. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Squads {
    /** Honour for each seat, from nobody in particular up to captain. The last one also takes an exam. */
    public static final int[] SEATS = {0, 40, 120, 260, 450, 700};
    public static final int LIEUTENANT = 4, CAPTAIN = 5;
    /** After that, one more thank-you for every so much. */
    static final int THANKS = 100;
    /** How long the squad stays when it's called, and how long before it comes again. */
    static final int MATES_STAY = 2400, MATES_REST = 12000;
    private static final String KEY = "ssbleach_squad", K = "squad.ssbleach.";
    private static final UUID QUICK = UUID.fromString("6b1f1e0a-3c55-4d7e-9b0d-7f0a2b6c9e11");

    private Squads() {
    }

    // ---- what's remembered

    static CompoundTag tag(Player p) {
        CompoundTag k = Realms.kept(p);
        if (!k.contains(KEY)) {
            k.put(KEY, new CompoundTag());
        }
        return k.getCompound(KEY);
    }

    public static Squad of(Player p) {
        return Squad.named(tag(p).getString("squad"));
    }

    public static int seat(Player p) {
        return tag(p).getInt("seat");
    }

    public static int honour(Player p) {
        return tag(p).getInt("honour");
    }

    static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    public static Component seatName(int seat) {
        return Component.translatable(K + "seat." + seat);
    }

    /** What the next seat takes, or -1 if there isn't one. */
    static int next(Player p) {
        int s = seat(p);
        return s >= CAPTAIN ? -1 : SEATS[s + 1];
    }

    static boolean examined(Player p) {
        return seat(p) == LIEUTENANT && honour(p) >= SEATS[CAPTAIN];
    }

    // ---- joining, rising, leaving

    static void join(ServerPlayer sp, Squad q) {
        CompoundTag t = tag(sp);
        t.putString("squad", q.id());
        t.putInt("seat", 0);
        for (int s = LIEUTENANT; s > 0; s--) { // whoever comes over from another squad doesn't start from nothing
            if (honour(sp) >= SEATS[s]) {
                t.putInt("seat", s);
                break;
            }
        }
        Realms.mark(sp, "squad");
        badge(sp);
        refresh(sp);
        sp.refreshDisplayName();
        sp.refreshTabListName();
        sp.sendSystemMessage(Component.translatable(K + "joined", q.title(), seatName(seat(sp))).withStyle(ChatFormatting.GOLD));
        sp.playNotifySound(Sounds.PROMOTED.get(), SoundSource.PLAYERS, 0.9f, 1);
    }

    static void leave(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        Missions.drop(sp);
        t.remove("squad");
        t.putInt("honour", honour(sp) / 2);
        t.putInt("seat", 0);
        refresh(sp);
        sp.refreshDisplayName();
        sp.refreshTabListName();
    }

    static boolean carriesBadge(ServerPlayer sp) {
        return sp.getInventory().countItem(ModItems.SQUAD_BADGE.get()) > 0;
    }

    private static void badge(ServerPlayer sp) {
        if (!carriesBadge(sp)) {
            give(sp, ModItems.SQUAD_BADGE.get(), 1);
        }
    }

    public static void give(ServerPlayer sp, Item item, int count) {
        for (int left = count; left > 0; left -= item.getMaxStackSize()) {
            ItemStack s = new ItemStack(item, Math.min(left, item.getMaxStackSize()));
            if (!sp.getInventory().add(s)) {
                sp.drop(s, false);
            }
        }
    }

    public static void honour(ServerPlayer sp, int by) {
        CompoundTag t = tag(sp);
        int was = honour(sp), is = was + by;
        t.putInt("honour", is);
        while (seat(sp) < LIEUTENANT && is >= SEATS[seat(sp) + 1]) {
            rise(sp);
        }
        if (seat(sp) == LIEUTENANT && was < SEATS[CAPTAIN] && is >= SEATS[CAPTAIN]) {
            sp.sendSystemMessage(Component.translatable(K + "exam.open").withStyle(ChatFormatting.GOLD));
        }
        if (seat(sp) == CAPTAIN) {
            int base = SEATS[CAPTAIN], n = Math.max(0, is - base) / THANKS - Math.max(0, was - base) / THANKS;
            for (int i = 0; i < n; i++) {
                give(sp, ModItems.GRAIN_OF_ZERO.get(), 1);
                give(sp, ModItems.REISHI_DUST.get(), 16);
                give(sp, ModItems.SOUL_CANDY.get(), 4);
                sp.sendSystemMessage(Component.translatable(K + "thanks").withStyle(ChatFormatting.GOLD));
            }
        }
    }

    static void rise(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        int s = Math.min(CAPTAIN, seat(sp) + 1);
        t.putInt("seat", s);
        Squad q = of(sp);
        sp.sendSystemMessage(Component.translatable(K + "rose", seatName(s), q == null ? Component.empty() : q.title()).withStyle(ChatFormatting.GOLD));
        sp.playNotifySound(Sounds.PROMOTED.get(), SoundSource.PLAYERS, 1, 1);
        if (q != null) {
            sp.serverLevel().sendParticles(com.ssbleach.fx.Spark.glow(q.color, 2.4f), sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.6, 1, 0.6, 0.1);
        }
        int best = t.getInt("best"); // each seat's gift is given once, however often somebody changes squads
        if (s > best) {
            t.putInt("best", s);
            switch (s) {
                case 1 -> {
                    give(sp, ModItems.REISHI_DUST.get(), 12);
                    give(sp, ModItems.SOUL_CANDY.get(), 4);
                }
                case 2 -> {
                    give(sp, ModItems.MENOS_CLOTH.get(), 8);
                    give(sp, ModItems.REISHI_DUST.get(), 16);
                }
                case 3 -> {
                    give(sp, ModItems.INTACT_MASK.get(), 2);
                    give(sp, ModItems.REISHI_DUST.get(), 24);
                }
                case 4 -> {
                    give(sp, ModItems.HOURGLASS_STEEL.get(), 4);
                    give(sp, ModItems.UNWRITTEN_NAME.get(), 1);
                }
                default -> {
                    ItemStack coat = new ItemStack(ModItems.CAPTAINS_HAORI.get());
                    if (q != null) {
                        coat.setHoverName(Component.translatable(K + "coat", q.title()).withStyle(c -> c.withItalic(false)));
                    }
                    if (!sp.getInventory().add(coat)) {
                        sp.drop(coat, false);
                    }
                    give(sp, ModItems.GRAIN_OF_ZERO.get(), 2);
                    Realms.mark(sp, "captain");
                    Component news = Component.translatable(K + "news", sp.getDisplayName(), q == null ? Component.empty() : q.title()).withStyle(ChatFormatting.GOLD);
                    sp.server.getPlayerList().broadcastSystemMessage(news, false);
                }
            }
        }
        refresh(sp);
        sp.refreshDisplayName();
        sp.refreshTabListName();
    }

    // ---- by an operator's word

    /** Exactly this much, and the seat that goes with it: up with everything a seat brings, or quietly down. Captain stays an exam away, unless they are one. */
    public static void setHonour(ServerPlayer sp, int to) {
        to = Math.max(0, to);
        if (of(sp) != null && to > honour(sp)) {
            honour(sp, to - honour(sp));
            return;
        }
        tag(sp).putInt("honour", to);
        if (of(sp) != null) {
            int s = seat(sp);
            while (s > 0 && to < SEATS[s]) {
                s--;
            }
            sit(sp, s);
        }
    }

    /** @return false if they aren't in a squad */
    public static boolean setSeat(ServerPlayer sp, int to) {
        if (of(sp) == null) {
            return false;
        }
        if (to < seat(sp)) {
            sit(sp, to);
            tag(sp).putInt("honour", SEATS[to]);
        } else {
            tag(sp).putInt("honour", Math.max(honour(sp), SEATS[to]));
            while (seat(sp) < to) {
                rise(sp);
            }
        }
        return true;
    }

    /** @param q null to take them out. Their honour stays as it is, and so does a captain's coat on their back. */
    public static void enlist(ServerPlayer sp, Squad q) {
        if (q == of(sp)) {
            return;
        }
        int had = honour(sp), seat = seat(sp);
        if (of(sp) != null) {
            leave(sp);
            tag(sp).putInt("honour", had);
        }
        if (q != null) {
            join(sp, q);
            if (seat == CAPTAIN) {
                sit(sp, CAPTAIN);
            }
        }
    }

    private static void sit(ServerPlayer sp, int seat) {
        tag(sp).putInt("seat", seat);
        refresh(sp);
        sp.refreshDisplayName();
        sp.refreshTabListName();
    }

    // ---- the registrar

    public static Page greet(ServerPlayer sp) {
        boolean first = !Realms.done(sp, "met_registrar");
        Realms.mark(sp, "met_registrar");
        if (of(sp) == null) {
            return page(sp, Component.translatable("talk.ssbleach.clerk." + (first ? "first" : "back")));
        }
        return page(sp, status(sp));
    }

    /** Where they stand. */
    private static Component status(ServerPlayer sp) {
        Squad q = of(sp);
        int next = next(sp);
        Component how = next < 0 ? Component.translatable("talk.ssbleach.clerk.status.captain", honour(sp)) : examined(sp) ? Component.translatable("talk.ssbleach.clerk.status.exam") : Component.translatable("talk.ssbleach.clerk.status.next", honour(sp), next, seatName(seat(sp) + 1));
        var out = Component.translatable("talk.ssbleach.clerk.status", q.title(), seatName(seat(sp))).append(" ").append(how);
        int soon = Missions.active(sp) ? 0 : Missions.soon(sp);
        return soon == 0 ? out : out.append(" ").append(Component.translatable("talk.ssbleach.clerk.status.soon", soon));
    }

    private static Option say(String id, Object... with) {
        return new Option(id, Component.translatable("talk.ssbleach.clerk.ask." + id.replaceAll(":.*", ""), with));
    }

    private static Page page(ServerPlayer sp, Component text) {
        List<Option> out = new ArrayList<>();
        if (of(sp) == null) {
            for (Squad q : Squad.values()) {
                out.add(new Option("about:" + q.id(), q.title()));
            }
        } else {
            if (Missions.active(sp)) {
                out.add(say("mission"));
                if (Missions.byGate(sp)) {
                    out.add(say("begin"));
                }
                if (Missions.carries(sp)) {
                    out.add(0, say("hand"));
                }
                out.add(say("quit"));
            } else {
                if (examined(sp)) {
                    out.add(say("exam"));
                }
                List<CompoundTag> offers = Missions.offers(sp);
                for (int i = 0; i < offers.size(); i++) {
                    if (!offers.get(i).isEmpty()) {
                        out.add(new Option("look:" + i, Missions.title(offers.get(i))));
                    }
                }
            }
            if (!carriesBadge(sp)) {
                out.add(say("badge"));
            }
            out.add(say("squad"));
            out.add(say("leave"));
        }
        return new Page(text, out);
    }

    public static Page picked(ServerPlayer sp, String id) {
        String arg = id.contains(":") ? id.substring(id.indexOf(':') + 1) : "";
        String T = "talk.ssbleach.clerk.";
        Squad mine = of(sp);
        if (id.startsWith("about:") && mine == null) {
            Squad q = Squad.named(arg);
            return q == null ? null : new Page(Component.translatable(q.key() + ".desc").append("\n\n").append(gift(q, 0)), List.of(new Option("join:" + q.id(), Component.translatable(T + "ask.join", q.title())), say("others")));
        }
        if (id.equals("others")) {
            return page(sp, Component.translatable(T + "back"));
        }
        if (id.startsWith("join:") && mine == null) {
            Squad q = Squad.named(arg);
            if (q == null) {
                return null;
            }
            join(sp, q);
            return page(sp, Component.translatable(T + "joined", q.title()));
        }
        if (mine == null) {
            return null;
        }
        if (id.startsWith("look:") && !Missions.active(sp)) {
            CompoundTag m = Missions.offer(sp, arg);
            return m == null ? null : new Page(Missions.brief(sp, m), List.of(new Option("take:" + arg, Component.translatable(T + "ask.take")), say("others2")));
        }
        if (id.startsWith("take:") && !Missions.active(sp)) {
            CompoundTag m = Missions.offer(sp, arg);
            if (m == null) {
                return null;
            }
            Missions.take(sp, m, arg);
            return Missions.byGate(sp) ? null : page(sp, Component.translatable(T + "taken"));
        }
        return switch (id) {
            case "others2" -> page(sp, status(sp));
            case "mission" -> Missions.active(sp) ? page(sp, Missions.brief(sp, Missions.current(sp))) : null;
            case "begin" -> {
                if (Missions.byGate(sp)) {
                    Missions.hold(sp);
                }
                yield null;
            }
            case "hand" -> page(sp, Component.translatable(T + (Missions.hand(sp) ? "handed" : "back")));
            case "quit" -> {
                Missions.drop(sp);
                yield page(sp, Component.translatable(T + "quit"));
            }
            case "exam" -> {
                if (examined(sp) && !Missions.active(sp)) {
                    Missions.exam(sp);
                }
                yield null;
            }
            case "badge" -> {
                badge(sp);
                yield page(sp, Component.translatable(T + "badge"));
            }
            case "squad" -> page(sp, status(sp).copy().append("\n\n").append(gift(mine, seat(sp))).append("\n\n").append(Component.translatable(T + "mates", mates(sp))));
            case "leave" -> new Page(Component.translatable(T + "leave", honour(sp) / 2), List.of(say("really"), say("others2")));
            case "really" -> {
                leave(sp);
                yield page(sp, Component.translatable(T + "left"));
            }
            default -> null;
        };
    }

    private static Component gift(Squad q, int seat) {
        float w = q.worth(seat), most = q.worth(CAPTAIN);
        return Component.translatable(q.key() + ".gift", num(w), num(most)).withStyle(s -> s.withColor(q.color));
    }

    private static String num(float f) {
        return f == Math.round(f) ? String.valueOf(Math.round(f)) : String.valueOf(f);
    }

    // ---- the squad comes

    /** How many come when they're called. */
    static int mates(Player p) {
        int s = seat(p);
        return s >= CAPTAIN ? 4 : s >= 3 ? 3 : s >= 2 ? 2 : s >= 1 ? 1 : 0;
    }

    static boolean call(ServerPlayer sp) {
        Squad q = of(sp);
        String no = q == null ? "none" : mates(sp) == 0 ? "seat" : sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL || com.ssbleach.kin.Inside.LEVEL == sp.level().dimension() ? "place" : null;
        if (no != null) {
            sp.displayClientMessage(Component.translatable(K + "call." + no), true);
            return false;
        }
        long left = tag(sp).getLong("called") + MATES_REST - now(sp);
        if (left > 0 && tag(sp).contains("called") && !sp.isCreative()) {
            sp.displayClientMessage(Component.translatable(K + "call.rest", Math.max(1, (left + 1199) / 1200)), true);
            return false;
        }
        tag(sp).putLong("called", now(sp));
        ServerLevel w = sp.serverLevel();
        float power = com.ssbleach.combat.Power.scale(sp);
        int n = mates(sp);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(sp.getYRot() + 180 + (i - (n - 1) / 2.0) * 40);
            Vec3 p = com.ssbleach.zanpakuto.Arts.floor(w, sp.position().add(-Math.sin(a) * 2.4, 0, Math.cos(a) * 2.4), 4);
            Comrade c = Comrade.make(w, Comrade.Duty.FOLLOW, Role.GUARD, Component.translatable(K + "mate." + (q.ordinal() * 4 + i)), sp, 30 + 14 * power, 3.5 * power, MATES_STAY);
            c.moveTo(p.x, p.y, p.z, sp.getYRot(), 0);
            w.addFreshEntity(c);
            w.sendParticles(com.ssbleach.fx.Spark.glow(q.color, 2.2f), p.x, p.y + 1, p.z, 26, 0.3, 0.8, 0.3, 0.06);
        }
        w.playSound(null, sp.blockPosition(), Sounds.SQUAD_BELL.get(), SoundSource.PLAYERS, 1.2f, 1);
        sp.displayClientMessage(Component.translatable(K + "call.come", q.title()), true);
        return true;
    }

    // ---- what each squad is good at

    private static void refresh(ServerPlayer sp) {
        AttributeInstance a = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        double want = of(sp) == Squad.ROAD && ZanpakutoEvents.isRealm(sp.level().dimension()) ? Squad.ROAD.worth(seat(sp)) / 100 : 0;
        AttributeModifier is = a.getModifier(QUICK);
        if (is == null ? want == 0 : is.getAmount() == want) {
            return;
        }
        a.removeModifier(QUICK);
        if (want > 0) {
            a.addTransientModifier(new AttributeModifier(QUICK, "Squad", want, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Hollow && e.getSource().getEntity() instanceof ServerPlayer sp && of(sp) == Squad.WHETSTONE) {
            e.setAmount(e.getAmount() * (1 + Squad.WHETSTONE.worth(seat(sp)) / 100));
        }
        if (e.getEntity() instanceof ServerPlayer sp && e.getSource().getEntity() instanceof Hollow && of(sp) == Squad.GATE) {
            e.setAmount(e.getAmount() * (1 - Squad.GATE.worth(seat(sp)) / 100));
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Hollow dead) || e.isCanceled()) {
            return;
        }
        ServerPlayer by = e.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;
        if (e.getSource().getEntity() instanceof Comrade c && c.level() instanceof ServerLevel w) { // what they put down counts for whoever called them
            by = w.players().stream().filter(c::of).findFirst().orElse(null);
        }
        if (by == null) {
            return;
        }
        Squad q = of(by);
        if (q == Squad.LANTERN) {
            float heals = q.worth(seat(by));
            ServerPlayer healed = by;
            by.heal(heals);
            for (LivingEntity f : by.serverLevel().getEntitiesOfClass(LivingEntity.class, by.getBoundingBox().inflate(10), x -> x != healed && (x instanceof Player || x instanceof Comrade))) {
                f.heal(heals);
            }
        } else if (q == Squad.FIRE) {
            PlayerSoulApi.setEssence(by, Math.min(PlayerSoulApi.maxEssence(by), PlayerSoulApi.essence(by) + q.worth(seat(by))));
        }
        Missions.killed(by, dead);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && of(sp) != null) {
            if (sp.tickCount % 40 == 9) {
                refresh(sp);
            }
            if (sp.tickCount % 200 == 29) { // other mods have names for people too, and change them when they like
                sp.refreshDisplayName();
                sp.refreshTabListName();
            }
            Missions.tick(sp);
        }
    }

    /** Who sees what: once somebody has a seat it's part of what they're called, over their head and in chat. After everybody else has had their say. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onName(PlayerEvent.NameFormat e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.server != null && of(sp) != null && seat(sp) > 0) {
            e.setDisplayname(Component.empty().append(e.getDisplayname()).append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(seatName(seat(sp)).copy().withStyle(s -> s.withColor(of(sp).color))));
        }
    }

    /** Everybody who's on, highest seat first. */
    private static int roster(net.minecraft.commands.CommandSourceStack to) {
        List<ServerPlayer> all = to.getServer().getPlayerList().getPlayers().stream().filter(p -> of(p) != null).sorted(java.util.Comparator.comparingInt(p -> -honour(p))).toList();
        to.sendSuccess(() -> Component.translatable(K + (all.isEmpty() ? "roster.none" : "roster")).withStyle(ChatFormatting.GOLD), false);
        for (ServerPlayer p : all) {
            Squad q = of(p);
            to.sendSuccess(() -> Component.translatable(K + "roster.line", p.getGameProfile().getName(), seatName(seat(p)).copy().withStyle(s -> s.withColor(q.color)), q.title(), honour(p)), false);
        }
        return all.size();
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onTab(PlayerEvent.TabListNameFormat e) {
        if (e.getEntity() instanceof ServerPlayer sp && of(sp) != null) {
            if (e.getDisplayName() == null && seat(sp) > 0) {
                return; // it's in their name already
            }
            Component name = e.getDisplayName() != null ? e.getDisplayName() : sp.getDisplayName();
            e.setDisplayName(Component.empty().append(name).append(Component.literal("  ").append(seatName(seat(sp))).withStyle(s -> s.withColor(of(sp).color))));
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("squad").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            sp.sendSystemMessage(of(sp) == null ? Component.translatable(K + "call.none") : status(sp));
            Missions.remind(sp);
            return 1;
        }).then(Commands.literal("roster").executes(c -> roster(c.getSource()))).then(Commands.literal("honor").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 10000)).executes(c -> {
            ServerPlayer who = EntityArgument.getPlayer(c, "player");
            if (of(who) == null) {
                c.getSource().sendFailure(Component.translatable(K + "call.none"));
                return 0;
            }
            honour(who, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "amount"));
            return honour(who);
        }))))));
    }
}
