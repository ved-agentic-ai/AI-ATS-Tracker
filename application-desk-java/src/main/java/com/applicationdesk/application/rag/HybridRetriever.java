package com.applicationdesk.application.rag;

import java.util.List;

/**
 * Hybrid retrieval: lexical (BM25: exact skills, names, acronyms) + dense (meaning, sub-words), fused with RRF.
 * Each retriever contributes its top {@code candidates}; the fused list is cut to k within the budget.
 */
public final class HybridRetriever implements Retriever {

    private final Retriever lexical;
    private final Retriever dense;
    private final int candidates;

    public HybridRetriever(Retriever lexical, Retriever dense, int candidates) {
        this.lexical = lexical;
        this.dense = dense;
        this.candidates = candidates;
    }

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        List<Chunk> a = lexical.retrieve(query, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED);
        List<Chunk> b = dense.retrieve(query, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED);
        return RetrievalBudget.apply(RankFusion.rrf(List.of(a, b)), k, budget);
    }
}
