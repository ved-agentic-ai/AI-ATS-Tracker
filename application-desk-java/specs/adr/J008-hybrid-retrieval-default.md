# ADR-J008: Hybrid retrieval with local hashing embeddings as the default

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

The offline benchmark showed BM25 failing Nordic-language questions (recall@3 0.25): whole-word matching cannot see that *Kafkasta* is Kafka. Neural embeddings would fix more (true synonyms) but need a paid or self-hosted model, and the Claude account mode has no embedding endpoint.

## Decision

Default to hybrid retrieval (BM25 + dense, fused with RRF) using a local feature-hashing embedding model with character trigrams; allow an OpenAI-compatible embedding model (OpenAI, Ollama, Gemini, Bedrock gateway) by configuration. Keep similarity in memory with a content-hash cache; per-user corpora are hundreds of chunks. Use pgvector only when corpora become cross-user or very large.

## Consequences

- Nordic recall@3 0.25 → 0.88, overall recall 0.80 → 0.93, MRR 0.83 → 0.95, with zero cost and deterministic tests.
- The Java service may cite different evidence than the browser app (still BM25); `RAG_MODE=bm25` restores parity, and the prompt parity tests pin BM25.
- Hashing embeddings are not semantic; the docs and the evaluation report name the embedding model so runs are only compared like for like.
