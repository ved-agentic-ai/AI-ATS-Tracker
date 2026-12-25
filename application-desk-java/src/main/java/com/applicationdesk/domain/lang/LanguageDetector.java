package com.applicationdesk.domain.lang;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cheap local check whether a posting is English (DOMAIN_RULES §4, port of {@code looksEnglish}).
 * Non-English postings are translated by the model (prompt {@code posting.translate}) and ATS-scored on the
 * translation. A heuristic on purpose: it costs nothing and only decides whether to spend a model call.
 */
public final class LanguageDetector {

    private static final Set<String> EN_WORDS = Set.of(("the and of to in for with you we our will your are is be as on an or a "
            + "this that have experience team work skills role").split(" "));
    private static final Pattern WORD = Pattern.compile("\\p{L}+");
    static final double THRESHOLD = 0.07;
    static final int MIN_WORDS = 15;

    /** Share of common English function words; texts under 15 words count as English (1.0). */
    public double englishRatio(String text) {
        Matcher m = WORD.matcher(text == null ? "" : text.toLowerCase(Locale.ROOT));
        int total = 0, english = 0;
        while (m.find()) {
            total++;
            if (EN_WORDS.contains(m.group())) {
                english++;
            }
        }
        return total < MIN_WORDS ? 1.0 : (double) english / total;
    }

    public boolean looksEnglish(String text) {
        return englishRatio(text) >= THRESHOLD;
    }
}
