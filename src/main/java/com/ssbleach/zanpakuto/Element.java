package com.ssbleach.zanpakuto;

import java.util.Locale;

/** What a zanpakutō is made of. Each has five first names of its own, with their meanings. */
public enum Element {
    FLAME(0xFF6A2B, "Homura", "Blazing", "Kagari", "Bonfire", "Hibana", "Spark", "Enka", "Flame-Song", "Kaen", "Burning"),
    ICE(0x9BE3FF, "Fubuki", "Blizzard", "Shimo", "Frost", "Tsurara", "Icicle", "Yuki", "Snow", "Hisame", "Cold-Rain"),
    STORM(0xF5E663, "Inazuma", "Lightning", "Raimei", "Thunder", "Arashi", "Storm", "Narukami", "Thunder-God", "Shiden", "Violet-Bolt"),
    WIND(0x9CF0B4, "Hayate", "Gale", "Tsumuji", "Whirlwind", "Kogarashi", "Winter-Wind", "Nagi", "Stillness", "Kaza", "Wind"),
    SHADOW(0x6B4FA8, "Kage", "Shadow", "Yami", "Darkness", "Oboro", "Haze", "Kuro", "Black", "Yoiyami", "Dusk"),
    MOON(0xDDE4FF, "Tsuki", "Moon", "Mikazuki", "Crescent", "Gekko", "Moonlight", "Akatsuki", "Daybreak", "Hoshi", "Star"),
    BLOOD(0xC2183C, "Kurenai", "Crimson", "Higan", "Far-Shore", "Shura", "Carnage", "Beni", "Scarlet", "Chigiri", "Oath"),
    STONE(0xB59B7C, "Iwao", "Boulder", "Kurogane", "Iron", "Ishizue", "Bedrock", "Hagane", "Steel", "Mine", "Summit");

    public final int color;
    private final String[] names;

    Element(int color, String... names) {
        this.color = color;
        this.names = names;
    }

    int nameCount() {
        return names.length / 2;
    }

    String name(int i) {
        return names[i * 2];
    }

    String meaning(int i) {
        return names[i * 2 + 1];
    }

    public String key() {
        return "zanpakuto.ssbleach.element." + name().toLowerCase(Locale.ROOT);
    }
}
