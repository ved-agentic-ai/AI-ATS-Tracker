package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.ScoreEntry;
import java.util.List;

/** F-ATS-03 and F-EDIT-02: evidence-backed suggestions, automatic improvement and free-text revision. */
public interface ImproveDocumentUseCase {

    record Suggestion(String title, String detail, String evidence) {
    }

    record Suggestions(List<Suggestion> suggestions, List<String> canAdd, List<String> cannotAdd) {
    }

    Suggestions suggest(String applicationId, DocumentKind kind);

    /** Rewrites the document to raise its ATS score; returns the before → after entry (also stored). */
    ScoreEntry improveAutomatically(String applicationId, DocumentKind kind);

    /** Applies one suggestion or any free-text instruction; returns before → after. */
    ScoreEntry revise(String applicationId, DocumentKind kind, String instruction);
}
