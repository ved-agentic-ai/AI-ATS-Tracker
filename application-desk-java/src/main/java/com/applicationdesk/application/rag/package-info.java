/**
 * Retrieval-augmented generation (RAG): turning the candidate's own material into evidence for the model.
 *
 * <p>Pipeline (Phase 1, parity with the browser app; see {@code specs/RAG.md}):
 * <pre>
 *  ProjectNote / JobApplication ──► Chunker ──► Chunk[] ──► Retriever (BM25) ──► top-k within a char budget
 *                                                                   │
 *                         prompt ◄── KnowledgeBase.augment() ◄──────┘  ("kb.evidence" block)
 * </pre>
 * Phase 2 adds hybrid retrieval (BM25 + embeddings, reciprocal-rank fusion), cross-encoder / LLM reranking,
 * query rewriting and RAGAS-style evaluation behind the same {@link com.applicationdesk.application.rag.Retriever}
 * interface (Strategy pattern), so callers do not change.
 */
package com.applicationdesk.application.rag;
