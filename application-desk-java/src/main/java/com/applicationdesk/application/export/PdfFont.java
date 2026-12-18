package com.applicationdesk.application.export;

/** The four standard Helvetica faces (PDF base-14 fonts: no embedding needed, every viewer has them). */
public enum PdfFont {
    REGULAR("Helvetica"), BOLD("Helvetica-Bold"), ITALIC("Helvetica-Oblique"), BOLD_ITALIC("Helvetica-BoldOblique");

    final String baseFont;

    PdfFont(String baseFont) {
        this.baseFont = baseFont;
    }
}
