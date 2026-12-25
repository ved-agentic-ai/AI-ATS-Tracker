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

Open <http://localhost:8080>: the **full Application Desk app** opens, now saving to the service's database and calling
models through the service. If the **Claude Code** CLI is installed and logged in on your computer, the app asks:
*"Claude Code was found on this computer. Connect?"* Choose **Connect** to use your own Claude account (no API key).
Otherwise open the developer console at <http://localhost:8080/console.html> to add a server-side API key (Anthropic or
any OpenAI-compatible provider) or pick the offline **Demo model**; a key kept in the browser (Settings) also still works.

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
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | local H2 (see below) | PostgreSQL with profile `postgres` or `aws` |
| `APP_DATA_DIR` | `~/.application-desk` | Folder of the local database file and the storage choice |
| `SPRING_PROFILES_ACTIVE` | — | `postgres` (local/self-hosted), `aws` (ECS + RDS), `cognito` (sign-in, with `aws`) |
| `APP_SECURITY_MODE` | `local` | `local` (no sign-in, keep it on localhost) or `cognito` |
| `COGNITO_ISSUER_URI`, `COGNITO_CLIENT_ID`, `COGNITO_CLIENT_SECRET`, `COGNITO_LOGOUT_URL` | — | Cognito mode (set by Terraform / Secrets Manager) |
| `APP_TIME_ZONE` | `Europe/Stockholm` | Dates in prompts and history |
| `RAG_MODE` | `hybrid` | `bm25` (same evidence as the browser app), `dense`, `hybrid` |
| `RAG_RERANKER` | `none` | `none`, `lexical`, `llm` |
| `RAG_MMR_LAMBDA`, `RAG_MULTI_QUERY` | `1.0`, `false` | Diversity (≈0.7 to enable) and multi-query rewriting |
| `RAG_EMBEDDING_PROVIDER` | `local` | `local` (offline hashing) or `openai-compatible` with `RAG_EMBEDDING_MODEL`, `RAG_EMBEDDING_BASE_URL`, `RAG_EMBEDDING_API_KEY` |

Keys entered in the UI stay in the server's memory only.

**Where your data is kept.** Without `DATABASE_URL`, the service saves everything (applications, status, recruiter
replies, CVs, letters) in a database file in `~/.application-desk` (on Windows `C:\Users\<you>\.application-desk`), so it
survives restarts. The app's header always shows the storage in use; **Settings → Storage** switches to *Temporary*
(memory, cleared on restart) and back, restarting the service for you. Tests never touch this folder.

## Run with PostgreSQL in Docker

```bash
# from the repository root
docker compose -f application-desk-java/docker-compose.yml up --build
```

## Deploy to AWS

Terraform for ECS Fargate, RDS, Cognito, WAF, Secrets Manager and CloudWatch, plus a GitHub Actions pipeline:
see [`deploy/aws/README.md`](deploy/aws/README.md).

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
| `export/*` | PDF / DOCX / ODT / TXT exports: structure, text and parity with the browser export |
| `application/BrowserBridgeServicesTest` | Storage and model relay behind the browser app (isolation, limits, tracing) |
| `api/*` | Whole user journey over HTTP with H2, Flyway and the demo model; the app at `/`, documents, `/me`, relay |

## Evaluate the RAG system

```bash
curl localhost:8080/api/evaluation/retrieval            # retrieval metrics, no model calls
curl -X POST 'localhost:8080/api/evaluation/rag?limit=5' # RAGAS: faithfulness, answer relevancy, context precision/recall
```

## Documentation

- [specs/README.md](specs/README.md): index
- [specs/JAVA_ARCHITECTURE.md](specs/JAVA_ARCHITECTURE.md): architecture, flows, SOLID, design patterns, one-UI bridge, AWS deployment
- [deploy/aws/README.md](deploy/aws/README.md): first deployment, CI/CD, operations runbook, costs
- [specs/RAG.md](specs/RAG.md): where and how RAG is used, advanced RAG, evaluation with RAGAS
- [specs/API.md](specs/API.md), [specs/ROADMAP.md](specs/ROADMAP.md), [specs/adr](specs/adr/README.md)
- Product requirements: [../ApplicationDesk/specs/SPEC.md](../ApplicationDesk/specs/SPEC.md)
