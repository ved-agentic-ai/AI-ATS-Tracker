package com.applicationdesk.domain.model;

/** Which tailored document an operation targets. */
public enum DocumentKind {
    CV("CV"), LETTER("cover letter");

    private final String displayName;

    DocumentKind(String displayName) {
        this.displayName = displayName;
    }

    /** Human name used inside prompts ("Review this CV ..." / "Review this cover letter ..."). */
    public String displayName() {
        return displayName;
    }
}
