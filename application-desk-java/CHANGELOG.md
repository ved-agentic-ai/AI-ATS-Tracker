# Changelog: Application Desk service (Java)

## [2.2.0] - 2026-12-18 (Phase 2: advanced RAG and evaluation)

### Added
- `EmbeddingModel` port: offline `HashingEmbeddingModel` (char-trigram aware) and `OpenAiCompatibleEmbeddingModel`; content-hash embedding cache (memory, and `chunk_embedding` table for remote models, Flyway V2).
- Retrieval pipeline from configuration (`app.rag.*`, `RetrieverFactory`): BM25, dense, hybrid with Reciprocal Rank Fusion; decorators for reranking (lexical or LLM, prompt `rag.rerank`), multi-query rewriting (prompt `rag.multi-query`) and MMR diversity. Default: hybrid.
- Citations: chat answers return the titles of the evidence they were grounded on (`sources`).
- RAG evaluation: labelled golden set (20 questions, six types), retrieval metrics (hit rate, recall, precision, MRR, nDCG) with build gates, RAGAS metrics (faithfulness, answer relevancy, context precision, context recall) with versioned judge prompts, `/api/evaluation/retrieval` and `/api/evaluation/rag`.
- Six shared prompt templates and JSON contracts (also compiled into the browser app, unused there).

### Changed
- Default retrieval is hybrid instead of BM25 (Nordic-language recall@3 0.25 → 0.88 on the golden set). `RAG_MODE=bm25` restores Phase 1 behaviour.

## [2.1.0] - 2026-12-18 (Phase 1)

### Added
- Spring Boot 3.4 / Java 21 service with hexagonal architecture (domain, application, adapters, composition root).
- Domain rules ported from the browser app: ATS engine, CV merge, truth check, letter defaults, fit normalisation, language detection.
- Prompt registry on the shared `ApplicationDesk/prompts` templates; output contracts from the shared JSON Schemas.
- `AiGateway` facade: parsing, contract checks, tracing (DB + Micrometer) of every model call.
- RAG: structure-aware chunking of project notes and application history, BM25 retrieval with character budgets.
- Use cases and REST API: generate, edit, score, improve (before → after), undo, fit check, gap answers, recruiter replies, application chat, history chat, knowledge base, profile, CV import, TXT export.
- Model adapters: Anthropic, OpenAI-compatible (OpenAI, Gemini, OpenRouter, Ollama…), local **Claude Code** login (asked first), offline demo; retries with backoff.
- JPA + Flyway (H2 locally, PostgreSQL/RDS), optimistic locking, problem-detail errors, health probes, Prometheus metrics, OpenAPI/Swagger UI, console page.
- Tests: parity with the JS app (ATS, chunks, BM25, all prompts byte-identical), domain and use-case tests, Claude Code adapter, Anthropic wire contract, ArchUnit rules, end-to-end API flow.
- Specs: Java architecture with diagrams, RAG design and evaluation (RAGAS), API, roadmap, seven ADRs. Dockerfile and compose.
