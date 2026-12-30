package com.ssbleach.seireitei;

import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Realms;
import com.ssbleach.seam.Seam;
import com.ssbleach.seam.Times;
import com.ssbleach.watch.LongWatch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** What people say. The server decides every page and checks every answer; the screen only shows them. */
public final class Talk {
    /** Something the player can say or ask for. */
    public record Option(String id, Component label) {
    }

    public record Page(Component text, List<Option> options) {
    }

    /** A question that opens once a book has been read. */
    private record Asked(String id, String book) {
    }

    private static final List<Asked> ARCHIVE = List.of(new Asked("nights", "white_desert/count_of_nights"), new Asked("numbers", "white_desert/what_the_hollows_say"), new Asked("voice", "white_desert/the_voice"),
            new Asked("pillars", "white_desert/for_whoever_digs"), new Asked("light", "grand_fisher/the_light"), new Asked("roll", "seireitei/roll_of_the_third_watch"), new Asked("walls", "seireitei/the_walls"), new Asked("letter", "seireitei/letter_never_sent"));
    /** Books Fumi hands out herself, one at a time. */
    private static final List<ResourceLocation> LENDS = List.of(SsBleach.id("seireitei/the_walls"), SsBleach.id("seireitei/letter_never_sent"), SsBleach.id("seireitei/roll_of_the_third_watch"));
    private static final int GREETINGS = 3;

    private Talk() {
    }

    private static Component line(Role r, String id, Object... with) {
        return Component.translatable(r.key() + "." + id, with);
    }

    private static Option ask(Role r, String id, Object... with) {
        return new Option(id, Component.translatable(r.key() + ".ask." + id, with));
    }

    /** The first time somebody in town notices what you are. */
    private static Page noticed(ServerPlayer sp, Role r) {
        var kin = com.ssbleach.kin.Kindred.of(sp);
        if (r == Role.CAPTAIN && com.ssbleach.kin.Kindred.own(sp) && !Realms.done(sp, "kin_captain_broke")) {
            Realms.mark(sp, "kin_captain_broke");
            return page(sp, r, Component.translatable("kin.ssbleach.unmasked.captain.own"));
        }
        String who = r == Role.GUARD ? "gatekeeper" : r.body.equals("guard") ? "gatekeeper" : r.body, flag = "kin_" + who + "_" + kin.id();
        if (kin == com.ssbleach.kin.Kin.NONE || r != Role.CAPTAIN && r != Role.TRADER && r != Role.SMITH && r != Role.ARCHIVIST && r != Role.GATEKEEPER && r != Role.GUARD || Realms.done(sp, flag)) {
            return null;
        }
        Realms.mark(sp, flag);
        return page(sp, r, Component.translatable(kin.key() + "." + who));
    }

    static Page greet(ServerPlayer sp, Townsfolk who) {
        Role r = who.role();
        if (r == Role.GATEKEEPER) {
            Seireitei.openGate(sp.serverLevel());
        }
        if (r == Role.GATEKEEPER || r == Role.GUARD || Realms.done(sp, "met_" + r.body)) {
            Page p = noticed(sp, r);
            if (p != null) {
                return p;
            }
        }
        if (r == Role.CAPTAIN) {
            boolean first = !Realms.done(sp, "met_captain");
            Realms.mark(sp, "met_captain");
            if (Realms.done(sp, "fisher") && !Realms.done(sp, "reported")) {
                Realms.mark(sp, "reported");
                return page(sp, r, line(r, "reported"));
            }
            return page(sp, r, first ? line(r, "first", sp.getGameProfile().getName()) : line(r, "hello." + sp.getRandom().nextInt(GREETINGS)));
        }
        if (r.isle() != null || r == Role.ELEVENTH) {
            String met = "met_" + r.body;
            boolean first = !Realms.done(sp, met);
            Realms.mark(sp, met);
            boolean after = r == Role.ELEVENTH ? Realms.done(sp, "toi") : Realms.done(sp, com.ssbleach.palace.Trials.flag(r.isle()));
            return page(sp, r, line(r, first ? "first" : after ? "after" : "hello"));
        }
        if (r == Role.SMITH || r == Role.TRADER || r == Role.ARCHIVIST) {
            String met = "met_" + r.body;
            boolean first = !Realms.done(sp, met);
            Realms.mark(sp, met);
            return page(sp, r, first ? line(r, "first") : line(r, "hello." + sp.getRandom().nextInt(GREETINGS)));
        }
        if (r == Role.CLERK) {
            return com.ssbleach.squad.Squads.greet(sp);
        }
        return page(sp, r, line(r, "hello." + sp.getRandom().nextInt(r == Role.GATEKEEPER ? 3 : 5)));
    }

    /** What can be said to this person right now. */
    private static List<Option> options(ServerPlayer sp, Role r) {
        List<Option> out = new ArrayList<>();
        switch (r) {
            case CAPTAIN -> {
                out.add(ask(r, "next"));
                out.add(new Option("patrol", Patrol.label(sp)));
                out.add(ask(r, "squads"));
                out.add(ask(r, "sky"));
                out.add(ask(r, "place"));
                if (Realms.done(sp, "king")) {
                    out.add(ask(r, "line"));
                }
                out.add(ask(r, "spell"));
                if (Realms.done(sp, "fisher")) {
                    out.add(ask(r, "watch"));
                }
            }
            case TRADER -> {
                out.add(ask(r, "trade"));
                out.add(ask(r, "shards"));
                out.add(ask(r, "way"));
            }
            case SMITH -> {
                if (ZanpakutoEvents.missing(sp)) {
                    out.add(new Option("lost", Component.translatable("talk.ssbleach.smith.ask.lost")));
                }
                out.add(new Option("temper", Smith.temperLabel(sp)));
                out.add(new Option("look", Smith.lookLabel(sp)));
                out.add(new Option("teach", Smith.teachLabel(sp)));
                if (Realms.done(sp, "plummet")) {
                    out.add(new Option("rivet", Smith.rivetLabel(sp)));
                }
                out.add(new Option("mend", Smith.mendLabel(sp)));
                out.add(ask(r, "forge"));
                out.add(ask(r, "blade"));
                if (Realms.done(sp, "fragment")) {
                    out.add(ask(r, Realms.done(sp, "side_tetsu_done") ? "pieces" : Realms.done(sp, "side_tetsu") ? "bring" : "piece"));
                }
            }
            case ARCHIVIST -> {
                out.add(ask(r, "spells"));
                if (LENDS.stream().anyMatch(b -> LoreBooks.get(b) != null && !LoreBooks.hasSeen(sp, b))) {
                    out.add(ask(r, "reading"));
                }
                Set<String> read = LoreBooks.readIds(sp);
                for (Asked a : ARCHIVE) {
                    if (read.contains(SsBleach.ID + ":" + a.book)) {
                        out.add(ask(r, a.id));
                    }
                }
                if (ours().stream().anyMatch(b -> read.contains(b.id().toString()))) {
                    out.add(ask(r, "copies"));
                }
                if (Realms.done(sp, "meridian")) {
                    out.add(ask(r, "below"));
                }
                if (Realms.done(sp, "hitotsu")) {
                    out.add(ask(r, "nine"));
                }
                out.add(ask(r, "add"));
            }
            case GATEKEEPER -> {
                out.add(ask(r, "run"));
                if (Realms.done(sp, "seam")) {
                    out.add(ask(r, "far"));
                }
                out.add(ask(r, "times"));
                out.add(ask(r, "what"));
                if (Realms.done(sp, "king")) {
                    out.add(ask(r, Realms.done(sp, "side_ren") && Realms.done(sp, "hall_name") && !Realms.done(sp, "side_ren_done") ? "found" : "ren"));
                }
            }
            case SPRINGS, FEAST, FORGE, LOOM, QUIET -> {
                out.add(ask(r, Realms.done(sp, com.ssbleach.palace.Trials.flag(r.isle())) ? "again" : "start"));
                out.add(ask(r, "how"));
                out.add(ask(r, "who"));
            }
            case ELEVENTH -> {
                out.add(ask(r, "name"));
                out.add(ask(r, "king"));
                out.add(ask(r, "voice"));
                out.add(ask(r, "amane"));
            }
            default -> {
            }
        }
        return out;
    }

    private static List<LoreBooks.Book> ours() {
        return LoreBooks.all().stream().filter(b -> b.id().getNamespace().equals(SsBleach.ID) || b.areas().stream().anyMatch(a -> a.startsWith(SsBleach.ID + ":"))).sorted(Comparator.comparing(b -> b.id().toString())).toList();
    }

    private static Page page(ServerPlayer sp, Role r, Component text) {
        if (r == Role.ARCHIVIST) {
            List<LoreBooks.Book> all = ours();
            Set<String> read = LoreBooks.readIds(sp);
            long n = all.stream().filter(b -> read.contains(b.id().toString())).count();
            text = Component.empty().append(text).append("\n\n").append(line(r, "count", n, all.size()));
        }
        return new Page(text, options(sp, r));
    }

    /** The player picked something. @return the next page, or null when the talk is over */
    static Page picked(ServerPlayer sp, Townsfolk who, String id) {
        Role r = who.role();
        if (r == Role.ARCHIVIST && id.startsWith("copy:")) {
            return copy(sp, ResourceLocation.tryParse(id.substring(5)));
        }
        if (r == Role.ARCHIVIST && (id.equals("spells") || id.startsWith("spells:"))) {
            Page p = id.equals("spells") ? com.ssbleach.magic.Spells.shelf(sp, null) : com.ssbleach.magic.Spells.picked(sp, id.substring(7));
            return p != null ? p : page(sp, r, line(r, "hello." + sp.getRandom().nextInt(GREETINGS)));
        }
        if (r == Role.CLERK) {
            return com.ssbleach.squad.Squads.picked(sp, id);
        }
        if (options(sp, r).stream().noneMatch(o -> o.id.equals(id))) {
            return null;
        }
        return switch (id) {
            case "trade" -> {
                Shop.open(sp, who);
                yield null;
            }
            case "start", "again" -> {
                Component no = com.ssbleach.palace.Trials.begin(sp, r.isle());
                yield no == null ? null : page(sp, r, no);
            }
            case "patrol" -> page(sp, r, Patrol.ask(sp));
            case "next" -> page(sp, r, line(r, "next." + step(sp)));
            case "lost" -> page(sp, r, Smith.lost(sp, who));
            case "temper" -> page(sp, r, Smith.temper(sp, who));
            case "rivet" -> page(sp, r, Smith.rivet(sp, who));
            case "teach" -> page(sp, r, Smith.teach(sp, who));
            case "look" -> page(sp, r, Smith.look(sp, who));
            case "mend" -> page(sp, r, Smith.mend(sp, who));
            case "copies" -> copies(sp);
            case "run" -> through(sp, Seam.refuses(sp), Seam::enter);
            case "far" -> through(sp, LongWatch.refuses(sp), LongWatch::enter);
            case "times" -> times(sp);
            case "line" -> page(sp, r, line(r, "line." + (Realms.done(sp, "kudaki") ? 4 : Realms.done(sp, "hitotsu") ? Realms.done(sp, "omoshi") ? 3 : 2 : Realms.done(sp, "hall") ? 1 : 0)));
            case "ren" -> {
                Realms.mark(sp, "side_ren");
                yield page(sp, r, line(r, Realms.done(sp, "side_ren_done") ? "ren.after" : "ren"));
            }
            case "found" -> {
                Realms.mark(sp, "side_ren_done");
                yield page(sp, r, line(r, "found"));
            }
            case "piece" -> {
                Realms.mark(sp, "side_tetsu");
                yield page(sp, r, line(r, "piece", TETSU));
            }
            case "bring" -> page(sp, r, line(r, bring(sp) ? "bring" : "bring.none", TETSU));
            case "nine" -> {
                boolean all = Realms.done(sp, "room_memories");
                Realms.mark(sp, all ? "side_fumi_done" : "side_fumi");
                if (all) {
                    com.ssbleach.nine.Nine.book(sp, "kudaki/the_night_i_made_it");
                }
                yield page(sp, r, line(r, all ? "nine.all" : "nine"));
            }
            case "reading" -> {
                LoreBooks.giveNext(sp, LENDS);
                yield page(sp, r, line(r, id));
            }
            default -> page(sp, r, line(r, id));
        };
    }

    /** How many pieces he wants to look at. */
    static final int TETSU = 5;

    private static boolean bring(ServerPlayer sp) {
        var what = com.ssbleach.item.ModItems.HOGYOKU_FRAGMENT.get();
        if (sp.getInventory().countItem(what) < TETSU) {
            return false;
        }
        int n = TETSU;
        for (ItemStack s : sp.getInventory().items) {
            if (s.is(what) && n > 0) {
                int k = Math.min(n, s.getCount());
                s.shrink(k);
                n -= k;
            }
        }
        Realms.mark(sp, "side_tetsu_done");
        return true;
    }

    /** The gate opens, or its keeper says why it doesn't. */
    private static Page through(ServerPlayer sp, String no, java.util.function.Predicate<ServerPlayer> go) {
        if (no != null) {
            return page(sp, Role.GATEKEEPER, Component.translatable(no));
        }
        Realms.rememberHome(sp);
        go.test(sp);
        return null;
    }

    private static Page times(ServerPlayer sp) {
        var top = Times.of(sp.server).top(5);
        var text = Component.empty().append(line(Role.GATEKEEPER, top.isEmpty() ? "times.none" : "times"));
        for (int i = 0; i < top.size(); i++) {
            text.append("\n" + (i + 1) + ". " + top.get(i).name() + "  " + Times.show(top.get(i).ticks()));
        }
        return page(sp, Role.GATEKEEPER, text);
    }

    /** How far along the player is, for the captain's advice. */
    static String step(ServerPlayer sp) {
        if (Realms.done(sp, "reported")) {
            if (Realms.done(sp, "king")) {
                if (Realms.done(sp, "zero")) {
                    return Realms.done(sp, "toi") ? "end" : Realms.done(sp, "met_eleventh") ? "found" : Realms.done(sp, "palace") ? "palace" : Realms.done(sp, "omoshi") ? "up" : Realms.done(sp, "plummet") ? "deep" : Realms.done(sp, "meridian") ? "dawn" : Realms.done(sp, "watch") ? "watch" : Realms.done(sp, "seam") ? "far" : "after";
                }
                return Realms.done(sp, "court") ? "kazoe" : "rest";
            }
            return Realms.done(sp, "forest") ? "king" : "forest";
        }
        return Realms.done(sp, "fisher") ? "report" : Realms.done(sp, "hueco") ? "hunt" : "key";
    }

    private static Page copies(ServerPlayer sp) {
        Set<String> read = LoreBooks.readIds(sp);
        List<Option> out = new ArrayList<>();
        for (LoreBooks.Book b : ours()) {
            if (read.contains(b.id().toString())) {
                out.add(new Option("copy:" + b.id(), Component.literal(b.title())));
            }
        }
        return new Page(line(Role.ARCHIVIST, "copies"), out);
    }

    private static Page copy(ServerPlayer sp, ResourceLocation id) {
        LoreBooks.Book b = id == null ? null : LoreBooks.get(id);
        if (b == null || !LoreBooks.readIds(sp).contains(id.toString()) || ours().stream().noneMatch(o -> o.id().equals(id))) {
            return null;
        }
        for (ItemStack s : sp.getInventory().items) {
            if (id.equals(LoreBooks.idOf(s))) {
                return page(sp, Role.ARCHIVIST, line(Role.ARCHIVIST, "have"));
            }
        }
        ItemStack s = LoreBooks.stack(b);
        if (!sp.getInventory().add(s)) {
            sp.drop(s, false);
        }
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        return page(sp, Role.ARCHIVIST, line(Role.ARCHIVIST, "given", b.title()));
    }

    /** From the player's screen, so nothing in it is trusted. */
    public static void answer(ServerPlayer sp, int entity, String id) {
        if (sp.level().getEntity(entity) instanceof Townsfolk who && who.distanceToSqr(sp) < 64 && !sp.isSpectator()) {
            Page next = picked(sp, who, id);
            if (next != null) {
                Net.openTalk(sp, entity, next);
            }
        }
    }

}
