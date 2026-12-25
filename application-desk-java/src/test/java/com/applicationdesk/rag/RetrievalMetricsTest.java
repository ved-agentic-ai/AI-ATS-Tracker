package com.applicationdesk.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.applicationdesk.application.evaluation.RetrievalMetrics;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Hand-computed examples for every metric, so the evaluation itself is trustworthy. */
class RetrievalMetricsTest {

    private final List<String> ranked = List.of("x", "a", "y", "b");
    private final Map<String, Integer> rel = Map.of("a", 2, "b", 1);

    @Test
    @DisplayName("hit rate, recall and precision at k")
    void basics() {
        assertEquals(0.0, RetrievalMetrics.hitRate(ranked, rel, 1), 1e-9);
        assertEquals(1.0, RetrievalMetrics.hitRate(ranked, rel, 2), 1e-9);
        assertEquals(0.5, RetrievalMetrics.recall(ranked, rel, 2), 1e-9);
        assertEquals(1.0, RetrievalMetrics.recall(ranked, rel, 4), 1e-9);
        assertEquals(0.5, RetrievalMetrics.precision(ranked, rel, 4), 1e-9);
    }

    @Test
    @DisplayName("MRR uses the first relevant rank")
    void mrr() {
        assertEquals(0.5, RetrievalMetrics.reciprocalRank(ranked, rel), 1e-9);
        assertEquals(0.0, RetrievalMetrics.reciprocalRank(List.of("x"), rel), 1e-9);
    }

    @Test
    @DisplayName("nDCG with graded relevance: DCG = 3/log2(3) + 1/log2(5); IDCG = 3/log2(2) + 1/log2(3)")
    void ndcg() {
        double dcg = 3 / (Math.log(3) / Math.log(2)) + 1 / (Math.log(5) / Math.log(2));
        double idcg = 3 / 1.0 + 1 / (Math.log(3) / Math.log(2));
        assertEquals(dcg / idcg, RetrievalMetrics.ndcg(ranked, rel, 4), 1e-9);
        assertEquals(1.0, RetrievalMetrics.ndcg(List.of("a", "b"), rel, 2), 1e-9);
    }

    @Test
    void dedupeKeepsFirstOccurrence() {
        assertEquals(List.of("a", "b"), RetrievalMetrics.dedupe(List.of("a", "b", "a")));
    }
}
