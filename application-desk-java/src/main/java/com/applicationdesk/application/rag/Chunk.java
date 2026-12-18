package com.applicationdesk.application.rag;

import java.time.Instant;

/**
 * A retrievable piece of evidence.
 *
 * @param source  where it came from (a project note or a past application)
 * @param ref     id of the source document, used to cite and to evaluate retrieval (recall@k)
 * @param title   human-readable label shown to the model, e.g. "Screening Gateway API — overview"
 * @param text    the evidence itself
 * @param when    creation time of the source (applications only), for time-aware questions
 */
public record Chunk(Source source, String ref, String title, String text, Instant when) {
    public enum Source { PROJECT, APPLICATION }

    /** Characters this chunk costs in a prompt (title + text), used for the retrieval budget. */
    public int cost() {
        return text.length() + title.length();
    }
}
