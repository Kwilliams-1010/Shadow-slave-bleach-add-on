package com.ssbleach.realm;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.nine.Hall;
import com.ssbleach.nine.Room;
import com.ssbleach.palace.Palace;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.seam.Seam;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.watch.LongWatch;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The one road through the story. Each area asks for a rank and for the chapter before it, and each chapter finished lets a blade grow by a tier.
 * Every door asks here, and so does anything else that would drop somebody into an area.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Ladder {
    /** What ends each chapter, in order. A tier of the blade opens with each. */
    public static final List<String> CHAPTERS = List.of("fisher", "king", "zero", "meridian", "omoshi", "vouched", "toi");
    /** How many chapters the blade's own powers wait for. */
    public static final int ART = 1, WEAPON_ART = 2, BANKAI = 3, LAST_ACT = 4, ACE = 5;
    private static final String GRANTED = "ssbleach_chapter";

    /**
     * @param chapters how many have to be behind them
     * @param also     one more thing that has to have happened, or null
     * @param mark     what's noted once somebody has been there
     */
    public record Area(ResourceKey<Level> level, Rank rank, int chapters, String also, String mark, String noStory, String noAlso, String noRank) {
    }

    private static final Set<UUID> INVITED = new HashSet<>(), OUT = new HashSet<>();
    private static List<Area> areas;

    private Ladder() {
    }

    public static List<Area> areas() {
        if (areas == null) {
            areas = List.of(
                    new Area(Seireitei.LEVEL, Rank.SLEEPER, 0, null, "seireitei", null, null, "item.ssbleach.hell_butterfly.rank"),
                    new Area(HuecoMundo.LEVEL, Rank.AWAKENED, 0, "met_captain", "hueco", null, "item.ssbleach.garganta_key.captain", "item.ssbleach.garganta_key.rank"),
                    new Area(MenosForest.LEVEL, Rank.ASCENDED, 1, "reported", "forest", "item.ssbleach.garganta_key.sealed", "item.ssbleach.garganta_key.report", "item.ssbleach.garganta_key.ascended"),
                    new Area(CourtOfZero.LEVEL, Rank.TRANSCENDENT, 2, null, "court", "item.ssbleach.garganta_key.king", null, "item.ssbleach.garganta_key.transcendent"),
                    new Area(Seam.LEVEL, Rank.TRANSCENDENT, 3, null, "seam", "talk.ssbleach.gatekeeper.run.zero", null, "talk.ssbleach.gatekeeper.run.rank"),
                    new Area(LongWatch.LEVEL, Rank.SUPREME, 3, "seam", "watch", "talk.ssbleach.gatekeeper.far.zero", "talk.ssbleach.gatekeeper.far.seam", "talk.ssbleach.gatekeeper.far.rank"),
                    new Area(Plummet.LEVEL, Rank.SUPREME, 4, null, "plummet", "item.ssbleach.plumb_line.awake", null, "item.ssbleach.plumb_line.rank"),
                    new Area(Palace.LEVEL, Rank.SACRED, 5, null, "palace", "item.ssbleach.plumb_line.held", null, "item.ssbleach.plumb_line.sacred"),
                    // beside the road, not on it
                    new Area(Hall.LEVEL, Rank.TRANSCENDENT, 2, null, "hall", "item.ssbleach.intact_mask.king", null, "item.ssbleach.intact_mask.rank"),
                    new Area(Room.LEVEL, Rank.SUPREME, 5, "hitotsu", "room", "item.ssbleach.plumb_line.awake", "item.ssbleach.plumb_line.hall", "item.ssbleach.plumb_line.rank"));
        }
        return areas;
    }

    /** How many chapters are behind them, without a gap: 0 to 7. */
    public static int chapter(Player p) {
        int n = 0;
        while (n < CHAPTERS.size() && Realms.done(p, CHAPTERS.get(n))) {
            n++;
        }
        return Math.max(n, granted(p));
    }

    private static int granted(Player p) {
        return Math.min(CHAPTERS.size(), Realms.kept(p).getInt(GRANTED));
    }

    /** An operator's word that they've come this far. 0 takes it back. */
    public static void grant(Player p, int chapters) {
        Realms.kept(p).putInt(GRANTED, chapters);
    }

    /** The highest tier their blade can be reforged to. */
    public static int tier(Player p) {
        return tier(chapter(p));
    }

    public static int tier(int chapter) {
        return Math.min(8, 1 + chapter);
    }

    /** What has to be done to finish a chapter, counted from 1. */
    public static MutableComponent deed(int chapter) {
        return Component.translatable("story.ssbleach.deed." + Math.max(1, Math.min(CHAPTERS.size(), chapter)));
    }

    /** @return why this area is shut to them, or null */
    public static String shut(ServerPlayer sp, ResourceKey<Level> to) {
        if (sp.isCreative() || sp.isSpectator() || INVITED.contains(sp.getUUID())) {
            return null;
        }
        for (Area a : areas()) {
            if (a.level == to) {
                boolean been = Realms.done(sp, a.mark); // nobody is locked out of somewhere they've already got to
                if (!been && chapter(sp) < a.chapters) {
                    return a.noStory;
                }
                if (!been && a.also != null && !Realms.done(sp, a.also) && granted(sp) < Math.max(1, a.chapters)) {
                    return a.noAlso;
                }
                return PlayerSoulApi.rank(sp).atLeast(a.rank) ? null : a.noRank;
            }
        }
        return null;
    }

    /** For operators' commands: the next door is open to them, whatever they've done. */
    public static void invite(ServerPlayer sp) {
        INVITED.add(sp.getUUID());
    }

    /** The same, for doors that check for themselves. */
    public static boolean anyway(ServerPlayer sp, java.util.function.Predicate<ServerPlayer> go) {
        invite(sp);
        try {
            return go.test(sp);
        } finally {
            INVITED.remove(sp.getUUID());
        }
    }

    // ---- everything that isn't a door

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTravel(EntityTravelToDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !INVITED.contains(sp.getUUID())) {
            String no = shut(sp, e.getDimension());
            if (no != null) {
                e.setCanceled(true);
                tell(sp, no);
            }
        }
    }

    /** Not every way of moving somebody asks first. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onArrive(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !INVITED.remove(sp.getUUID())) {
            String no = shut(sp, e.getTo());
            if (no != null) {
                OUT.add(sp.getUUID());
                tell(sp, no);
            }
        }
    }

    /** They're on their way back out, so nothing should begin for them here. */
    public static boolean leaving(ServerPlayer sp) {
        return OUT.contains(sp.getUUID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp && !OUT.isEmpty() && OUT.remove(sp.getUUID())) {
            Realms.goHome(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        INVITED.remove(e.getEntity().getUUID());
        OUT.remove(e.getEntity().getUUID());
    }

    private static void tell(ServerPlayer sp, String why) {
        sp.displayClientMessage(Component.translatable(why).withStyle(ChatFormatting.GOLD), true);
        sp.sendSystemMessage(Component.translatable("story.ssbleach.shut", Component.translatable(why)).withStyle(ChatFormatting.GRAY));
    }

    // ---- the road, read out

    /** What finishing a chapter gives. */
    public static List<Component> road(ServerPlayer sp) {
        List<Component> out = new java.util.ArrayList<>();
        int at = chapter(sp);
        out.add(Component.translatable("story.ssbleach.head", at, CHAPTERS.size()).withStyle(ChatFormatting.GOLD));
        for (int i = 1; i <= CHAPTERS.size(); i++) {
            ChatFormatting c = i <= at ? ChatFormatting.GREEN : i == at + 1 ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY;
            out.add(Component.translatable("story.ssbleach.line." + (i <= at ? "done" : i == at + 1 ? "now" : "later"), i, deed(i), Component.translatable("story.ssbleach.where." + i), Component.translatable("story.ssbleach.gives." + i)).withStyle(c));
        }
        return out;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("story").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            road(sp).forEach(sp::sendSystemMessage);
            return 1 + chapter(sp);
        }).then(Commands.literal("set").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("chapters", IntegerArgumentType.integer(0, CHAPTERS.size())).executes(c -> {
            ServerPlayer who = EntityArgument.getPlayer(c, "player");
            grant(who, IntegerArgumentType.getInteger(c, "chapters"));
            int now = chapter(who);
            c.getSource().sendSuccess(() -> Component.translatable("story.ssbleach.set", who.getDisplayName(), now, CHAPTERS.size()), true);
            return 1 + now;
        }))))));
    }
}
