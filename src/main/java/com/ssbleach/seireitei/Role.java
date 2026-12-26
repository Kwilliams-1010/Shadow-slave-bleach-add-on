package com.ssbleach.seireitei;

/** Who someone in the Seireitei is, and which body they have. */
public enum Role {
    CAPTAIN("captain"), TRADER("trader"), SMITH("smith"), ARCHIVIST("archivist"), GUARD("guard"), GATEKEEPER("guard"), TOWNSMAN("townsman"), TOWNSWOMAN("townswoman"), DUMMY("straw_dummy");

    public final String body;

    Role(String body) {
        this.body = body;
    }

    public String key() {
        return "talk.ssbleach." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
