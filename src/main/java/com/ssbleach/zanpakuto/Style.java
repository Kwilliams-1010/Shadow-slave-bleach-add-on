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
    WARD("Hold back", "Stand before", "Quiet"),
    /** Catches whoever is in front and drags them in. */
    LASH("Bind", "Drag down", "Reach past"),
    /** Splinters that find their own way. */
    SWARM("Descend on", "Fill", "Hunt through"),
    /** You step back, and what you left behind cuts for you. */
    ECHO("Answer", "Repeat", "Remember"),
    /** You go up, and you come down on them. */
    FALL("Crush", "Bring down", "Fall on");

    final String[] verbs;

    Style(String... verbs) {
        this.verbs = verbs;
    }

    /** The other one that suits the same kind of person. A smith can teach a blade to be released that way instead. */
    public Style twin() {
        return values()[(ordinal() + 4) % 8];
    }

    public String key() {
        return "zanpakuto.ssbleach.style." + name().toLowerCase(Locale.ROOT);
    }
}
