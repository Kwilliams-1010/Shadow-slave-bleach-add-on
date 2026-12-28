package com.ssbleach.seireitei;

/** Who someone in the Seireitei is, and which body they have. */
public enum Role {
    CAPTAIN("captain"), TRADER("trader"), SMITH("smith"), ARCHIVIST("archivist"), GUARD("guard"), GATEKEEPER("guard"), TOWNSMAN("townsman"), TOWNSWOMAN("townswoman"), DUMMY("straw_dummy"),
    // The Falling Palace. New ones go at the end: people are saved by number.
    SPRINGS("keeper_springs"), FEAST("keeper_feast"), FORGE("keeper_forge"), LOOM("keeper_loom"), QUIET("keeper_quiet"), ELEVENTH("eleventh"),
    // The squads' registrar, by the gate.
    CLERK("townswoman");

    public final String body;

    Role(String body) {
        this.body = body;
    }

    /** The trial this one keeps, or null. */
    public com.ssbleach.palace.Skyhold.Isle isle() {
        return ordinal() >= SPRINGS.ordinal() && ordinal() <= QUIET.ordinal() ? com.ssbleach.palace.Skyhold.Isle.values()[ordinal() - SPRINGS.ordinal()] : null;
    }

    public String key() {
        return "talk.ssbleach." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
