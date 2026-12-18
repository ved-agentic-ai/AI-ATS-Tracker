package com.applicationdesk.domain.text;

/** The app's only markup is {@code **bold**}; plain-text consumers strip it (same as {@code stripMd} in JS). */
public final class Markdown {
    private Markdown() {
    }

    public static String strip(String s) {
        return s == null ? "" : s.replace("**", "");
    }
}
