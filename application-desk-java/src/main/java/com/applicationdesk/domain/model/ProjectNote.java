package com.applicationdesk.domain.model;

import java.time.Instant;

/**
 * One entry of the knowledge base, "My work and projects" (F-WORK-01).
 *
 * <p>{@code content} is either a {@code String} (plain-text notes) or a generic JSON tree made of
 * {@code Map<String,Object>}, {@code List<Object>} and scalars, exactly as imported. Keeping it generic lets the
 * candidate import any project format; the chunker decides how to split it for retrieval.
 */
public record ProjectNote(String id, String ownerId, String title, String summary, Object content,
                          boolean useInRetrieval, int sortOrder, Instant addedAt) {
    public ProjectNote {
        id = Lists.text(id);
        ownerId = Lists.text(ownerId);
        title = title == null || title.isBlank() ? "Project" : title;
        summary = Lists.text(summary);
        addedAt = addedAt == null ? Instant.EPOCH : addedAt;
    }

    public ProjectNote withUse(boolean use) {
        return new ProjectNote(id, ownerId, title, summary, content, use, sortOrder, addedAt);
    }
}
