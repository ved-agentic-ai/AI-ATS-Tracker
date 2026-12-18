package com.applicationdesk.application.rag;

import java.util.List;

/** Second-stage ranking of a small candidate set with a more expensive, more precise relevance model. */
public interface Reranker {
    /** @return the same chunks, best first (may drop chunks judged irrelevant) */
    List<Chunk> rerank(String query, List<Chunk> candidates);

    String name();
}
