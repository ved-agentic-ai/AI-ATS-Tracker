package com.applicationdesk.application.export;

import java.util.Locale;

/** Download formats (F-EXP-01..04) with their media types and file extensions. */
public enum ExportFormat {
    PDF("application/pdf", "pdf"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    ODT("application/vnd.oasis.opendocument.text", "odt"),
    TXT("text/plain;charset=UTF-8", "txt");

    public final String mediaType;
    public final String extension;

    ExportFormat(String mediaType, String extension) {
        this.mediaType = mediaType;
        this.extension = extension;
    }

    public static ExportFormat parse(String s) {
        try {
            return valueOf((s == null ? "pdf" : s).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("format must be pdf, docx, odt or txt");
        }
    }
}
