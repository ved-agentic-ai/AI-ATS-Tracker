package com.applicationdesk.application.evaluation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Standard information-retrieval metrics over a ranked list of document refs (duplicates removed, first occurrence
 * kept) and graded relevance judgements. All return values are in [0, 1].
 *
 * <pre>
 *   HitRate@k   = 1 if any relevant doc is in the top k
 *   Recall@k    = |relevant ∩ top k| / |relevant|
 *   Precision@k = |relevant ∩ top k| / k
 *   MRR         = 1 / rank of the first relevant doc (0 if none)
 *   nDCG@k      = DCG@k / IDCG@k,   DCG = Σ_i (2^grade_i − 1) / log2(i + 1)
 * </pre>
 */
public final class RetrievalMetrics {
    private RetrievalMetrics() {
    }

    public static List<String> dedupe(List<String> refs) {
        return new ArrayList<>(new LinkedHashSet<>(refs));
    }

    public static double hitRate(List<String> ranked, Map<String, Integer> rel, int k) {
        return top(ranked, k).stream().anyMatch(rel::containsKey) ? 1 : 0;
    }

    public static double recall(List<String> ranked, Map<String, Integer> rel, int k) {
        if (rel.isEmpty()) {
            return 1;
        }
        return top(ranked, k).stream().filter(rel::containsKey).count() / (double) rel.size();
    }

    public static double precision(List<String> ranked, Map<String, Integer> rel, int k) {
        return top(ranked, k).stream().filter(rel::containsKey).count() / (double) k;
    }

    public static double reciprocalRank(List<String> ranked, Map<String, Integer> rel) {
        for (int i = 0; i < ranked.size(); i++) {
            if (rel.containsKey(ranked.get(i))) {
                return 1.0 / (i + 1);
            }
        }
        return 0;
    }

    public static double ndcg(List<String> ranked, Map<String, Integer> rel, int k) {
        double dcg = 0;
        List<String> t = top(ranked, k);
        for (int i = 0; i < t.size(); i++) {
            dcg += gain(rel.getOrDefault(t.get(i), 0)) / log2(i + 2);
        }
        List<Integer> ideal = rel.values().stream().sorted((a, b) -> b - a).limit(k).toList();
        double idcg = 0;
        for (int i = 0; i < ideal.size(); i++) {
            idcg += gain(ideal.get(i)) / log2(i + 2);
        }
        return idcg == 0 ? 0 : dcg / idcg;
    }

    private static double gain(int grade) {
        return Math.pow(2, grade) - 1;
    }

    private static double log2(double x) {
        return Math.log(x) / Math.log(2);
    }

    private static List<String> top(List<String> ranked, int k) {
        return ranked.subList(0, Math.min(k, ranked.size()));
    }
}
