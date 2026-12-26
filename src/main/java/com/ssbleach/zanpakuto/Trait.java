package com.ssbleach.zanpakuto;

import java.util.Locale;

/** The small, always-on gift of the blade. */
public enum Trait {
    /** Blows give back a tenth of their damage as health. */
    THIRST,
    /** 10% faster while it's in hand. */
    SWIFT,
    /** 2 more attack damage. */
    HEAVY,
    /** Releasing it costs a quarter less essence. */
    CALM;

    public String key() {
        return "zanpakuto.ssbleach.trait." + name().toLowerCase(Locale.ROOT);
    }
}
