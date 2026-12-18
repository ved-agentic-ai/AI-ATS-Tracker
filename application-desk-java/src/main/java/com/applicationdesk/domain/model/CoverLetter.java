package com.applicationdesk.domain.model;

import java.util.List;

/**
 * A cover letter. Paragraphs may start with a bold lead-in ({@code **Streaming.** ...}).
 * Defaults match {@code normLetter()} in the browser app.
 */
public record CoverLetter(String date, String toLabel, String toLine, String re, String salutation,
                          List<String> paragraphs, String closing) {
    public CoverLetter {
        date = Lists.text(date);
        toLabel = toLabel == null || toLabel.isBlank() ? "Hiring Team" : toLabel;
        toLine = Lists.text(toLine);
        re = Lists.text(re);
        salutation = salutation == null || salutation.isBlank() ? "Dear Hiring Team," : salutation;
        paragraphs = Lists.copy(paragraphs);
        closing = closing == null || closing.isBlank() ? "Sincerely," : closing;
    }

    public static CoverLetter empty() {
        return new CoverLetter("", null, "", "", null, List.of(), null);
    }

    public CoverLetter withDate(String d) {
        return new CoverLetter(d, toLabel, toLine, re, salutation, paragraphs, closing);
    }
}
