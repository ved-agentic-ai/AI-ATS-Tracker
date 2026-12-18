package com.applicationdesk.domain.fit;

import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.FitAssessment.FitPoint;
import com.applicationdesk.domain.model.FitAssessment.Gap;
import com.applicationdesk.domain.model.FitAssessment.Requirement;
import com.applicationdesk.domain.model.FitAssessment.RequirementStatus;
import com.applicationdesk.domain.model.FitAssessment.RequirementType;
import com.applicationdesk.domain.model.FitAssessment.Verdict;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Turns a model's fit answer into a valid {@link FitAssessment} (DOMAIN_RULES §6, port of {@code normFit}).
 * Defensive by design: model output is untrusted input. Scores are clamped and rounded, unknown enum values
 * fall back to safe defaults, and strings are accepted where objects were expected ({@code "Java"} → point "Java").
 */
public final class FitNormalizer {

    public FitAssessment normalize(Map<String, Object> r) {
        if (r == null) {
            throw new IllegalArgumentException("Fit answer is empty");
        }
        int score = (int) Math.max(0, Math.min(100, Math.round(number(r.get("score")))));
        return new FitAssessment(verdict(r.get("verdict")), score, str(r.get("summary")),
                list(r.get("requirements"), x -> new Requirement(field(x, "requirement"),
                        "nice".equals(field(x, "type")) ? RequirementType.NICE : RequirementType.MUST,
                        status(field(x, "status")), x instanceof Map<?, ?> ? str(((Map<?, ?>) x).get("evidence")) : "")),
                list(r.get("fits"), x -> new FitPoint(field(x, "point"), x instanceof Map<?, ?> ? str(((Map<?, ?>) x).get("evidence")) : "")),
                list(r.get("gaps"), x -> x instanceof Map<?, ?> m
                        ? new Gap(field(x, "point"), str(m.get("severity")), str(m.get("suggestion")), "")
                        : new Gap(String.valueOf(x), null, "", "")),
                list(r.get("questions"), String::valueOf),
                list(r.get("dealbreakers"), String::valueOf));
    }

    private static Verdict verdict(Object v) {
        try {
            return v == null ? Verdict.PARTIAL : Verdict.valueOf(String.valueOf(v).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Verdict.PARTIAL;
        }
    }

    private static RequirementStatus status(String s) {
        return switch (s) {
            case "met" -> RequirementStatus.MET;
            case "missing" -> RequirementStatus.MISSING;
            default -> RequirementStatus.PARTIAL;
        };
    }

    /** {@code x.key} when x is an object, else x itself as text (models sometimes return bare strings). */
    private static String field(Object x, String key) {
        if (x instanceof Map<?, ?> m) {
            Object v = m.get(key);
            return v == null ? "" : String.valueOf(v);
        }
        return x == null ? "" : String.valueOf(x);
    }

    private static <T> List<T> list(Object v, Function<Object, T> f) {
        return v instanceof List<?> l ? l.stream().map(f).toList() : List.of();
    }

    private static double number(Object o) {
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return o == null ? 0 : Double.parseDouble(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
