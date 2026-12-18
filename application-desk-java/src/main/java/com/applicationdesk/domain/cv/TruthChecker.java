package com.applicationdesk.domain.cv;

import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.text.CvTextRenderer;
import com.applicationdesk.domain.text.Markdown;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Truth check (F-ATS-04, DOMAIN_RULES §5): lists bold terms and numbers in a tailored CV that appear neither in
 * the master CV nor in the candidate's project notes. A review hint shown before sending, not a block:
 * it is lexical, so true synonyms can be flagged and a reworded claim can slip through (ADR-0007).
 */
public final class TruthChecker {

    private static final Pattern BOLD = Pattern.compile("\\*\\*([^*]{2,60})\\*\\*");
    private static final Pattern NUMBER = Pattern.compile("\\b\\d[\\d,.]*\\s?(%|percent|x)?");
    private static final Pattern WS = Pattern.compile("\\s+");
    private static final int MAX_FLAGS = 12;

    /**
     * @param tailored  the CV about to be sent
     * @param master    the candidate's master CV (evidence)
     * @param notesText all knowledge-base text (evidence), may be empty
     * @return up to 12 unsupported terms, in order of appearance
     */
    public List<String> unsupportedClaims(Cv tailored, Cv master, String notesText) {
        String evidence = norm(CvTextRenderer.cvToText(master) + "\n" + (notesText == null ? "" : notesText));
        List<String> parts = new ArrayList<>();
        parts.add(tailored.summary());
        tailored.experience().forEach(e -> parts.addAll(e.bullets()));
        tailored.projects().forEach(p -> parts.addAll(p.bullets()));
        String doc = String.join("\n", parts);

        Set<String> found = new LinkedHashSet<>();
        Matcher b = BOLD.matcher(doc);
        while (b.find()) {
            String term = b.group(1).replaceAll("[:.]$", "").trim();
            if (!term.isEmpty() && !evidence.contains(norm(term))) {
                found.add(term);
            }
        }
        Matcher n = NUMBER.matcher(Markdown.strip(doc));
        while (n.find()) {
            String num = n.group().trim();
            if (num.length() > 1 && num.chars().anyMatch(Character::isDigit) && !evidence.contains(norm(num))) {
                found.add(num);
            }
        }
        return found.stream().limit(MAX_FLAGS).toList();
    }

    private static String norm(String s) {
        return WS.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ");
    }
}
