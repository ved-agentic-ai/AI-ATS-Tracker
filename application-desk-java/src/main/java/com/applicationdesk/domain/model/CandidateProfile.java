package com.applicationdesk.domain.model;

/**
 * The candidate's master material (F-MASTER-01..03): master CV, master cover letter, free-text notes
 * ("letterFacts" in the browser app) and an optional example letter used for tone.
 */
public record CandidateProfile(String ownerId, Cv cv, CoverLetter letter, String notes, String styleExample) {
    public CandidateProfile {
        ownerId = Lists.text(ownerId);
        cv = cv == null ? Cv.empty() : cv;
        letter = letter == null ? CoverLetter.empty() : letter;
        notes = Lists.text(notes);
        styleExample = Lists.text(styleExample);
    }

    public static CandidateProfile empty(String ownerId) {
        return new CandidateProfile(ownerId, Cv.empty(), CoverLetter.empty(), "", "");
    }

    /** Notes as prompts expect them: "(none)" when empty. */
    public String notesOrNone() {
        return notes.isBlank() ? "(none)" : notes;
    }
}
