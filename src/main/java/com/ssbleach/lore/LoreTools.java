package com.ssbleach.lore;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Turns a signed book into lore. The books are kept as an ordinary data pack in the world's folder, in the format
 * Shadow Slave reads, so they travel with the world and can be edited by hand.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class LoreTools {
    /** Places of ours that books can be found in. Any place Shadow Slave uses works too. */
    public static final List<String> PLACES = List.of("white_desert", "menos_forest", "seireitei", "grand_fisher", "shirotsuno");
    private static final String PACK = "ssbleach_lore", FOLDER = "data/ssbleach_world/lore_books";

    private LoreTools() {
    }

    private static Path pack(MinecraftServer server) {
        return server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(PACK);
    }

    /** "white_desert" is one of ours; "shadowslave:overworld" and "*" are left as they are. */
    public static String area(String place) {
        return PLACES.contains(place) ? SsBleach.ID + ":" + place : place;
    }

    private static TreeSet<String> known() {
        TreeSet<String> out = new TreeSet<>(PLACES);
        LoreBooks.all().forEach(b -> b.areas().stream().filter(a -> !a.startsWith(SsBleach.ID + ":")).forEach(out::add));
        return out;
    }

    static String slug(String title) {
        String s = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "book" : s.substring(0, Math.min(40, s.length()));
    }

    /** The words on each page, without the formatting a signed book wraps them in. */
    private static List<String> pages(CompoundTag tag) {
        List<String> out = new ArrayList<>();
        ListTag pages = tag.getList("pages", Tag.TAG_STRING);
        for (int i = 0; i < pages.size(); i++) {
            Component c;
            try {
                c = Component.Serializer.fromJson(pages.getString(i));
            } catch (RuntimeException e) {
                c = Component.literal(pages.getString(i));
            }
            String text = c == null ? "" : c.getString();
            if (!text.isBlank()) {
                out.add(text);
            }
        }
        return out;
    }

    /** @return the new book's id, or null if there is nothing written in it */
    public static String add(MinecraftServer server, ItemStack book, String place) throws IOException {
        List<String> pages = pages(book.getOrCreateTag());
        if (pages.isEmpty()) {
            return null;
        }
        String title = book.getTag().getString("title"), base = slug(title), name = base;
        Path folder = pack(server).resolve(FOLDER);
        Files.createDirectories(folder);
        Path meta = pack(server).resolve("pack.mcmeta");
        if (!Files.exists(meta)) {
            Files.writeString(meta, "{\"pack\":{\"pack_format\":15,\"description\":\"Lore books written in this world\"}}");
        }
        for (int n = 2; Files.exists(folder.resolve(name + ".json")); n++) {
            name = base + "_" + n;
        }
        JsonObject o = new JsonObject();
        o.addProperty("title", title.substring(0, Math.min(32, title.length())));
        o.addProperty("author", book.getTag().getString("author"));
        JsonArray areas = new JsonArray(), text = new JsonArray();
        areas.add(area(place));
        pages.forEach(text::add);
        o.add("areas", areas);
        o.addProperty("weight", 10);
        o.add("pages", text);
        Files.writeString(folder.resolve(name + ".json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(o));
        reload(server);
        return name;
    }

    public static boolean remove(MinecraftServer server, String name) throws IOException {
        if (!name.matches("[a-z0-9_]+") || !Files.deleteIfExists(pack(server).resolve(FOLDER).resolve(name + ".json"))) {
            return false;
        }
        reload(server);
        return true;
    }

    public static List<String> list(MinecraftServer server) {
        Path folder = pack(server).resolve(FOLDER);
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> all = Files.list(folder)) {
            return all.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).sorted().toList();
        } catch (IOException e) {
            SsBleach.LOG.error("Can't list this world's lore books", e);
            return List.of();
        }
    }

    /** Reads every data pack again, the way /reload does, with ours switched on. */
    private static void reload(MinecraftServer server) {
        var packs = server.getPackRepository();
        packs.reload();
        List<String> on = new ArrayList<>(packs.getSelectedIds());
        String id = "file/" + PACK;
        if (!on.contains(id) && packs.isAvailable(id)) {
            on.add(id);
        }
        server.reloadResources(on).exceptionally(e -> {
            SsBleach.LOG.error("Couldn't reload after changing the lore books", e);
            return null;
        });
    }

    private static int add(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = c.getSource().getPlayerOrException();
        ItemStack held = sp.getMainHandItem();
        if (!held.is(Items.WRITTEN_BOOK) || !held.hasTag()) {
            c.getSource().sendFailure(Component.translatable("lore.ssbleach.no_book"));
            return 0;
        }
        String place = StringArgumentType.getString(c, "place");
        if (!known().contains(place)) {
            c.getSource().sendFailure(Component.translatable("lore.ssbleach.no_place", place));
            return 0;
        }
        try {
            String name = add(sp.server, held, place);
            if (name == null) {
                c.getSource().sendFailure(Component.translatable("lore.ssbleach.empty"));
                return 0;
            }
            c.getSource().sendSuccess(() -> Component.translatable("lore.ssbleach.added", held.getTag().getString("title"), place, name), true);
            return 1;
        } catch (IOException e) {
            SsBleach.LOG.error("Couldn't save the lore book", e);
            c.getSource().sendFailure(Component.translatable("lore.ssbleach.failed"));
            return 0;
        }
    }

    private static int remove(CommandContext<CommandSourceStack> c) {
        String name = StringArgumentType.getString(c, "book");
        try {
            if (remove(c.getSource().getServer(), name)) {
                c.getSource().sendSuccess(() -> Component.translatable("lore.ssbleach.removed", name), true);
                return 1;
            }
            c.getSource().sendFailure(Component.translatable("lore.ssbleach.unknown", name));
        } catch (IOException e) {
            SsBleach.LOG.error("Couldn't remove the lore book {}", name, e);
            c.getSource().sendFailure(Component.translatable("lore.ssbleach.failed"));
        }
        return 0;
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        List<String> all = list(c.getSource().getServer());
        c.getSource().sendSuccess(() -> all.isEmpty() ? Component.translatable("lore.ssbleach.none") : Component.translatable("lore.ssbleach.list", all.size(), String.join(", ", all)), false);
        return all.size();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("lore").requires(s -> s.hasPermission(2))
                .then(Commands.literal("add").then(Commands.argument("place", StringArgumentType.greedyString()).suggests((c, b) -> SharedSuggestionProvider.suggest(known(), b)).executes(LoreTools::add)))
                .then(Commands.literal("list").executes(LoreTools::list))
                .then(Commands.literal("remove").then(Commands.argument("book", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(list(c.getSource().getServer()), b)).executes(LoreTools::remove)))));
    }
}
