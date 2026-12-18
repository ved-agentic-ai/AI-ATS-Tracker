package com.applicationdesk.domain.model;

import java.util.Arrays;
import java.util.Locale;

/** Pipeline status of an application (F-ORG-02). The wire value is the lower-case name. */
public enum ApplicationStatus {
    SAVED("Draft"), APPLIED("Applied"), INTERVIEW("Interview"), OFFER("Offer"), REJECTED("Closed");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public String wire() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Lenient parse: unknown or missing values fall back to {@link #SAVED}. */
    public static ApplicationStatus fromWire(String s) {
        return Arrays.stream(values()).filter(v -> v.wire().equalsIgnoreCase(s == null ? "" : s.trim()))
                .findFirst().orElse(SAVED);
    }
}
