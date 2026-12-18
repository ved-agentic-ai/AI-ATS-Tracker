package com.applicationdesk.application.export;

import java.util.ArrayList;
import java.util.List;

/** Greedy word wrapping by measured width (like jsPDF's splitTextToSize); over-long words are broken by character. */
final class TextWrap {
    private TextWrap() {
    }

    static List<String> split(String text, PdfFont font, double size, double maxWidth) {
        List<String> lines = new ArrayList<>();
        for (String para : (text == null ? "" : text).split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                if (word.isEmpty()) {
                    continue;
                }
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (PdfDocument.width(candidate, font, size) <= maxWidth) {
                    line.setLength(0);
                    line.append(candidate);
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                // a single word wider than the line: break it
                String rest = word;
                while (PdfDocument.width(rest, font, size) > maxWidth && rest.length() > 1) {
                    int n = rest.length() - 1;
                    while (n > 1 && PdfDocument.width(rest.substring(0, n), font, size) > maxWidth) {
                        n--;
                    }
                    lines.add(rest.substring(0, n));
                    rest = rest.substring(n);
                }
                line.append(rest);
            }
            lines.add(line.toString());
        }
        return lines;
    }
}
