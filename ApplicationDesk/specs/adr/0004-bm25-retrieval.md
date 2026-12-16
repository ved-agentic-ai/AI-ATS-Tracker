# ADR-0004: BM25 keyword retrieval instead of embeddings

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

Prompts need the most relevant project notes and history. Embeddings would need an embedding API (not available through the Claude capability) or a large in-browser model.

## Decision

Chunk project notes and applications by structure and rank with BM25 (k1 1.2, b 0.75) in the browser, under a character budget per prompt.

## Consequences

- + Zero cost, instant, deterministic, testable (recall@k in evals).
- + Works the same in both modes and offline.
- − Misses synonyms ("stream processing" vs "Kafka"); mitigated because CVs and postings share technical vocabulary.

## Later

Hybrid retrieval (BM25 + embeddings) when an embedding endpoint is configured; compare recall@k in `evals/`.
