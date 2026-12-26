package com.ssbleach.zanpakuto;

import java.util.Locale;

/** What the blade does when it's released. */
public enum Style {
    /** A flying slash. */
    FANG("Pierce", "Howl at", "Cut open"),
    /** A burst all around you. */
    BLOOM("Swallow", "Scatter", "Drown"),
    /** A dash that cuts whatever it passes. */
    STEP("Cross", "Outrun", "Slip past"),
    /** A guard that throws enemies back. */
    WARD("Hold back", "Stand before", "Quiet");

    final String[] verbs;

    Style(String... verbs) {
        this.verbs = verbs;
    }

    public String key() {
        return "zanpakuto.ssbleach.style." + name().toLowerCase(Locale.ROOT);
    }
}
