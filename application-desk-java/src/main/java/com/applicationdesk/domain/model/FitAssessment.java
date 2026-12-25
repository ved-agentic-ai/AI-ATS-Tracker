package com.applicationdesk.domain.model;

import java.util.List;

/**
 * Requirement-by-requirement fit of the candidate for a posting (F-FIT-01), after normalisation
 * ({@link com.applicationdesk.domain.fit.FitNormalizer}).
 */
public record FitAssessment(Verdict verdict, int score, String summary, List<Requirement> requirements,
                            List<FitPoint> fits, List<Gap> gaps, List<String> questions, List<String> dealbreakers) {

    public FitAssessment {
        verdict = verdict == null ? Verdict.PARTIAL : verdict;
        score = Math.max(0, Math.min(100, score));
        summary = Lists.text(summary);
        requirements = Lists.copy(requirements);
        fits = Lists.copy(fits);
        gaps = Lists.copy(gaps);
        questions = Lists.copy(questions);
        dealbreakers = Lists.copy(dealbreakers);
    }

    public enum Verdict {
        STRONG, GOOD, PARTIAL, WEAK;

        public String wire() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum RequirementType { MUST, NICE }

    public enum RequirementStatus { MET, PARTIAL, MISSING }

    public record Requirement(String requirement, RequirementType type, RequirementStatus status, String evidence) {
        public Requirement {
            requirement = Lists.text(requirement);
            type = type == null ? RequirementType.MUST : type;
            status = status == null ? RequirementStatus.PARTIAL : status;
            evidence = Lists.text(evidence);
        }
    }

    public record FitPoint(String point, String evidence) {
        public FitPoint {
            point = Lists.text(point);
            evidence = Lists.text(evidence);
        }
    }

    /** A gap, with the candidate's own answer (kept when the fit check is re-run, F-FIT-02). */
    public record Gap(String point, String severity, String suggestion, String answer) {
        public Gap {
            point = Lists.text(point);
            severity = severity == null || severity.isBlank() ? "medium" : severity;
            suggestion = Lists.text(suggestion);
            answer = Lists.text(answer);
        }

        public Gap withAnswer(String a) {
            return new Gap(point, severity, suggestion, a);
        }
    }

    /** Copy with one gap answer replaced; out-of-range indexes are rejected loudly. */
    public FitAssessment withGapAnswer(int index, String answer) {
        if (index < 0 || index >= gaps.size()) {
            throw new IllegalArgumentException("No gap at index " + index);
        }
        var copy = new java.util.ArrayList<>(gaps);
        copy.set(index, copy.get(index).withAnswer(answer));
        return new FitAssessment(verdict, score, summary, requirements, fits, copy, questions, dealbreakers);
    }
}
