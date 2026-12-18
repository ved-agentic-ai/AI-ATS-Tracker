package com.applicationdesk.domain.cv;

import com.applicationdesk.domain.model.CoverLetter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds a {@link CoverLetter} from a model answer with safe defaults (port of {@code letterFrom}).
 * Input is the parsed answer as a generic map so the domain stays independent of any JSON library.
 */
public final class LetterFactory {

    public CoverLetter fromAnswer(Map<String, Object> answer, String today) {
        Objects.requireNonNull(answer, "answer");
        String company = str(answer.get("company"));
        String role = str(answer.get("role"));
        List<String> paragraphs = answer.get("paragraphs") instanceof List<?> l
                ? l.stream().filter(Objects::nonNull).map(String::valueOf).filter(p -> !p.isBlank()).toList()
                : List.of();
        return new CoverLetter(today,
                or(str(answer.get("toLabel")), "Hiring Team"),
                or(str(answer.get("toLine")), company),
                or(str(answer.get("re")), "Re: Application for " + or(role, "the role")),
                or(str(answer.get("salutation")), "Dear Hiring Team,"),
                paragraphs,
                or(str(answer.get("closing")), "Sincerely,"));
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String or(String s, String dflt) {
        return s == null || s.isEmpty() ? dflt : s;
    }
}
