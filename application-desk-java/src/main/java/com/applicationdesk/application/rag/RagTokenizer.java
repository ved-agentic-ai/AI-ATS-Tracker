package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Tokenizer for retrieval: lower-case words incl. {@code c++ c# node.js}, English stop words removed. */
public final class RagTokenizer {

    private static final Set<String> STOP = Set.of(("a an and are as at be by for from has have in is it of on or that the this to "
            + "was were with will i my me we our you your they their it's its not no but if then than so such into over under about after before").split(" "));
    private static final Pattern NON_TOKEN = Pattern.compile("[^\\p{L}\\p{N}+#.\\s-]", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern WS = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern EDGE = Pattern.compile("^[.\\-]+|[.\\-]+$");

    private RagTokenizer() {
    }

    public static List<String> tokenize(String s) {
        String cleaned = NON_TOKEN.matcher(s == null ? "" : s.toLowerCase(Locale.ROOT)).replaceAll(" ");
        List<String> out = new ArrayList<>();
        for (String w : WS.split(cleaned)) {
            String t = EDGE.matcher(w).replaceAll("");
            if (t.length() > 1 && !STOP.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }
}
