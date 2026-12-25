package com.applicationdesk.application.rag;

import java.util.List;

/** Decorator: retrieve {@code candidates} chunks with the inner retriever, rerank them, then cut to k within budget. */
public final class RerankingRetriever implements Retriever {

    private final Retriever inner;
    private final Reranker reranker;
    private final int candidates;

    public RerankingRetriever(Retriever inner, Reranker reranker, int candidates) {
        this.inner = inner;
        this.reranker = reranker;
        this.candidates = candidates;
    }

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        List<Chunk> pool = inner.retrieve(query, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED);
        if (pool.size() <= 1) {
            return RetrievalBudget.apply(pool, k, budget);
        }
        return RetrievalBudget.apply(reranker.rerank(query, pool), k, budget);
    }
}
