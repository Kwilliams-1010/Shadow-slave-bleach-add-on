package com.ssbleach.magic;

import com.shadowslavemod.soul.Rank;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Every spell there is: which way it goes, its number, who may learn it, what it costs, how long it rests and how long it takes to say. Weakest first in each way. */
public enum Spell {
    NEEDLE(Way.BREAKING, 4, Rank.SLEEPER, 14, 50, 16, 0xDDF2FF, 0, 0),
    LANTERN(Way.BREAKING, 11, Rank.AWAKENED, 26, 120, 30, 0xFF9A3C, 8, 8),
    STRING(Way.BREAKING, 33, Rank.ASCENDED, 38, 200, 40, 0xFFE65A, 14, 16),
    WIND(Way.BREAKING, 57, Rank.TRANSCENDENT, 46, 260, 46, 0x9FE8C8, 20, 28),
    MOONS(Way.BREAKING, 74, Rank.SUPREME, 64, 420, 64, 0xC9C4FF, 28, 44),
    NIGHT(Way.BREAKING, 96, Rank.SACRED, 95, 900, 90, 0x6A3CC8, 40, 64),
    STAY(Way.BINDING, 1, Rank.SLEEPER, 14, 120, 16, 0xFFD27A, 4, 4),
    KNOTS(Way.BINDING, 9, Rank.AWAKENED, 26, 240, 30, 0xFF7A96, 8, 8),
    WALL(Way.BINDING, 21, Rank.AWAKENED, 24, 260, 22, 0xFFF4DC, 8, 10),
    CHAINS(Way.BINDING, 44, Rank.ASCENDED, 30, 200, 32, 0xC8CEDC, 14, 16),
    PILLARS(Way.BINDING, 62, Rank.TRANSCENDENT, 48, 360, 50, 0xD8C49A, 20, 28),
    GATE(Way.BINDING, 80, Rank.SUPREME, 60, 700, 60, 0xE8564A, 28, 44),
    HANDS(Way.MENDING, 2, Rank.SLEEPER, 22, 240, 26, 0x9BE88C, 6, 6),
    MORNING(Way.MENDING, 35, Rank.TRANSCENDENT, 60, 600, 60, 0xFFE9A0, 24, 32);

    public enum Way { BREAKING, BINDING, MENDING }

    /** How many lines there are to say, and how often it has to have been cast for each level. */
    public static final int LINES = 3;
    static final int[] CASTS = {0, 8, 25, 60, 120};
    public static final int BY_HEART = CASTS.length;

    public final Way way;
    public final int number, cost, rest, chant, color, shards, dust;
    public final Rank rank;

    Spell(Way way, int number, Rank rank, int cost, int rest, int chant, int color, int shards, int dust) {
        this.way = way;
        this.number = number;
        this.rank = rank;
        this.cost = cost;
        this.rest = rest;
        this.chant = chant;
        this.color = color;
        this.shards = shards;
        this.dust = dust;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return "spell.ssbleach." + id();
    }

    public MutableComponent title() {
        return Component.translatable(key()).withStyle(s -> s.withColor(color));
    }

    /** With its way and number in front, as it's said. */
    public MutableComponent whole() {
        return Component.translatable("spell.ssbleach.way." + way.name().toLowerCase(Locale.ROOT), number, Component.translatable(key())).withStyle(s -> s.withColor(color));
    }

    /** 1 to 5. */
    public static int level(int casts) {
        int l = 1;
        while (l < BY_HEART && casts >= CASTS[l]) {
            l++;
        }
        return l;
    }

    /** Ticks to say all of it. */
    public int chant(int level) {
        return Math.max(8, Math.round(chant * (1 - 0.09f * (level - 1))));
    }

    public float cost(int level) {
        return cost * (1 - 0.05f * (level - 1));
    }

    /** What comes of it: half, if none of it was said, unless it's known by heart. */
    public static float strength(int level, float said) {
        return (level >= BY_HEART ? 1 : 0.5f + 0.5f * Math.max(0, Math.min(1, said))) * (1 + 0.08f * (level - 1));
    }

    @Nullable
    public static Spell at(int i) {
        return i < 0 || i >= values().length ? null : values()[i];
    }

    @Nullable
    public static Spell named(String id) {
        for (Spell s : values()) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }
}
