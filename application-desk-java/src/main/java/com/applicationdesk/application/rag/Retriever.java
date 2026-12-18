package com.applicationdesk.application.rag;

import java.util.List;

/**
 * Strategy interface for retrieval. Phase 1: {@link Bm25Retriever}. Phase 2 adds hybrid (BM25 + vector, RRF)
 * and reranking decorators without changing any caller (Open/Closed, Liskov).
 */
public interface Retriever {

    /**
     * @param query  free-text query (posting, question, gap...)
     * @param corpus chunks to search
     * @param k      maximum number of chunks
     * @param budget maximum characters (title + text) of all returned chunks; the best chunk is always kept
     * @return best chunks first; empty when nothing overlaps the query
     */
    List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget);
}
