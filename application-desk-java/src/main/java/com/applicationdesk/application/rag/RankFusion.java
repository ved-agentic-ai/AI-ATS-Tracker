package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reciprocal Rank Fusion (Cormack et al., 2009): {@code score(d) = Σ_lists 1 / (K + rank(d))}, ranks from 1.
 * Combines rankings from different retrievers without calibrating their scores (BM25 scores and cosines are on
 * different scales). K = 60 is the standard constant: it damps the influence of top ranks of a single list.
 */
public final class RankFusion {
    public static final int K = 60;

    private RankFusion() {
    }

    public static List<Chunk> rrf(List<List<Chunk>> rankings) {
        Map<Chunk, Double> score = new LinkedHashMap<>();
        for (List<Chunk> list : rankings) {
            for (int r = 0; r < list.size(); r++) {
                score.merge(list.get(r), 1.0 / (K + r + 1), Double::sum);
            }
        }
        List<Map.Entry<Chunk, Double>> entries = new ArrayList<>(score.entrySet());
        entries.sort(Map.Entry.<Chunk, Double>comparingByValue(Comparator.reverseOrder())); // stable for ties
        return entries.stream().map(Map.Entry::getKey).toList();
    }
}
