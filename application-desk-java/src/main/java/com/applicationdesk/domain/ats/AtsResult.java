package com.applicationdesk.domain.ats;

import java.util.List;

/**
 * Result of scoring a document against a posting (DOMAIN_RULES §1). All scores are 0..100.
 * {@code overallScore} is the CV score; {@code keywordScore} is the cover-letter score.
 */
public record AtsResult(int overallScore, int keywordScore, int hardSkillsScore, int softSkillsScore, int generalScore,
                        int formatScore, int marketScore, List<String> hardHit, List<String> hardMiss,
                        List<String> softHit, List<String> softMiss, List<String> generalHit, List<String> generalMiss,
                        List<Check> checks, List<String> tips) {

    public enum CheckStatus { PASS, WARNING, FAIL }

    public record Check(CheckStatus status, String label, String detail) {
    }

    /** Every keyword the document lacks, in the order the improve prompt lists them. */
    public List<String> allMissing() {
        var out = new java.util.ArrayList<String>(hardMiss);
        out.addAll(softMiss);
        out.addAll(generalMiss);
        return out;
    }
}
