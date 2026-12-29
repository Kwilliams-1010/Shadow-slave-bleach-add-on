package com.ssbleach.squad;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The six squads of the last watch, and what each is good at. */
public enum Squad {
    /** Hollows hurt them less. */
    GATE(0x8FB4E8),
    /** Whoever stands with them heals when a Hollow falls. */
    LANTERN(0xFFD98A),
    /** They're quick in the realms. */
    ROAD(0x9BE8B0),
    /** They hurt Hollows more. */
    WHETSTONE(0xE8E8F4),
    /** They're paid better. */
    LEDGER(0xC9A8FF),
    /** Their essence comes back when a Hollow falls. */
    FIRE(0xFF9A6A);

    public final int color;

    Squad(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return "squad.ssbleach." + id();
    }

    public Component title() {
        return Component.translatable(key()).withStyle(s -> s.withColor(color));
    }

    public static Squad named(String s) {
        for (Squad q : values()) {
            if (q.id().equals(s)) {
                return q;
            }
        }
        return null;
    }

    /** What its gift is worth to somebody in this seat, as it's told to them: percent, hearts' halves or essence. */
    float worth(int seat) {
        int n = seat + 1;
        return switch (this) {
            case GATE -> 3 * n;
            case LANTERN -> 1 + 0.5f * seat;
            case ROAD -> 2 * n;
            case WHETSTONE -> 2 * n;
            case LEDGER -> 10 * n;
            case FIRE -> 2 + seat;
        };
    }
}
