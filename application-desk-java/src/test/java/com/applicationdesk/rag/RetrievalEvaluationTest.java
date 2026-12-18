package com.applicationdesk.rag;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.adapter.out.embedding.HashingEmbeddingModel;
import com.applicationdesk.adapter.out.embedding.InMemoryEmbeddingCache;
import com.applicationdesk.application.evaluation.RagGoldenSet;
import com.applicationdesk.application.evaluation.RetrievalEvaluator;
import com.applicationdesk.application.evaluation.RetrievalEvaluator.Report;
import com.applicationdesk.application.rag.CachedEmbedder;
import com.applicationdesk.application.rag.RetrievalSettings;
import com.applicationdesk.application.rag.RetrieverFactory;
import com.applicationdesk.support.TestResources;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Offline retrieval benchmark on the labelled golden set (20 questions: exact, morphology, Nordic, history,
 * multi-document, paraphrase). Compares pipelines and gates the default one, so a change that makes retrieval
 * worse fails the build. Results are printed as a Markdown table (copied into specs/RAG.md).
 */
class RetrievalEvaluationTest {

    static final int K = 3;

    static Map<String, Report> runAll() throws Exception {
        RagGoldenSet set;
        try (var in = RetrievalEvaluationTest.class.getClassLoader().getResourceAsStream("evaluation/rag-golden.json")) {
            set = RagGoldenSet.load(in, TestResources.MAPPER);
        }
        var factory = new RetrieverFactory(new CachedEmbedder(new HashingEmbeddingModel(), new InMemoryEmbeddingCache(10_000)), null, null);
        Map<String, RetrievalSettings> pipelines = new LinkedHashMap<>();
        pipelines.put("bm25", RetrievalSettings.parse("bm25", "none", 1, false, 30, 0.05));
        pipelines.put("dense (hashing)", RetrievalSettings.parse("dense", "none", 1, false, 30, 0.05));
        pipelines.put("hybrid", RetrievalSettings.parse("hybrid", "none", 1, false, 30, 0.05));
        pipelines.put("hybrid + lexical rerank", RetrievalSettings.parse("hybrid", "lexical", 1, false, 30, 0.05));
        pipelines.put("hybrid + mmr(0.7)", RetrievalSettings.parse("hybrid", "none", 0.7, false, 30, 0.05));
        Map<String, Report> out = new LinkedHashMap<>();
        RetrievalEvaluator ev = new RetrievalEvaluator();
        pipelines.forEach((name, s) -> out.put(name, ev.evaluate(name, factory.build(s), set, K)));
        return out;
    }

    @Test
    @DisplayName("hybrid retrieval beats BM25 on the golden set and meets the quality gates")
    void benchmark() throws Exception {
        Map<String, Report> r = runAll();
        System.out.println(RetrievalEvaluator.table(new ArrayList<>(r.values())));
        r.get("hybrid").byType().forEach((t, a) -> System.out.printf("  hybrid %-11s recall@%d %.2f  mrr %.2f%n", t, K, a.recall(), a.mrr()));
        r.get("bm25").byType().forEach((t, a) -> System.out.printf("  bm25   %-11s recall@%d %.2f  mrr %.2f%n", t, K, a.recall(), a.mrr()));
        var bm25 = r.get("bm25").overall();
        var hybrid = r.get("hybrid").overall();
        assertTrue(hybrid.recall() >= bm25.recall(), "hybrid recall must not be worse than BM25");
        assertTrue(hybrid.mrr() >= bm25.mrr(), "hybrid MRR must not be worse than BM25");
        assertTrue(hybrid.recall() >= 0.85, "gate: hybrid recall@3 >= 0.85, was " + hybrid.recall());
        assertTrue(hybrid.mrr() >= 0.80, "gate: hybrid MRR >= 0.80, was " + hybrid.mrr());
    }

    /** Questions each pipeline still misses, for error analysis. */
    @Test
    void misses() throws Exception {
        for (Report rep : runAll().values()) {
            List<String> missed = rep.queries().stream().filter(q -> q.hit() == 0).map(q -> q.id() + " " + q.rankedRefs()).toList();
            System.out.println("  " + rep.strategy() + " misses@" + K + ": " + missed);
        }
    }
}
