package com.applicationdesk.application.evaluation;

import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.Retriever;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Runs every golden question through a retriever and reports retrieval metrics, overall and per question type. */
public final class RetrievalEvaluator {

    /** Generous budget: we measure ranking quality, not prompt packing. */
    static final int BUDGET = 1_000_000;
    /** Chunks fetched per question before collapsing to documents (several chunks can come from one document). */
    static final int CHUNKS = 30;

    public record QueryResult(String id, String type, String question, List<String> rankedRefs, double hit, double recall,
                              double precision, double reciprocalRank, double ndcg) {
    }

    public record Aggregate(double hitRate, double recall, double precision, double mrr, double ndcg, int n) {
    }

    public record Report(String strategy, int k, Aggregate overall, Map<String, Aggregate> byType, List<QueryResult> queries) {
    }

    public Report evaluate(String strategy, Retriever retriever, RagGoldenSet set, int k) {
        List<Chunk> corpus = set.corpus();
        List<QueryResult> results = new ArrayList<>();
        for (RagGoldenSet.Question q : set.questions()) {
            List<String> ranked = RetrievalMetrics.dedupe(retriever.retrieve(q.question(), corpus, CHUNKS, BUDGET).stream().map(Chunk::ref).toList());
            results.add(new QueryResult(q.id(), q.type(), q.question(), ranked.subList(0, Math.min(10, ranked.size())),
                    RetrievalMetrics.hitRate(ranked, q.relevant(), k), RetrievalMetrics.recall(ranked, q.relevant(), k),
                    RetrievalMetrics.precision(ranked, q.relevant(), k), RetrievalMetrics.reciprocalRank(ranked, q.relevant()),
                    RetrievalMetrics.ndcg(ranked, q.relevant(), k)));
        }
        Map<String, List<QueryResult>> groups = new LinkedHashMap<>();
        results.forEach(r -> groups.computeIfAbsent(r.type(), t -> new ArrayList<>()).add(r));
        Map<String, Aggregate> byType = new LinkedHashMap<>();
        groups.forEach((t, list) -> byType.put(t, aggregate(list)));
        return new Report(strategy, k, aggregate(results), byType, results);
    }

    static Aggregate aggregate(List<QueryResult> rs) {
        return new Aggregate(mean(rs, QueryResult::hit), mean(rs, QueryResult::recall), mean(rs, QueryResult::precision),
                mean(rs, QueryResult::reciprocalRank), mean(rs, QueryResult::ndcg), rs.size());
    }

    private static double mean(List<QueryResult> rs, ToDoubleFunction<QueryResult> f) {
        return rs.isEmpty() ? 0 : rs.stream().mapToDouble(f).average().orElse(0);
    }

    /** Markdown table, for logs, PR comments and the docs. */
    public static String table(List<Report> reports) {
        StringBuilder sb = new StringBuilder("| Strategy | Hit@k | Recall@k | Precision@k | MRR | nDCG@k |\n|---|---|---|---|---|---|\n");
        for (Report r : reports) {
            Aggregate a = r.overall();
            sb.append(String.format(java.util.Locale.ROOT, "| %s (k=%d) | %.2f | %.2f | %.2f | %.2f | %.2f |%n", r.strategy(), r.k(), a.hitRate(), a.recall(),
                    a.precision(), a.mrr(), a.ndcg()));
        }
        return sb.toString();
    }
}
