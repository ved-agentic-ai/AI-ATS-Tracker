package com.applicationdesk.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.applicationdesk.domain.cv.CvMerger;
import com.applicationdesk.domain.cv.TailoringChanges;
import com.applicationdesk.domain.cv.TailoringChanges.IndexedBullets;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.Experience;
import com.applicationdesk.domain.model.ProjectEntry;
import com.applicationdesk.domain.model.SkillGroup;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Truth guardrail layer 2 (ADR-0007): the model can only change what DOMAIN_RULES §2 allows. */
class CvMergerTest {

    private final CvMerger merger = new CvMerger();
    private final Cv master = new Cv("A", "Dev", List.of(), "old",
            List.of(new Experience("Dev", "X", "2020", "Oslo", "", List.of("a", "b"))), null,
            List.of(new ProjectEntry("P1", "", "", List.of("p")), new ProjectEntry("P2", "", "", List.of("q"))),
            List.of(new SkillGroup("Programming", "Java"), new SkillGroup("Cloud", "AWS")), List.of(), List.of(), List.of());

    @Test
    @DisplayName("rewrites only title, summary, bullets and order; employer, role and dates stay")
    void allowedChanges() {
        Cv out = merger.merge(master, new TailoringChanges("Lead Dev", "new", List.of(new IndexedBullets(0, List.of("x", " ", "y"))),
                List.of(), List.of(1, 0), List.of("Cloud")));
        assertEquals("Lead Dev", out.title());
        assertEquals("new", out.summary());
        assertEquals(List.of("x", "y"), out.experience().get(0).bullets());
        assertEquals("X", out.experience().get(0).company());
        assertEquals("2020", out.experience().get(0).dates());
        assertEquals(List.of("P2", "P1"), out.projects().stream().map(ProjectEntry::name).toList());
        assertEquals("Cloud", out.skills().get(0).category());
    }

    @Test
    @DisplayName("invented entries (out-of-range indexes) and duplicates are ignored")
    void ignoresInventions() {
        Cv out = merger.merge(master, new TailoringChanges(null, "  ", List.of(new IndexedBullets(7, List.of("ghost"))),
                List.of(new IndexedBullets(-1, List.of("ghost"))), List.of(9, 0, 0), null));
        assertEquals(1, out.experience().size());
        assertEquals(List.of("a", "b"), out.experience().get(0).bullets());
        assertEquals("old", out.summary());
        assertEquals(List.of("P1", "P2"), out.projects().stream().map(ProjectEntry::name).toList());
    }

    @Test
    @DisplayName("no answer means no change")
    void nullChanges() {
        assertSame(master, merger.merge(master, null));
    }
}
