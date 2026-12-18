package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Semantic retrieval: rank chunks by cosine similarity between the query vector and each chunk vector
 * (title + text, the same "contextual header" form BM25 indexes). Chunks below {@code minSimilarity} are dropped
 * so an unrelated query returns nothing instead of noise.
 */
public final class DenseRetriever implements Retriever {

    private final CachedEmbedder embedder;
    private final double minSimilarity;

    public DenseRetriever(CachedEmbedder embedder, double minSimilarity) {
        this.embedder = embedder;
        this.minSimilarity = minSimilarity;
    }

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        if (corpus == null || corpus.isEmpty() || query == null || query.isBlank()) {
            return List.of();
        }
        float[] q = embedder.embed(query);
        List<float[]> vectors = embedder.embed(corpus.stream().map(c -> c.title() + " " + c.text()).toList());
        record Scored(Chunk chunk, double score) {
        }
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < corpus.size(); i++) {
            double s = CachedEmbedder.cosine(q, vectors.get(i));
            if (s >= minSimilarity) {
                scored.add(new Scored(corpus.get(i), s));
            }
        }
        scored.sort(Comparator.comparingDouble(Scored::score).reversed());
        return RetrievalBudget.apply(scored.stream().map(Scored::chunk).toList(), k, budget);
    }
}
