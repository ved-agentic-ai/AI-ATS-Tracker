package com.applicationdesk.application.export;

import com.applicationdesk.domain.text.Markdown;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Plain text (CRLF, for Windows and ATS uploads), port of {@code blocksToText}. */
public final class TextExporter {
    private TextExporter() {
    }

    public static String render(List<DocBlock> blocks) {
        List<String> out = new ArrayList<>();
        for (DocBlock b : blocks) {
            switch (b.type()) {
                case NAME -> out.add(Markdown.strip(b.text()).toUpperCase(Locale.ROOT));
                case H -> {
                    out.add("");
                    out.add(Markdown.strip(b.text()).toUpperCase(Locale.ROOT));
                    out.add("-".repeat(Math.min(60, b.text().length())));
                }
                case H3 -> {
                    out.add("");
                    out.add(Markdown.strip(b.text()) + (b.right().isEmpty() ? "" : " | " + b.right()));
                }
                case LI -> out.add("- " + Markdown.strip(b.text()));
                case GAP -> out.add("");
                default -> out.add(Markdown.strip(b.text()));
            }
        }
        return String.join("\r\n", out).replaceAll("(\r\n){3,}", "\r\n\r\n") + "\r\n";
    }
}
