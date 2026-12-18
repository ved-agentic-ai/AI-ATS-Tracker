package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.List;

/**
 * Maximal Marginal Relevance (Carbonell and Goldstein, 1998) as a decorator: from the inner retriever's candidates,
 * repeatedly pick the chunk maximising {@code λ·rel(c) − (1−λ)·max_{s∈selected} sim(c, s)}, so five chunks of the
 * same project do not crowd out other evidence. Relevance is the candidate's rank turned into a score in (0, 1];
 * similarity is the embedding cosine.
 */
public final class MmrRetriever implements Retriever {

    private final Retriever inner;
    private final CachedEmbedder embedder;
    private final double lambda;
    private final int candidates;

    public MmrRetriever(Retriever inner, CachedEmbedder embedder, double lambda, int candidates) {
        if (lambda < 0 || lambda > 1) {
            throw new IllegalArgumentException("lambda must be within 0..1");
        }
        this.inner = inner;
        this.embedder = embedder;
        this.lambda = lambda;
        this.candidates = candidates;
    }

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        List<Chunk> pool = new ArrayList<>(inner.retrieve(query, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED));
        if (pool.size() <= 2) {
            return RetrievalBudget.apply(pool, k, budget);
        }
        List<float[]> vec = new ArrayList<>(embedder.embed(pool.stream().map(c -> c.title() + " " + c.text()).toList()));
        int n = pool.size();
        double[] relevance = new double[n];
        for (int i = 0; i < n; i++) {
            relevance[i] = 1.0 - (double) i / n; // rank-based relevance keeps the inner ranking's judgement
        }
        List<Chunk> ordered = new ArrayList<>();
        List<float[]> chosen = new ArrayList<>();
        boolean[] used = new boolean[n];
        while (ordered.size() < n) {
            int best = -1;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < n; i++) {
                if (used[i]) {
                    continue;
                }
                double redundancy = 0;
                for (float[] s : chosen) {
                    redundancy = Math.max(redundancy, CachedEmbedder.cosine(vec.get(i), s));
                }
                double score = lambda * relevance[i] - (1 - lambda) * redundancy;
                if (score > bestScore) {
                    bestScore = score;
                    best = i;
                }
            }
            used[best] = true;
            ordered.add(pool.get(best));
            chosen.add(vec.get(best));
        }
        return RetrievalBudget.apply(ordered, k, budget);
    }
}
