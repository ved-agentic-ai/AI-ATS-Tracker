package com.applicationdesk.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.domain.cv.TruthChecker;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.Experience;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TruthCheckerTest {

    @Test
    @DisplayName("flags bold terms and numbers the master CV and notes don't contain")
    void flagsUnsupported() {
        Cv master = Cv.empty().withSummary("Java and **Kafka**, **40%** faster.");
        Cv tailored = Cv.empty().withSummary("Java and **Kafka**, **40%** faster.")
                .withExperience(List.of(new Experience("", "", "", "", "", List.of("**Kubernetes:** cut costs by **25%**"))));
        List<String> flags = new TruthChecker().unsupportedClaims(tailored, master, "Notes: Kubernetes on OpenShift");
        assertTrue(flags.contains("25%"), flags.toString());
        assertFalse(flags.contains("Kafka"));
        assertFalse(flags.contains("Kubernetes"), "supported by the notes");
        assertFalse(flags.contains("40%"));
    }
}
