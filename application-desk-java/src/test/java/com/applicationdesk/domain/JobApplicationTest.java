package com.applicationdesk.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.ScoreEntry;
import com.applicationdesk.support.PromptFixture;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Invariants of the aggregate root. */
class JobApplicationTest {

    @Test
    @DisplayName("re-running the fit check keeps the candidate's answers for the same gaps (F-FIT-02)")
    void keepsGapAnswers() {
        JobApplication j = PromptFixture.job();
        j.assessFit(new FitAssessment(FitAssessment.Verdict.GOOD, 80, "", List.of(), List.of(),
                List.of(new FitAssessment.Gap("People management", "high", "", ""), new FitAssessment.Gap("Go", "low", "", "")),
                List.of(), List.of()), Instant.now());
        assertEquals("I mentor two juniors.", j.fit().gaps().get(0).answer());
        assertEquals("", j.fit().gaps().get(1).answer());
    }

    @Test
    @DisplayName("undo restores the version before the last AI revision, once")
    void undo() {
        JobApplication j = PromptFixture.job();
        Cv before = j.cv();
        j.applyAiRevision(DocumentKind.CV, before.withSummary("changed"), null, Instant.now());
        assertEquals("changed", j.cv().summary());
        assertTrue(j.undo(DocumentKind.CV, Instant.now()));
        assertEquals(before, j.cv());
        assertFalse(j.undo(DocumentKind.CV, Instant.now()));
    }

    @Test
    @DisplayName("the score log is capped at 30 entries")
    void scoreLogCap() {
        JobApplication j = PromptFixture.job();
        for (int i = 0; i < 40; i++) {
            j.recordScore(new ScoreEntry(DocumentKind.CV, i, i + 1, "x", Instant.now()), Instant.now());
        }
        assertEquals(30, j.scoreLog().size());
        assertEquals(10, j.scoreLog().get(0).before());
    }

    @Test
    @DisplayName("an application needs a posting")
    void requiresPosting() {
        assertThrows(IllegalArgumentException.class, () -> JobApplication.builder().id("j").ownerId("u").createdAt(Instant.now()).posting(" ").build());
    }

    @Test
    @DisplayName("foreign postings are scored on the English translation (F-LANG-01)")
    void scoringText() {
        JobApplication j = PromptFixture.job();
        j.setTranslation("Swedish", "English text", Instant.now());
        assertEquals("English text", j.postingForScoring());
        j.setTranslation("English", "", Instant.now());
        assertEquals(PromptFixture.POSTING, j.postingForScoring());
    }
}
