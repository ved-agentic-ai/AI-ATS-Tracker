# Changelog: Application Desk service (Java)

## [2.3.0] - 2026-12-18 (Phase 3: product UI and cloud)

### Added
- The full browser app is served at `/` (built `ApplicationDesk/index.html` copied by Maven). A `<meta name="appdesk-server">` tag switches on `service-bridge.js`, which provides the app's storage, identity and model capabilities from the service: `/api/documents` (Flyway V3 `user_document`), `/api/me`, `/api/ai/complete`. First visit asks before connecting the local Claude Code login. The developer console moved to `/console.html`.
- Exports without third-party libraries: PDF 1.4 writer with standard Helvetica (metrics from jsPDF) rendering the Application Desk design line by line like `desk-pdf.js`; DOCX and ODT as zipped XML; TXT identical to the browser export. `?format=pdf|docx|odt|txt` on application and profile exports.
- Security modes: `local` (default, no sign-in) and `cognito` (OIDC login with session + CSRF cookie for the SPA, Bearer JWT for API clients, `sub` as owner id). Security context propagated to fan-out threads.
- `deploy/aws` Terraform: VPC (2 AZ, private tasks and DB), ALB (TLS 1.2+, HTTP→HTTPS) with AWS WAF (managed rules + rate limit), ECS Fargate (secrets from Secrets Manager, circuit-breaker rollback, CPU autoscaling), RDS PostgreSQL 16 (encrypted, Multi-AZ, RDS-managed password, TLS only), Cognito user pool + hosted UI, ECR (immutable tags, scan on push), CloudWatch logs and alarms (5xx, unhealthy tasks, p95 latency, DB CPU/storage, AI failures) to SNS, GitHub OIDC deploy role.
- GitHub Actions `deploy.yml` (tests → image to ECR → terraform plan/apply → wait for ECS → smoke test) and a Terraform validate job in CI.
- Tests: export golden and document checks, browser-bridge services, API flow for `/`, documents, `/me` and the relay; browser e2e for the bridge (asks before connecting, saves through the service, calls the model through the service).

- Storage is always visible and switchable (F-STORE-02): header chip on every screen (amber when data would be lost); Settings → Storage chooses a permanent H2 file in `~/.application-desk` (new default) or temporary memory; `/api/storage`; the service restarts itself to apply the choice. Tests are pinned to an in-memory database.

- PDF exports print every character: when text needs it, `PdfDocument` embeds Liberation Sans as CID TrueType (Identity-H, ToUnicode) via `TrueTypeFont` / `UnicodeFonts`; fonts come from `ApplicationDesk/fonts` (classpath `fonts/`, also served at `/fonts/` for the browser app).

### Fixed
- Claude Code was not detected on Windows: Java's ProcessBuilder only finds `.exe` on PATH, but npm installs `claude.cmd` and the native installer uses `%USERPROFILE%\.local\bin`. `ClaudeCodeLocator` now searches like a terminal (PATH + PATHEXT + usual install folders) and starts `.cmd` through `cmd.exe /c`; `/api/ai/detect` reports where it was found.
- A failed model call now says why: problem details carry a short `reason` (e.g. what Claude Code printed), shown in Settings next to **Test connection** and in **AI activity**. Claude Code output with a warning line before the JSON is parsed; "please run /login" errors are reported as a login problem, with the CLI's own sentence and the path of the CLI that ran. The service's API keys (`ANTHROPIC_API_KEY`, `AI_API_KEY`) are no longer passed to the Claude Code process, so it always uses its own login.
- Settings (served by the service) has a **Connect Claude Code** button that explains why when it cannot connect.

### Changed
- Local default database is a permanent H2 file instead of in-memory H2 (data survives restarts).
- docker-compose binds the service and database to 127.0.0.1 (local mode has no sign-in).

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
