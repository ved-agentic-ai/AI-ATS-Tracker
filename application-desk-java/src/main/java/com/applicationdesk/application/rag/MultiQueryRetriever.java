package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-query retrieval: search the original query and its rewrites, fuse the rankings with RRF. Helps short or
 * ambiguous queries (a gap like "people management") and recruiter phrasing that differs from the candidate's notes.
 */
public final class MultiQueryRetriever implements Retriever {

    private final Retriever inner;
    private final QueryRewriter rewriter;
    private final int candidates;

    public MultiQueryRetriever(Retriever inner, QueryRewriter rewriter, int candidates) {
        this.inner = inner;
        this.rewriter = rewriter;
        this.candidates = candidates;
    }

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        List<List<Chunk>> rankings = new ArrayList<>();
        rankings.add(inner.retrieve(query, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED));
        for (String q : rewriter.rewrite(query)) {
            if (q != null && !q.isBlank()) {
                rankings.add(inner.retrieve(q, corpus, Math.max(k, candidates), RetrievalBudget.UNLIMITED));
            }
        }
        return RetrievalBudget.apply(RankFusion.rrf(rankings), k, budget);
    }
}
