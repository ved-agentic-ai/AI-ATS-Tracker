package com.applicationdesk.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.applicationdesk.domain.fit.FitNormalizer;
import com.applicationdesk.domain.model.FitAssessment;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Model output is untrusted input: the normaliser must never let a bad answer break the app. */
class FitNormalizerTest {

    private final FitNormalizer n = new FitNormalizer();

    @Test
    @DisplayName("clamps the score, defaults unknown enums and accepts bare strings")
    void defensive() {
        FitAssessment f = n.normalize(Map.of("verdict", "excellent", "score", 140.6, "fits", List.of("Java"),
                "gaps", List.of(Map.of("point", "Norwegian")), "requirements", List.of(Map.of("requirement", "Java", "type", "maybe", "status", "??"))));
        assertEquals(FitAssessment.Verdict.PARTIAL, f.verdict());
        assertEquals(100, f.score());
        assertEquals("Java", f.fits().get(0).point());
        assertEquals("medium", f.gaps().get(0).severity());
        assertEquals(FitAssessment.RequirementType.MUST, f.requirements().get(0).type());
        assertEquals(FitAssessment.RequirementStatus.PARTIAL, f.requirements().get(0).status());
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> n.normalize(null));
    }
}
