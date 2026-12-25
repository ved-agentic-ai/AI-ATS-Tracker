package com.applicationdesk.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One document of the browser app's own storage (its profile, preferences and each application are documents keyed
 * by id, the same shape the Claude artifact database keeps). When the browser app is served by this service, it
 * saves these documents here instead, so the data lives in PostgreSQL / Amazon RDS with the rest of the user's data.
 *
 * <p>The service stores the JSON as the app wrote it (opaque, value object); the app owns its document format, which
 * is what keeps the browser app and the service independently deployable.
 *
 * @param id        the app's document id, e.g. {@code master}, {@code prefs} or an application id
 * @param json      the document, a JSON object
 * @param updatedAt when the service stored this version
 */
public record UserDocument(String id, String json, Instant updatedAt) {

    /** The ids the app uses are short and URL-safe; anything else is refused before it reaches the database. */
    public static final Pattern ID = Pattern.compile("[A-Za-z0-9._:-]{1,120}");

    /** Upper bound per document, the same as the artifact database's (an application with a full CV is ~40 kB). */
    public static final int MAX_BYTES = 1_000_000;

    public UserDocument {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Document id must be 1-120 characters of letters, digits and . _ : -");
        }
    }
}
