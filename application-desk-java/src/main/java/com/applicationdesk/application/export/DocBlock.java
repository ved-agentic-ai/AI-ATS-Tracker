package com.applicationdesk.application.export;

/**
 * Format-neutral document block (port of the browser app's blocks): {@code name, sub, contact, h, h3, meta, li, p,
 * gap}. One block list feeds the Word, OpenDocument and plain-text writers (Adapter pattern).
 */
public record DocBlock(Type type, String text, String right) {
    public enum Type { NAME, SUB, CONTACT, H, H3, META, LI, P, GAP }

    public DocBlock {
        text = text == null ? "" : text;
        right = right == null ? "" : right;
    }

    static DocBlock of(Type t, String text) {
        return new DocBlock(t, text, "");
    }
}
