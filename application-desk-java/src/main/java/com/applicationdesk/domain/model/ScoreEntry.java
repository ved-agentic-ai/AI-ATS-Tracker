package com.applicationdesk.domain.model;

import java.time.Instant;

/** One before -> after ATS score change (F-ATS-03). */
public record ScoreEntry(DocumentKind kind, int before, int after, String label, Instant at) {
    public ScoreEntry {
        label = Lists.text(label);
        at = at == null ? Instant.EPOCH : at;
    }

    public int delta() {
        return after - before;
    }
}
