# Application Desk service (Java / Spring Boot)

The Java edition of [Application Desk](../ApplicationDesk): a REST service that tailors ATS-friendly CVs and cover letters
to a job posting, checks fit requirement by requirement, drafts recruiter replies and answers questions over your whole
application history with retrieval-augmented generation (RAG). It implements the **same specification and the same
prompts** as the browser app, and tests prove the two behave identically.

> The browser app keeps working exactly as before; this service is an addition.

## Quick start (local, no database to install)

Requirements: **JDK 21** and **Maven 3.9+**.

```bash
cd application-desk-java
mvn spring-boot:run
```

Open <http://localhost:8080>. If the **Claude Code** CLI is installed and logged in on your computer, the page asks:
*"Claude Code was found on this computer. Connect?"* Choose **Yes** to use your own Claude account (no API key).
Otherwise enter an API key (Anthropic or any OpenAI-compatible provider), or pick the offline **Demo model**.

API documentation: <http://localhost:8080/swagger-ui.html>.

A minimal session with curl:

```bash
curl -X POST localhost:8080/api/ai/connect -H 'Content-Type: application/json' -d '{"provider":"CLAUDE_CODE"}'
curl -X PUT  localhost:8080/api/profile    -H 'Content-Type: application/json' -d @my-profile.json
curl -X POST localhost:8080/api/projects   -H 'Content-Type: application/json' -d '{"content":"<your projects JSON or text>"}'
curl -X POST localhost:8080/api/applications -H 'Content-Type: application/json' -d '{"posting":"<paste the job posting>"}'
```

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `AI_PROVIDER` | empty | `anthropic`, `openai`, `claude-code`, `demo`; empty = decide at start-up |
| `ANTHROPIC_API_KEY` / `OPENAI_API_KEY` | — | Used automatically if present |
| `AI_API_KEY`, `AI_MODEL`, `AI_BASE_URL` | — | Explicit provider settings (base URL for OpenAI-compatible, e.g. `http://localhost:11434/v1` for Ollama) |
| `CLAUDE_CODE_AUTO_CONNECT` | `ask` | `ask` (UI asks), `always`, `never` |
| `CLAUDE_CODE_PATH`, `CLAUDE_CODE_MODEL` | `claude`, — | CLI location and optional model alias |
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | in-memory H2 | PostgreSQL with profile `postgres` or `aws` |
| `SPRING_PROFILES_ACTIVE` | — | `postgres` (local/self-hosted), `aws` (ECS + RDS) |
| `APP_TIME_ZONE` | `Europe/Stockholm` | Dates in prompts and history |
| `RAG_MODE` | `hybrid` | `bm25` (same evidence as the browser app), `dense`, `hybrid` |
| `RAG_RERANKER` | `none` | `none`, `lexical`, `llm` |
| `RAG_MMR_LAMBDA`, `RAG_MULTI_QUERY` | `1.0`, `false` | Diversity (≈0.7 to enable) and multi-query rewriting |
| `RAG_EMBEDDING_PROVIDER` | `local` | `local` (offline hashing) or `openai-compatible` with `RAG_EMBEDDING_MODEL`, `RAG_EMBEDDING_BASE_URL`, `RAG_EMBEDDING_API_KEY` |

Keys entered in the UI stay in the server's memory only.

## Run with PostgreSQL in Docker

```bash
# from the repository root
docker compose -f application-desk-java/docker-compose.yml up --build
```

## Build and test

```bash
mvn verify     # unit, parity, architecture, adapter and end-to-end API tests + JaCoCo report (target/site/jacoco)
```

| Suite | What it proves |
|---|---|
| `rag/*` | RAG strategies, retrieval benchmark with gates (hybrid vs BM25), RAGAS metric math and end-to-end evaluation |
| `parity/*` | ATS scores, CV text, chunks, BM25 rankings and **every prompt** are identical to the browser app |
| `domain/*`, `application/*` | Business rules and use cases (in-memory ports, scripted model) |
| `adapter/*` | Anthropic wire contract; Claude Code CLI adapter with a stand-in script |
| `architecture/*` | Hexagonal dependency rule and framework-free core (ArchUnit) |
| `api/*` | Whole user journey over HTTP with H2, Flyway and the demo model |

## Evaluate the RAG system

```bash
curl localhost:8080/api/evaluation/retrieval            # retrieval metrics, no model calls
curl -X POST 'localhost:8080/api/evaluation/rag?limit=5' # RAGAS: faithfulness, answer relevancy, context precision/recall
```

## Documentation

- [specs/README.md](specs/README.md): index
- [specs/JAVA_ARCHITECTURE.md](specs/JAVA_ARCHITECTURE.md): architecture, flows, SOLID, design patterns, AWS target
- [specs/RAG.md](specs/RAG.md): where and how RAG is used, advanced RAG, evaluation with RAGAS
- [specs/API.md](specs/API.md), [specs/ROADMAP.md](specs/ROADMAP.md), [specs/adr](specs/adr/README.md)
- Product requirements: [../ApplicationDesk/specs/SPEC.md](../ApplicationDesk/specs/SPEC.md)
