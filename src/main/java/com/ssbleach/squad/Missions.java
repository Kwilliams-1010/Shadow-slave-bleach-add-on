package com.ssbleach.squad;

import com.ssbleach.fx.Sounds;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.item.ModItems;
import com.ssbleach.item.SoulPhone;
import com.ssbleach.realm.Ladder;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.seireitei.Town;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** what a squad is for: twelve kinds of mission, a new one every few minutes, and a fight at the end of most of them. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Missions {
    static final int OFFERS = 4, DAY = 24000, TIERS = 4, EVERY = 6000;
    static final List<String> KINDS = List.of("hunt", "marked", "rescue", "gate", "tears", "patrol", "twins", "clock", "outpost", "supplies", "line", "chained");
    /** Nobody's sent after these until they've seen what they are. */
    private static final java.util.Map<String, String> AFTER = java.util.Map.of("line", "hall", "chained", "omoshi");
    /** How many of a line may get to where they're going. */
    static final int PAST = 3;
    /** These happen somewhere out there. */
    private static final java.util.Set<String> FIELD = java.util.Set.of("marked", "rescue", "tears", "patrol", "twins", "outpost", "line", "chained");
    /** How many tears there are, how many places on a round, and how long a hunt against the clock has. */
    static final int TEARS = 3, POINTS = 4, CLOCK = 6000;
    /** Honour for each kind, before how hard it is. */
    static final int HUNT = 12, MARKED = 18, RESCUE = 20, GATE = 25, TORN = 28, PATROL = 22, TWINS = 26, TIMED = 18, OUTPOST = 24, SUPPLIES = 12, LINED = 26, CHAINED = 30;
    /** How far away it happens, how near they have to come, and how far anybody may stray from it. */
    private static final int LEAST = 52, MOST = 78, FURTHER = 85, FURTHEST = 135, NEAR = 24, FAR = 60;
    private static final int PAUSE = 60, GLOW = 700, NAMES = 12, PEOPLE = 8;
    private static final String K = "squad.ssbleach.";
    private static final Vec3 LINE = new Vec3(0.5, Town.GROUND, 40.5);

    /** What walks about at each level of trouble, and how many are a morning's work. */
    private record Prey(String what, int count) {
    }

    private static final List<List<Prey>> PREY = List.of(
            List.of(new Prey("lesser_hollow", 10), new Prey("winged_hollow", 5)),
            List.of(new Prey("lesser_hollow", 18), new Prey("winged_hollow", 8), new Prey("adjuchas", 3)),
            List.of(new Prey("adjuchas", 6), new Prey("menos_grande", 2), new Prey("winged_hollow", 14)),
            List.of(new Prey("countsworn", 8), new Prey("menos_grande", 4), new Prey("adjuchas", 10)));

    private static final List<Fight> FIGHTS = new ArrayList<>();

    private Missions() {
    }

    // ---- the board

    private static CompoundTag tag(ServerPlayer sp) {
        return Squads.tag(sp);
    }

    static boolean active(ServerPlayer sp) {
        return tag(sp).contains("mission");
    }

    static CompoundTag current(ServerPlayer sp) {
        return tag(sp).getCompound("mission");
    }

    /** One that begins when they say so, where the registrar stands. */
    static boolean byGate(ServerPlayer sp) {
        String t = current(sp).getString("type");
        return active(sp) && (t.equals("gate") || t.equals("exam")) && fight(sp) == null;
    }

    private static int top(ServerPlayer sp) {
        return 1 + Math.min(TIERS - 1, Ladder.chapter(sp));
    }

    static List<CompoundTag> offers(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        long day = Squads.now(sp) / DAY;
        long turn = Squads.now(sp) / EVERY;
        if (!t.contains("offers") || t.getLong("day") != day || t.getList("offers", Tag.TAG_COMPOUND).size() != OFFERS) {
            t.putLong("day", day);
            t.putLong("turn", turn);
            ListTag l = new ListTag();
            for (int i = 0; i < OFFERS; i++) {
                l.add(new CompoundTag());
            }
            t.put("offers", l);
            for (int i = 0; i < OFFERS; i++) {
                l.set(i, fresh(sp, l));
            }
        }
        for (long n = Math.min(OFFERS, turn - t.getLong("turn")); n > 0; n--) { // one at a time, where there's a gap for it
            ListTag l = t.getList("offers", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) {
                if (l.getCompound(i).isEmpty()) {
                    l.set(i, fresh(sp, l));
                    break;
                }
            }
        }
        t.putLong("turn", turn);
        List<CompoundTag> out = new ArrayList<>();
        for (Tag g : t.getList("offers", Tag.TAG_COMPOUND)) {
            out.add((CompoundTag) g);
        }
        return out;
    }

    /** Minutes until something new is on the board, or 0 if there's no room for it. */
    static int soon(ServerPlayer sp) {
        return offers(sp).stream().noneMatch(CompoundTag::isEmpty) ? 0 : (int) ((EVERY - Squads.now(sp) % EVERY + 1199) / 1200);
    }

    /** Not a kind that's up already, nor the one they did last. */
    private static CompoundTag fresh(ServerPlayer sp, ListTag up) {
        List<String> kinds = new ArrayList<>(KINDS);
        for (Tag g : up) {
            kinds.remove(((CompoundTag) g).getString("type"));
        }
        kinds.remove(tag(sp).getString("last"));
        kinds.removeIf(k -> AFTER.containsKey(k) && !com.ssbleach.realm.Realms.done(sp, AFTER.get(k)));
        RandomSource r = sp.getRandom();
        return make(kinds.get(r.nextInt(kinds.size())), Math.max(1, top(sp) - r.nextInt(2)), r);
    }

    /** What the stores are short of, and how many at the first level and for each after it. */
    private static final List<Object[]> SHORT = List.of(new Object[] {"mask_shard", 6, 3}, new Object[] {"reishi_dust", 6, 4}, new Object[] {"menos_cloth", 2, 2}, new Object[] {"soul_candy", 2, 1});

    private static Item wanted(CompoundTag m) {
        return ForgeRegistries.ITEMS.getValue(SsBleach.id(m.getString("what")));
    }

    /** Whether they're carrying what was asked for. */
    static boolean carries(ServerPlayer sp) {
        CompoundTag m = current(sp);
        return m.getString("type").equals("supplies") && sp.getInventory().countItem(wanted(m)) >= m.getInt("need");
    }

    /** @return whether she took it */
    static boolean hand(ServerPlayer sp) {
        if (!carries(sp)) {
            return false;
        }
        CompoundTag m = current(sp);
        Item what = wanted(m);
        int n = m.getInt("need");
        for (int i = 0; i < sp.getInventory().getContainerSize() && n > 0; i++) {
            var s = sp.getInventory().getItem(i);
            if (s.is(what)) {
                int k = Math.min(n, s.getCount());
                s.shrink(k);
                n -= k;
            }
        }
        finish(sp);
        return true;
    }

    static CompoundTag make(String kind, int tier, RandomSource r) {
        CompoundTag m = new CompoundTag();
        m.putString("type", kind);
        m.putInt("tier", tier);
        m.putInt("who", r.nextInt(kind.equals("rescue") ? PEOPLE : NAMES));
        if (kind.equals("hunt") || kind.equals("clock")) {
            List<Prey> l = PREY.get(tier - 1);
            Prey p = l.get(r.nextInt(l.size()));
            m.putString("what", p.what);
            m.putInt("need", kind.equals("hunt") ? p.count : Math.max(2, Math.round(p.count * 0.6f)));
        } else if (kind.equals("supplies")) {
            Object[] s = SHORT.get(r.nextInt(SHORT.size()));
            m.putString("what", (String) s[0]);
            m.putInt("need", (int) s[1] + (int) s[2] * (tier - 1));
        } else {
            m.putBoolean("desert", tier > 1 && r.nextBoolean());
        }
        return m;
    }

    static CompoundTag offer(ServerPlayer sp, String i) {
        List<CompoundTag> l = offers(sp);
        int n = i.length() == 1 && Character.isDigit(i.charAt(0)) ? i.charAt(0) - '0' : -1;
        return n < 0 || n >= l.size() || l.get(n).isEmpty() ? null : l.get(n);
    }

    static void take(ServerPlayer sp, CompoundTag m, String i) {
        tag(sp).put("mission", m.copy());
        tag(sp).putString("last", m.getString("type"));
        ListTag l = tag(sp).getList("offers", Tag.TAG_COMPOUND);
        l.set(i.charAt(0) - '0', new CompoundTag());
        if (byGate(sp)) {
            hold(sp);
        }
    }

    static void drop(ServerPlayer sp) {
        Fight f = fight(sp);
        if (f != null) {
            f.over();
            FIGHTS.remove(f);
        }
        tag(sp).remove("mission");
    }

    static void exam(ServerPlayer sp) {
        CompoundTag m = new CompoundTag();
        m.putString("type", "exam");
        m.putInt("tier", top(sp));
        m.putInt("who", sp.getRandom().nextInt(NAMES));
        tag(sp).put("mission", m);
        hold(sp);
    }

    // ---- what it says

    private static Component prey(CompoundTag m) {
        EntityType<?> e = ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(m.getString("what")));
        return e == null ? Component.empty() : e.getDescription();
    }

    private static Component marked(CompoundTag m) {
        return Component.translatable(K + "marked." + m.getInt("who"));
    }

    /** The second of a pair. */
    private static Component other(CompoundTag m) {
        return Component.translatable(K + "marked." + (m.getInt("who") + 5) % NAMES);
    }

    private static Component lost(CompoundTag m) {
        return Component.translatable(K + "lost." + m.getInt("who"));
    }

    private static Component place(CompoundTag m) {
        return Component.translatable(K + "place." + (m.getBoolean("desert") ? "desert" : "overworld"));
    }

    static MutableComponent title(CompoundTag m) {
        String t = m.getString("type");
        return switch (t) {
            case "hunt", "clock" -> Component.translatable(K + t, m.getInt("need"), prey(m));
            case "supplies" -> Component.translatable(K + t, m.getInt("need"), wanted(m).getDescription());
            case "twins" -> Component.translatable(K + t, marked(m), other(m));
            case "tears", "patrol", "outpost", "line", "chained" -> Component.translatable(K + t);
            case "marked" -> Component.translatable(K + "mark", marked(m));
            case "rescue" -> Component.translatable(K + "rescue", lost(m));
            default -> Component.translatable(K + (t.equals("gate") ? "hold" : t));
        };
    }

    static Component brief(ServerPlayer sp, CompoundTag m) {
        String t = m.getString("type");
        MutableComponent out = switch (t) {
            case "hunt" -> Component.translatable(K + "hunt.brief", m.getInt("need"), prey(m)).append(m.contains("have") ? Component.literal(" ").append(Component.translatable(K + "hunt.have", m.getInt("have"), m.getInt("need"))) : Component.empty());
            case "clock" -> Component.translatable(K + "clock.brief", m.getInt("need"), prey(m), CLOCK / 1200);
            case "supplies" -> Component.translatable(K + "supplies.brief", m.getInt("need"), wanted(m).getDescription());
            case "twins" -> Component.translatable(K + "twins.brief", marked(m), other(m), place(m));
            case "tears" -> Component.translatable(K + "tears.brief", TEARS, place(m));
            case "patrol" -> Component.translatable(K + "patrol.brief", POINTS, place(m));
            case "outpost" -> Component.translatable(K + "outpost.brief", place(m));
            case "line" -> Component.translatable(K + "line.brief", place(m), PAST);
            case "chained" -> Component.translatable(K + "chained.brief", place(m));
            case "marked" -> Component.translatable(K + "mark.brief", marked(m), place(m));
            case "rescue" -> Component.translatable(K + "rescue.brief", lost(m), place(m));
            default -> Component.translatable(K + t + ".brief");
        };
        return t.equals("exam") ? out : out.append("\n\n").append(Component.translatable(K + "pay", m.getInt("tier"), honour(m), shards(sp, m), dust(sp, m)));
    }

    /** What the badge says. */
    static void remind(ServerPlayer sp) {
        if (Squads.of(sp) == null) {
            sp.displayClientMessage(Component.translatable(K + "call.none"), true);
        } else if (!active(sp)) {
            sp.displayClientMessage(Component.translatable(K + "idle"), true);
        } else {
            CompoundTag m = current(sp);
            sp.displayClientMessage(title(m).append(where(sp, m)), true);
        }
    }

    /** And what to do about it from here. */
    private static Component where(ServerPlayer sp, CompoundTag m) {
        String t = m.getString("type");
        if (t.equals("hunt") || t.equals("clock")) {
            MutableComponent c = Component.literal(": ").append(Component.translatable(K + "hunt.have", m.getInt("have"), m.getInt("need")));
            if (m.contains("until")) {
                long left = Math.max(0, m.getLong("until") - Squads.now(sp)) / 20;
                c.append(Component.literal(String.format(java.util.Locale.ROOT, "  %d:%02d", left / 60, left % 60)));
            }
            return c;
        }
        if (t.equals("supplies")) {
            int have = Math.min(m.getInt("need"), sp.getInventory().countItem(wanted(m)));
            return Component.literal(": ").append(Component.translatable(K + "hunt.have", have, m.getInt("need"))).append(have < m.getInt("need") ? Component.empty() : Component.literal(", ").append(Component.translatable(K + "at.ume")));
        }
        if (t.equals("gate") || t.equals("exam")) {
            return Component.literal(": ").append(Component.translatable(K + "at.gate"));
        }
        if (sp.level().dimension() != land(m)) {
            return Component.literal(": ").append(Component.translatable(K + "at.realm", place(m)));
        }
        if (!m.contains("x")) {
            return Component.literal(": ").append(Component.translatable(K + "at.walk"));
        }
        double dx = m.getInt("x") + 0.5 - sp.getX(), dz = m.getInt("z") + 0.5 - sp.getZ();
        return Component.literal(t.equals("tears") || t.equals("patrol") ? " (" + (m.getInt("site") + 1) + "/" + (t.equals("tears") ? TEARS : POINTS) + "): " : ": ").append(Component.translatable(K + "at.there", Math.round(Math.hypot(dx, dz)), Component.translatable("way.ssbleach." + SoulPhone.way(dx, dz))));
    }

    // ---- what it pays

    static int honour(CompoundTag m) {
        int base = switch (m.getString("type")) {
            case "hunt" -> HUNT;
            case "marked" -> MARKED;
            case "rescue" -> RESCUE;
            case "gate" -> GATE;
            case "tears" -> TORN;
            case "patrol" -> PATROL;
            case "twins" -> TWINS;
            case "clock" -> TIMED;
            case "outpost" -> OUTPOST;
            case "supplies" -> SUPPLIES;
            case "line" -> LINED;
            case "chained" -> CHAINED;
            default -> 0;
        };
        return Math.round(base * (1 + 0.15f * (m.getInt("tier") - 1)));
    }

    private static float share(ServerPlayer sp) {
        return Squads.of(sp) == Squad.LEDGER ? 1 + Squad.LEDGER.worth(Squads.seat(sp)) / 100 : 1;
    }

    private static int shards(ServerPlayer sp, CompoundTag m) {
        return Math.round((3 + 2 * m.getInt("tier")) * share(sp));
    }

    private static int dust(ServerPlayer sp, CompoundTag m) {
        return Math.round((3 + 3 * m.getInt("tier")) * share(sp));
    }

    /** Something better, now and then: the higher it was, the more often. */
    private static Item find(CompoundTag m, RandomSource r) {
        return find(m.getInt("tier"), r);
    }

    public static Item find(int t, RandomSource r) {
        if (r.nextFloat() > 0.3f + 0.12f * t) {
            return null;
        }
        return switch (r.nextInt(t + 1)) {
            case 0 -> ModItems.SOUL_CANDY.get();
            case 1 -> ModItems.MENOS_CLOTH.get();
            case 2 -> ModItems.INTACT_MASK.get();
            case 3 -> ModItems.HOURGLASS_STEEL.get();
            default -> r.nextInt(4) == 0 ? ModItems.GRAIN_OF_ZERO.get() : ModItems.WATCH_SILVER.get();
        };
    }

    /** @param part how much of what's in the bag: all for whoever took it, half for whoever helped. The honour's the same for both */
    private static void pay(ServerPlayer sp, CompoundTag m, float part) {
        int h = honour(m), s = Math.max(1, Math.round(shards(sp, m) * part)), d = Math.max(1, Math.round(dust(sp, m) * part));
        Squads.give(sp, ModItems.MASK_SHARD.get(), s);
        Squads.give(sp, ModItems.REISHI_DUST.get(), d);
        Item more = part < 1 ? null : find(m, sp.getRandom());
        if (more != null) {
            Squads.give(sp, more, 1);
        }
        sp.sendSystemMessage(Component.translatable(K + (part < 1 ? "helped" : "done"), title(m), h, s, d).withStyle(ChatFormatting.GREEN));
        if (more != null) {
            sp.sendSystemMessage(Component.translatable(K + "found", more.getDescription()).withStyle(ChatFormatting.GREEN));
        }
        sp.playNotifySound(Sounds.MISSION_DONE.get(), SoundSource.PLAYERS, 1, 1);
        Squads.honour(sp, h);
    }

    private static void finish(ServerPlayer sp) {
        CompoundTag m = current(sp).copy();
        tag(sp).remove("mission");
        CompoundTag t = tag(sp);
        t.putInt("done", t.getInt("done") + 1);
        com.ssbleach.realm.Realms.mark(sp, "mission");
        if (m.getString("type").equals("exam")) {
            Squads.rise(sp);
        } else {
            pay(sp, m, 1);
        }
    }

    /** A Hollow fell. Whoever is in the same squad and close by hunts together. */
    static void killed(ServerPlayer by, Hollow what) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(what.getType());
        for (ServerPlayer sp : by.serverLevel().players()) {
            if (sp != by && (Squads.of(sp) != Squads.of(by) || sp.distanceToSqr(what) > 48 * 48) || !active(sp)) {
                continue;
            }
            CompoundTag m = current(sp);
            if ((m.getString("type").equals("hunt") || m.getString("type").equals("clock")) && id != null && id.getPath().equals(m.getString("what"))) {
                if (m.getString("type").equals("clock") && !m.contains("until")) { // it starts with the first of them
                    m.putLong("until", Squads.now(sp) + CLOCK);
                    sp.sendSystemMessage(Component.translatable(K + "begins.clock", CLOCK / 1200).withStyle(ChatFormatting.YELLOW));
                }
                m.putInt("have", m.getInt("have") + 1);
                if (m.getInt("have") >= m.getInt("need")) {
                    finish(sp);
                } else {
                    remind(sp);
                }
            }
        }
    }

    // ---- getting there

    private static ResourceKey<Level> land(CompoundTag m) {
        return m.getBoolean("desert") ? HuecoMundo.LEVEL : Level.OVERWORLD;
    }

    static void tick(ServerPlayer sp) {
        if (sp.tickCount % 20 != 6 || !active(sp) || !sp.isAlive() || sp.isSpectator()) {
            return;
        }
        CompoundTag m = current(sp);
        String t = m.getString("type");
        if (t.equals("clock") && m.contains("until")) {
            if (Squads.now(sp) > m.getLong("until")) { // they can have another go, from the beginning
                m.remove("until");
                m.remove("have");
                sp.sendSystemMessage(Component.translatable(K + "lost.clock").withStyle(ChatFormatting.RED));
            } else {
                remind(sp);
            }
            return;
        }
        if (!FIELD.contains(t) || sp.level().dimension() != land(m) || fight(sp) != null || Squads.now(sp) < m.getLong("after")) {
            return;
        }
        if (!m.contains("x")) {
            BlockPos p = somewhere(sp);
            if (p == null) {
                return; // at sea, perhaps: it'll look again
            }
            m.putInt("x", p.getX());
            m.putInt("y", p.getY());
            m.putInt("z", p.getZ());
            if (m.getInt("site") == 0) {
                sp.sendSystemMessage(Component.translatable(K + "at." + t, t.equals("rescue") ? lost(m) : marked(m)).withStyle(ChatFormatting.YELLOW));
            }
        }
        double dx = m.getInt("x") + 0.5 - sp.getX(), dz = m.getInt("z") + 0.5 - sp.getZ(), far = Math.hypot(dx, dz);
        if (far > 400) { // they went another way: it comes to them
            m.remove("x");
        } else if (far > (t.equals("patrol") ? 10 : NEAR)) {
            remind(sp);
        } else if (t.equals("patrol") && m.getInt("site") < POINTS - 1) { // nothing here. The next one's a walk away
            next(sp, m, 0);
            sp.sendSystemMessage(Component.translatable(K + "point." + sp.getRandom().nextInt(4), m.getInt("site"), POINTS).withStyle(ChatFormatting.YELLOW));
            sp.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 0.8f + 0.12f * m.getInt("site"));
        } else {
            ServerLevel w = sp.serverLevel();
            BlockPos p = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(m.getInt("x"), 0, m.getInt("z")));
            begin(new Fight(sp, m, w, Vec3.atBottomCenterOf(p)));
        }
    }

    private static void next(ServerPlayer sp, CompoundTag m, int rest) {
        m.putInt("site", m.getInt("site") + 1);
        m.putInt("fromx", m.getInt("x"));
        m.putInt("fromz", m.getInt("z"));
        for (String k : new String[] {"x", "y", "z"}) {
            m.remove(k);
        }
        m.putLong("after", Squads.now(sp) + rest);
    }

    /** Dry, level ground some way off, where the world is already there. A long way if there's enough of it, and never back the way they came. */
    private static BlockPos somewhere(ServerPlayer sp) {
        ServerLevel w = sp.serverLevel();
        RandomSource r = sp.getRandom();
        CompoundTag m = current(sp);
        for (int i = 0; i < 30; i++) {
            boolean far = i < 18;
            double a = r.nextDouble() * Math.PI * 2, d = far ? FURTHER + r.nextDouble() * (FURTHEST - FURTHER) : LEAST + r.nextDouble() * (MOST - LEAST);
            int x = Mth.floor(sp.getX() + Math.cos(a) * d), z = Mth.floor(sp.getZ() + Math.sin(a) * d);
            if (!w.hasChunk(x >> 4, z >> 4) || m.contains("fromx") && Math.hypot(m.getInt("fromx") - x, m.getInt("fromz") - z) < LEAST) {
                continue;
            }
            int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos p = new BlockPos(x, y, z);
            if (y > w.getMinBuildHeight() + 1 && w.getFluidState(p.below()).isEmpty() && w.getFluidState(p).isEmpty() && w.getWorldBorder().isWithinBounds(p) && Math.abs(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 3, z) - y) < 4 && Math.abs(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z + 3) - y) < 4) {
                return p;
            }
        }
        return null;
    }

    // ---- the fight

    /** A few waves of them, somebody who mustn't fall, and a bar across the top for everyone who's there. */
    static final class Fight {
        final UUID owner;
        final CompoundTag m;
        final ServerLevel w;
        final Vec3 at;
        final String type;
        final int tier, waves;
        final List<Mob> foes = new ArrayList<>();
        /** The ones the badge told them about. Having a name isn't enough: Shadow Slave gives everything one. */
        final java.util.Set<Mob> leaders = new java.util.HashSet<>();
        final ServerBossEvent bar;
        Comrade person;
        int wave, rest = 40, age, sent, since, past;

        Fight(ServerPlayer sp, CompoundTag m, ServerLevel w, Vec3 at) {
            this.owner = sp.getUUID();
            this.m = m.copy();
            this.w = w;
            this.at = at;
            this.type = m.getString("type");
            this.tier = Mth.clamp(m.getInt("tier"), 1, TIERS);
            this.waves = switch (type) {
                case "marked", "twins", "tears", "patrol", "line", "chained" -> 1;
                case "rescue" -> 3;
                case "outpost" -> 4;
                case "gate" -> 3 + (tier + 1) / 2;
                default -> 6;
            };
            this.bar = new ServerBossEvent(title(m), type.equals("marked") || type.equals("twins") ? BossEvent.BossBarColor.RED : type.equals("tears") ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
        }

        List<ServerPlayer> here() {
            return w.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(at) < FAR * FAR).toList();
        }

        ServerPlayer mine() {
            return w.getPlayerByUUID(owner) instanceof ServerPlayer sp ? sp : w.getServer().getPlayerList().getPlayer(owner);
        }

        void over() {
            bar.removeAllPlayers();
            foes.forEach(f -> {
                if (f.isAlive()) {
                    w.sendParticles(Spark.glow(0x14121C, 2.4f), f.getX(), f.getY(0.5), f.getZ(), 20, 0.5, 0.6, 0.5, 0.05);
                    f.discard();
                }
            });
            if (person != null) {
                person.leave();
            }
        }
    }

    /** Something's going on near here already. */
    public static boolean fighting(ServerLevel w, Vec3 p, double r) {
        return FIGHTS.stream().anyMatch(f -> f.w == w && f.at.distanceToSqr(p) < r * r);
    }

    static Fight fight(ServerPlayer sp) {
        return FIGHTS.stream().filter(f -> f.owner.equals(sp.getUUID())).findFirst().orElse(null);
    }

    static void hold(ServerPlayer sp) {
        if (fight(sp) == null && sp.level().dimension() == Seireitei.LEVEL) {
            if (FIGHTS.stream().anyMatch(f -> f.w == sp.level())) { // one at a time
                sp.displayClientMessage(Component.translatable(K + "gate.busy"), false);
                return;
            }
            begin(new Fight(sp, current(sp), sp.serverLevel(), LINE));
        }
    }

    private static void begin(Fight f) {
        float power = f.here().stream().map(Power::scale).max(Float::compare).orElse(1f);
        if (f.waves > 1) {
            boolean lost = f.type.equals("rescue");
            f.person = Comrade.make(f.w, lost ? Comrade.Duty.LOST : Comrade.Duty.HOLD, lost ? f.m.getInt("who") % 2 == 0 ? Role.TOWNSWOMAN : Role.TOWNSMAN : Role.GUARD, lost ? lost(f.m) : Component.translatable(K + "sergeant"), null, (lost ? 60 : 110) + 40 * power, 3 * power, 1_000_000);
            f.person.moveTo(f.at.x, f.at.y, f.at.z, 0, 0);
            f.w.addFreshEntity(f.person);
        }
        FIGHTS.add(f);
        f.here().forEach(p -> {
            p.sendSystemMessage(Component.translatable(K + "begins." + f.type, f.type.equals("rescue") ? lost(f.m) : marked(f.m), other(f.m)).withStyle(ChatFormatting.YELLOW));
            p.playNotifySound(Sounds.ALARM.get(), SoundSource.PLAYERS, 1, 1);
        });
    }

    private static Mob spawn(Fight f, EntityType<? extends Mob> type, float health, float hits, boolean leads) {
        RandomSource r = f.w.random;
        Vec3 p = null;
        for (int i = 0; i < 12 && p == null; i++) {
            boolean town = f.w.dimension() == Seireitei.LEVEL;
            double a = r.nextDouble() * Math.PI * 2, d = 11 + r.nextDouble() * 5;
            Vec3 q = town ? new Vec3(r.nextDouble() * 18 - 9 + 0.5, Town.GROUND, 57 + r.nextDouble() * 6) : f.at.add(Math.cos(a) * d, 0, Math.sin(a) * d);
            if (!town) {
                q = Vec3.atBottomCenterOf(f.w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(q)));
            }
            if (Math.abs(q.y - f.at.y) < 9 && f.w.noCollision(type.getDimensions().makeBoundingBox(q)) || i == 11) {
                p = q;
            }
        }
        Mob e = type.create(f.w);
        if (e == null || p == null) {
            return null;
        }
        e.moveTo(p.x, p.y, p.z, (float) Math.toDegrees(Math.atan2(-(f.at.x - p.x), f.at.z - p.z)), 0);
        e.finalizeSpawn(f.w, f.w.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.EVENT, null, null);
        times(e, Attributes.MAX_HEALTH, health);
        times(e, Attributes.ATTACK_DAMAGE, hits);
        e.setHealth(e.getMaxHealth());
        e.setPersistenceRequired();
        if (leads) {
            e.setCustomName(marked(f.m));
            e.setCustomNameVisible(true);
            f.leaders.add(e);
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1_000_000, 0, false, false));
        }
        f.w.addFreshEntity(e);
        f.foes.add(e);
        if (f.person != null && r.nextInt(2) == 0) {
            e.setTarget(f.person);
        }
        // it comes through a tear that shuts behind it
        Conjured.make(f.w, Conjured.Kind.RIPPLE, p.add(0, 0.1, 0), 0, null, 14, leads ? 4 : 2, null).painted(0x5A3C8C, 0xFFFFFF, 1);
        f.w.sendParticles(Spark.glow(0x14121C, 3), p.x, p.y + 1.2, p.z, 26, 0.3, 1, 0.3, 0.02);
        f.w.sendParticles(Spark.glow(0x9A6CFF, 1.8f), p.x, p.y + 1.2, p.z, 12, 0.3, 1, 0.3, 0.06);
        return e;
    }

    private static void times(Mob e, Attribute what, float by) {
        var a = e.getAttribute(what);
        if (a != null) {
            a.setBaseValue(Math.min(1024, a.getBaseValue() * by));
        }
    }

    private static void wave(Fight f) {
        f.wave++;
        f.since = f.age;
        int more = Math.min(3, Math.max(0, f.here().size() - 1));
        if (f.type.equals("line") || f.type.equals("chained")) {
            ours(f, more);
            return;
        }
        float health = 1 + 0.55f * (f.tier - 1), hits = 1 + 0.22f * (f.tier - 1);
        boolean last = f.wave == f.waves, exam = f.type.equals("exam"), twins = f.type.equals("twins"), leads = twins || f.type.equals("marked") || exam && last || f.type.equals("gate") && last;
        int small = switch (f.type) {
            case "marked", "twins" -> 2 + f.tier;
            case "tears" -> 3 + f.tier + f.m.getInt("site");
            case "patrol" -> 5 + f.tier;
            case "rescue" -> 2 + f.wave;
            default -> 3 + f.wave;
        };
        small = small + more * 2 - (leads ? 1 : 0);
        for (int i = 0; i < small; i++) {
            spawn(f, i % 3 == 2 ? ModEntities.WINGED_HOLLOW.get() : ModEntities.LESSER_HOLLOW.get(), health * 1.3f, hits, false);
        }
        if (f.tier > 1 && (f.wave % 2 == 0 || last)) {
            for (int i = 0; i < f.tier / 2 + more / 2; i++) {
                spawn(f, ModEntities.ADJUCHAS.get(), 0.6f + 0.25f * f.tier, 0.75f + 0.12f * f.tier, false);
            }
        }
        if (f.type.equals("tears") && f.tier > 1 && f.m.getInt("site") == TEARS - 1) {
            spawn(f, ModEntities.ADJUCHAS.get(), 0.9f + 0.3f * f.tier, 0.85f + 0.12f * f.tier, false);
        }
        if (twins) { // neither is as strong as one that's alone, but there are two
            boolean low = f.tier == 1;
            for (int i = 0; i < 2; i++) {
                Mob e = spawn(f, low ? ModEntities.LESSER_HOLLOW.get() : ModEntities.ADJUCHAS.get(), low ? 5 + more : 0.9f + 0.35f * f.tier + 0.4f * more, low ? 1.5f : 0.85f + 0.14f * f.tier, true);
                if (e != null && i == 1) {
                    e.setCustomName(other(f.m));
                }
            }
        } else if (leads) {
            if (f.tier == 1) {
                spawn(f, ModEntities.LESSER_HOLLOW.get(), 7 + 2 * more, 1.8f, true);
            } else {
                spawn(f, ModEntities.ADJUCHAS.get(), (1.1f + 0.45f * f.tier + 0.5f * more) * (exam ? 1.6f : 1), (0.9f + 0.15f * f.tier) * (exam ? 1.2f : 1), true);
            }
        }
        f.sent = f.foes.size();
        f.w.playSound(null, f.foes.isEmpty() ? BlockPos.containing(f.at) : f.foes.get(0).blockPosition(), Sounds.TEAR.get(), SoundSource.HOSTILE, 1.4f, 1);
        f.w.playSound(null, BlockPos.containing(f.at), Sounds.HOLLOW_ROAR.get(), SoundSource.HOSTILE, 1, 1);
    }

    /** The two that came out of the nine pieces: a line of them that only wants to get past, and some of the dead who've found a way up. */
    private static void ours(Fight f, int more) {
        boolean line = f.type.equals("line");
        int n = line ? 7 + f.tier + 3 * more : 1 + f.tier + 2 * more;
        for (int i = 0; i < n; i++) {
            if (!line) {
                Mob e = spawn(f, ModEntities.TETHERED.get(), 0.45f + 0.15f * f.tier, 0.5f + 0.1f * f.tier, false);
                if (e instanceof com.ssbleach.hollow.Tethered t) {
                    t.stray();
                    t.rise();
                }
                continue;
            }
            Mob e = spawn(f, i % 3 == 1 ? ModEntities.SKITTER.get() : ModEntities.LESSER_HOLLOW.get(), 1, 1, false);
            if (e instanceof Hollow h) { // they come from one side, and they're all going to the same place
                double a = f.m.getInt("x") * 0.7 + f.m.getInt("z") + (i - n / 2.0) * 0.07, d = 30 + (i % 4) * 2.5;
                h.moveTo(Vec3.atBottomCenterOf(f.w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(f.at.add(Math.cos(a) * d, 0, Math.sin(a) * d)))));
                com.ssbleach.nine.Nine.walks(h, f.w, 0.8f + 0.35f * f.tier);
            }
        }
        f.sent = f.foes.size();
        Conjured.make(f.w, Conjured.Kind.MARK, f.at.add(0, 0.06, 0), 0, null, 1600, 3, k -> FIGHTS.contains(f)).painted(line ? 0xB48CFF : 0xFF9A3C, 0xFFFFFF, 0);
        f.w.playSound(null, BlockPos.containing(f.at), line ? Sounds.HOLLOW_ROAR.get() : net.minecraft.sounds.SoundEvents.CHAIN_FALL, SoundSource.HOSTILE, 2, 0.6f);
    }

    /** @return whether too many have got there */
    private static boolean through(Fight f) {
        for (Mob e : List.copyOf(f.foes)) {
            if (e instanceof Hollow h && e.isAlive()) {
                if (f.age % 5 == 0) {
                    com.ssbleach.nine.Nine.on(h, f.at, 0.6);
                }
                if (e.position().subtract(f.at).horizontalDistance() < 3) {
                    f.w.sendParticles(Spark.glow(0xB48CFF, 2.4f), e.getX(), e.getY(0.5), e.getZ(), 24, 0.4, 0.6, 0.4, 0.05);
                    f.w.playSound(null, e.blockPosition(), Sounds.TEAR.get(), SoundSource.HOSTILE, 1, 0.8f);
                    e.discard();
                    f.past++;
                    f.here().forEach(p -> p.displayClientMessage(Component.translatable(K + "line.past", f.past, PAST).withStyle(ChatFormatting.RED), true));
                }
            }
        }
        return f.past >= PAST;
    }

    /** @return false once it's over */
    private static boolean go(Fight f) {
        f.age++;
        if (f.age % 10 == 1) {
            List<ServerPlayer> here = f.here();
            f.bar.getPlayers().stream().filter(p -> !here.contains(p)).toList().forEach(f.bar::removePlayer);
            here.forEach(f.bar::addPlayer);
            if (here.isEmpty()) {
                return lose(f, "gone");
            }
        }
        if (f.person != null && !f.person.isAlive()) {
            return lose(f, "fell");
        }
        boolean line = f.type.equals("line");
        if (line && through(f)) {
            return lose(f, "past");
        }
        f.foes.removeIf(e -> !e.isAlive());
        if (f.person != null) {
            f.bar.setName(Component.translatable(K + "bar", f.person.getName(), Math.max(1, f.wave), f.waves));
            f.bar.setProgress(Mth.clamp(f.person.getHealth() / f.person.getMaxHealth(), 0, 1));
        } else {
            boolean named = f.type.equals("marked") || f.type.equals("twins");
            float is = 0;
            for (Mob e : f.foes) {
                is += !named ? 1 : f.leaders.contains(e) ? e.getHealth() / e.getMaxHealth() : 0;
            }
            f.bar.setProgress(f.wave == 0 ? 1 : Mth.clamp(is / (f.type.equals("marked") ? 1 : named ? 2 : Math.max(1, f.sent)), 0, 1));
        }
        if (f.age % 20 == 0) {
            for (Mob e : f.foes) {
                if (e.position().distanceToSqr(f.at) > 46 * 46) { // nobody has to go looking for the last one
                    e.moveTo(f.at.x + f.w.random.nextInt(9) - 4, f.at.y + 0.5, f.at.z + f.w.random.nextInt(9) - 4, e.getYRot(), 0);
                }
                if (!line && (e.getTarget() == null || !e.getTarget().isAlive())) {
                    List<ServerPlayer> p = f.here().stream().filter(x -> !x.isCreative()).toList();
                    e.setTarget(f.person != null && (p.isEmpty() || f.w.random.nextInt(2) == 0) ? f.person : p.isEmpty() ? null : p.get(f.w.random.nextInt(p.size())));
                }
                if (f.age - f.since > GLOW) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                }
            }
        }
        if (!f.foes.isEmpty()) {
            f.rest = PAUSE;
            return true;
        }
        if (f.wave >= f.waves) {
            return win(f);
        }
        if (--f.rest <= 0) {
            wave(f);
            if (f.waves > 1) {
                f.here().forEach(p -> p.displayClientMessage(Component.translatable(K + "wave", f.wave, f.waves), true));
            }
        }
        return true;
    }

    private static boolean win(Fight f) {
        ServerPlayer mine = f.mine();
        if (f.type.equals("tears") && f.m.getInt("site") < TEARS - 1) { // that one's shut. There's another
            Conjured.make(f.w, Conjured.Kind.RIPPLE, f.at.add(0, 0.1, 0), 0, null, 20, 9, null).painted(0x9A6CFF, 0xFFFFFF, 1);
            f.w.playSound(null, BlockPos.containing(f.at), Sounds.TEAR.get(), SoundSource.PLAYERS, 1.2f, 0.6f);
            if (mine != null && active(mine) && current(mine).getString("type").equals("tears")) {
                next(mine, current(mine), 60);
                f.here().forEach(p -> p.sendSystemMessage(Component.translatable(K + "tear.shut", f.m.getInt("site") + 1, TEARS).withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }
        for (ServerPlayer p : f.here()) {
            if (p == mine || Squads.of(p) == null) {
                continue;
            }
            if (!f.type.equals("exam")) {
                pay(p, f.m, 0.5f);
            } else if (Squads.examined(p)) { // whoever was ready for it, and stood there, has passed as well
                Squads.rise(p);
            }
        }
        if (f.person != null) {
            f.here().forEach(p -> p.sendSystemMessage(Component.translatable(K + "thanks." + f.type, f.person.getName())));
        }
        if (mine != null && active(mine)) {
            finish(mine);
        }
        return false;
    }

    private static boolean lose(Fight f, String how) {
        ServerPlayer mine = f.mine();
        if (mine != null && active(mine)) {
            CompoundTag m = current(mine);
            m.remove("x"); // it isn't over: they can try again, somewhere else, in a minute
            m.putLong("after", Squads.now(mine) + 600);
            mine.sendSystemMessage(Component.translatable(K + "lost." + how + (f.type.equals("gate") || f.type.equals("exam") ? ".gate" : f.person == null && !f.type.equals("marked") ? ".field" : ""), f.person == null ? marked(f.m) : f.person.getName()).withStyle(ChatFormatting.RED));
        }
        return false;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !FIGHTS.isEmpty()) {
            for (Fight f : List.copyOf(FIGHTS)) {
                if (FIGHTS.contains(f) && !go(f)) {
                    f.over();
                    FIGHTS.remove(f);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        FIGHTS.forEach(Fight::over); // or they'd be standing about when the world opens again
        FIGHTS.clear();
    }
}
