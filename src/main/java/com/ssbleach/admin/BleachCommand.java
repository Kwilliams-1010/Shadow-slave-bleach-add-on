package com.ssbleach.admin;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.SoulDataHelper;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.Kindred;
import com.ssbleach.kin.Mastery;
import com.ssbleach.magic.Spell;
import com.ssbleach.magic.Spells;
import com.ssbleach.realm.Ladder;
import com.ssbleach.rematch.Rematches;
import com.ssbleach.item.RememberingGlass;
import com.ssbleach.squad.Squad;
import com.ssbleach.squad.Squads;
import com.ssbleach.zanpakuto.Bond;
import com.ssbleach.zanpakuto.Forms;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Everything an operator can hand out or take back, under one name: /bleach what who how-much. It works on any number of people at once. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class BleachCommand {
    private static final String K = "admin.ssbleach.";
    private static final String[] SEATS = {"member", "tenth", "fifth", "third", "lieutenant", "captain"};
    private static final int TIERS = 8, STEPS = 5, MOST = 100000;

    private BleachCommand() {
    }

    /** What's done to one of them. @return what to say about it; whoever it didn't work for says so in red */
    private interface Deed {
        Component on(ServerPlayer sp) throws CommandSyntaxException;
    }

    /** Thrown, so that one player it can't be done to doesn't stop the rest. */
    private static final class Cannot extends RuntimeException {
        final transient Component why;

        Cannot(String why) {
            super(why, null, false, false);
            this.why = Component.translatable(K + why);
        }
    }

    private static int each(CommandContext<CommandSourceStack> c, Deed what) throws CommandSyntaxException {
        Collection<ServerPlayer> all = EntityArgument.getPlayers(c, "players");
        int n = 0;
        for (ServerPlayer sp : all) {
            try {
                Component said = what.on(sp);
                c.getSource().sendSuccess(() -> name(sp).append(": ").append(said), true);
                n++;
            } catch (Cannot no) {
                c.getSource().sendFailure(name(sp).append(": ").append(no.why));
            }
        }
        return n;
    }

    private static MutableComponent name(ServerPlayer sp) {
        return Component.literal(sp.getGameProfile().getName());
    }

    private static MutableComponent say(String key, Object... with) {
        return Component.translatable(K + key, with);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> who() {
        return argument("players", EntityArgument.players());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> number(String name, int from, int to) {
        return argument(name, IntegerArgumentType.integer(from, to));
    }

    private static int num(CommandContext<CommandSourceStack> c, String name) {
        return IntegerArgumentType.getInteger(c, name);
    }

    // ---- what there is

    private static Component honor(ServerPlayer sp, int to) {
        Squads.setHonour(sp, to);
        return Squads.of(sp) == null ? say("honor.none", Squads.honour(sp)) : say("honor", Squads.honour(sp), Squads.seatName(Squads.seat(sp)));
    }

    private static Component form(ServerPlayer sp, Forms.Form f, boolean yes) {
        Forms.give(sp, f, yes);
        return say(yes ? "form.give" : Forms.has(sp, f) ? "form.own" : "form.take", f.title());
    }

    private static Component blade(ServerPlayer sp, int tier, int level) {
        if (!Bond.grow(sp, tier, level)) {
            throw new Cannot("blade.none");
        }
        return say("blade", tier, level);
    }

    /** Every one of our cooldowns that belongs to the soul. */
    public static void ready(ServerPlayer sp) {
        SoulDataHelper.modify(sp, d -> {
            d.apiCooldowns().keySet().removeIf(k -> k.getNamespace().equals(SsBleach.ID) || k.getPath().equals("addon_form"));
            for (int i = 0; i < 5; i++) {
                d.setCooldown(i, 0);
            }
        });
        SoulDataHelper.refresh(sp);
    }

    private static Component rest(ServerPlayer sp) {
        ready(sp);
        PlayerSoulApi.setEssence(sp, PlayerSoulApi.maxEssence(sp));
        Kindred.rested(sp);
        Forms.rested(sp);
        Spells.rested(sp);
        return say("rest");
    }

    private static Component max(ServerPlayer sp) {
        Ladder.grant(sp, Ladder.CHAPTERS.size());
        boolean blade = Bond.grow(sp, TIERS, STEPS);
        Spells.teach(sp, null, true);
        Rematches.grant(sp, Rematches.LEVELS);
        if (Squads.of(sp) != null) {
            Squads.setSeat(sp, Squads.CAPTAIN);
        }
        Kindred.allDeeds(sp);
        if (Kindred.of(sp) == Kin.BEARER) {
            Mastery.set(sp, Mastery.LAST);
        }
        com.ssbleach.kin.Evolution.set(sp, com.ssbleach.kin.Evolution.LAST);
        Forms.give(sp, Forms.Form.HELL, true);
        if (Forms.once(Kindred.of(sp)) != null) {
            Forms.give(sp, Forms.once(Kindred.of(sp)), true);
        }
        rest(sp);
        return say(blade ? Squads.of(sp) != null ? "max" : "max.squad" : "max.blade");
    }

    private static int info(CommandSourceStack to, ServerPlayer sp) {
        int b = Bond.stands(sp);
        long spells = java.util.Arrays.stream(Spell.values()).filter(s -> Spells.knows(sp, s)).count();
        Squad q = Squads.of(sp);
        Kin k = Kindred.of(sp);
        int[] best = java.util.stream.IntStream.range(0, RememberingGlass.ALL.size()).map(i -> Rematches.best(sp, i)).toArray();
        MutableComponent forms = Component.empty();
        for (Forms.Form f : Forms.Form.values()) {
            if (Forms.has(sp, f)) {
                forms.append(forms.getSiblings().isEmpty() ? "" : ", ").append(f.title());
            }
        }
        List<Component> lines = List.of(name(sp).withStyle(ChatFormatting.GOLD), say("info.race", k == Kin.NONE ? say("info.nothing") : k.title(), Kindred.deed(sp, 0), k.needs(0), Kindred.deed(sp, 1), k.needs(1), Kindred.deed(sp, 2), k.needs(2)),
                q == null ? say("info.squad.none", Squads.honour(sp)) : say("info.squad", q.title(), Squads.seatName(Squads.seat(sp)), Squads.honour(sp)), say("info.story", Ladder.chapter(sp), Ladder.CHAPTERS.size()),
                b == 0 ? say("info.blade.none") : say("info.blade", b / 10, b % 10), say("info.mask", Mastery.level(sp), Mastery.LAST), say("info.evolve", com.ssbleach.kin.Evolution.of(sp), com.ssbleach.kin.Evolution.LAST), say("info.spells", spells, Spell.values().length),
                say("info.rematch", java.util.Arrays.stream(best).mapToObj(Integer::toString).collect(java.util.stream.Collectors.joining(" "))), forms.getSiblings().isEmpty() ? say("info.forms.none") : say("info.forms", forms));
        lines.forEach(l -> to.sendSuccess(() -> l, false));
        return 1;
    }

    // ---- how it's asked for

    private static LiteralArgumentBuilder<CommandSourceStack> honor(String how, int least, java.util.function.IntBinaryOperator what) {
        return literal(how).then(who().then(number("amount", least, MOST).executes(c -> each(c, sp -> honor(sp, what.applyAsInt(Squads.honour(sp), num(c, "amount")))))));
    }

    /** One word out of a few, after whose it is. */
    private static <T> LiteralArgumentBuilder<CommandSourceStack> pick(String name, List<T> from, Function<T, String> word, java.util.function.BiFunction<ServerPlayer, T, Component> what) {
        var w = who();
        for (T t : from) {
            w.then(literal(word.apply(t)).executes(c -> each(c, sp -> what.apply(sp, t))));
        }
        return literal(name).then(w);
    }

    private static Component help() {
        MutableComponent out = say("help.head").withStyle(ChatFormatting.GOLD);
        for (String s : new String[] {"honor", "seat", "squad", "race", "deeds", "story", "blade", "mask", "spell", "rematch", "form", "evolve", "rest", "max", "info"}) {
            out.append(Component.literal("\n").append(say("help." + s).withStyle(ChatFormatting.WHITE)));
        }
        return out;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var spells = new java.util.ArrayList<>(java.util.Arrays.stream(Spell.values()).map(Spell::id).toList());
        spells.add("all");
        var squads = new java.util.ArrayList<>(java.util.Arrays.stream(Squad.values()).map(Squad::id).toList());
        squads.add("none");
        List<Forms.Form> forms = List.of(Forms.Form.values());
        e.getDispatcher().register(literal("bleach").requires(s -> s.hasPermission(2)).executes(c -> {
            c.getSource().sendSuccess(BleachCommand::help, false);
            return 1;
        }).then(literal("honor").then(honor("add", 1, Integer::sum)).then(honor("set", 0, (was, n) -> n)).then(honor("take", 1, (was, n) -> was - n)))
                .then(pick("seat", List.of(0, 1, 2, 3, 4, 5), i -> SEATS[i], (sp, i) -> {
                    if (!Squads.setSeat(sp, i)) {
                        throw new Cannot("squad.none");
                    }
                    return say("honor", Squads.honour(sp), Squads.seatName(Squads.seat(sp)));
                }))
                .then(pick("squad", squads, s -> s, (sp, s) -> {
                    Squad q = Squad.named(s);
                    Squads.enlist(sp, q);
                    return q == null ? say("squad.left") : say("squad", q.title(), Squads.seatName(Squads.seat(sp)));
                }))
                .then(pick("race", java.util.Arrays.stream(Kin.values()).filter(k -> k != Kin.NONE).toList(), Kin::id, (sp, k) -> {
                    Kindred.make(sp, k);
                    return say("race", k.title());
                }))
                .then(literal("deeds").then(who().executes(c -> each(c, sp -> {
                    if (Kindred.of(sp) == Kin.NONE) {
                        throw new Cannot("race.none");
                    }
                    Kindred.allDeeds(sp);
                    return say("deeds");
                }))))
                .then(literal("story").then(who().then(number("chapters", 0, Ladder.CHAPTERS.size()).executes(c -> each(c, sp -> {
                    Ladder.grant(sp, num(c, "chapters"));
                    return say("story", Ladder.chapter(sp), Ladder.CHAPTERS.size());
                })))))
                .then(literal("blade").then(who().then(number("tier", 1, TIERS).executes(c -> each(c, sp -> blade(sp, num(c, "tier"), 1))).then(number("level", 1, STEPS).executes(c -> each(c, sp -> blade(sp, num(c, "tier"), num(c, "level"))))))))
                .then(literal("mask").then(who().then(number("level", 1, Mastery.LAST).executes(c -> each(c, sp -> {
                    Mastery.set(sp, num(c, "level"));
                    return say("info.mask", Mastery.level(sp), Mastery.LAST);
                })))))
                .then(literal("spell").then(pick("learn", spells, s -> s, (sp, s) -> say("spell", Spells.teach(sp, Spell.named(s), false)))).then(pick("master", spells, s -> s, (sp, s) -> say("spell.heart", Spells.teach(sp, Spell.named(s), true)))))
                .then(literal("rematch").then(who().then(number("level", 0, Rematches.LEVELS).executes(c -> each(c, sp -> {
                    Rematches.grant(sp, num(c, "level"));
                    return say("rematch", num(c, "level"));
                })))))
                .then(pick("evolve", List.of(0, 1, 2, 3), i -> Integer.toString(i), (sp, i) -> {
                    if (Kindred.of(sp) == Kin.NONE) {
                        throw new Cannot("race.none");
                    }
                    com.ssbleach.kin.Evolution.set(sp, i);
                    return i == 0 ? say("evolve.none") : say("evolve", com.ssbleach.kin.Evolution.name(i));
                }))
                .then(literal("form").then(pick("give", forms, Forms.Form::id, (sp, f) -> form(sp, f, true))).then(pick("take", forms, Forms.Form::id, (sp, f) -> form(sp, f, false))))
                .then(literal("rest").then(who().executes(c -> each(c, BleachCommand::rest))))
                .then(literal("max").then(who().executes(c -> each(c, BleachCommand::max))))
                .then(literal("info").then(argument("player", EntityArgument.player()).executes(c -> info(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(literal("help").executes(c -> {
                    c.getSource().sendSuccess(BleachCommand::help, false);
                    return 1;
                })));
    }
}
