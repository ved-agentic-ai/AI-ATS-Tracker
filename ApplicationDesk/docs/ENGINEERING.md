# Engineering notes

How this project is engineered: the lifecycle we follow, the principles and patterns in the code, how AI parts are made reliable, and how the app could be ported (for example to Java).

## 1. Lifecycle (SDLC)

| Phase | What we do | Artefacts |
|---|---|---|
| Requirements | Problem, users, features with IDs and acceptance criteria | `specs/SPEC.md`, `specs/NFR.md` |
| Design | Layers, data, AI contracts, decisions with trade-offs | `specs/ARCHITECTURE.md`, `DATA_MODEL.md`, `AI_CONTRACTS.md`, `DOMAIN_RULES.md`, `UI_SPEC.md`, `adr/` |
| Implementation | Small commits on a feature branch, sources by layer, prompts as templates | `src/`, `prompts/`, Conventional Commits |
| Verification | Unit, contract (golden prompts), end-to-end, evaluation | `tests/`, `evals/`, CI |
| Release | Merge to `main` after green CI and review; semantic version; changelog | `CHANGELOG.md`, tags `vX.Y.Z` |
| Deployment | `main` → Vercel serves `ApplicationDesk/`; the same `index.html` is published as the Claude artifact | `vercel.json` |
| Maintenance | Issues reference requirement IDs; evals rerun on every prompt change | issue templates, `evals/results/` |

The process is iterative (one feature per branch, spec → tests → code → review), not a big up-front waterfall.

**History, stated honestly:** version 1 was a prompt-driven prototype, built quickly to validate the idea. Version 2 (this branch) added the spec, the test safety net, the prompt registry and the evaluation harness, and restructured the code, without changing any behaviour. Prompt text was proven unchanged with golden snapshots taken before the refactor.

## 2. Principles in the code

- **SOLID**: see the honest assessment in [ARCHITECTURE §9](../specs/ARCHITECTURE.md#9-solid-honest-assessment): what holds, what doesn't yet, and the next step for each principle.
- **Design patterns**: Strategy (AI providers), Facade (AIService), Repository (Store over cloud + IndexedDB), Template (prompt registry), Factory (exporters), Pipeline (parallel generation), Memento (undo), Adapter (neutral document blocks → DOCX/ODT/TXT). Table in [ARCHITECTURE §8](../specs/ARCHITECTURE.md#8-design-patterns-used).
- **Pure core, thin edges**: scoring, merging, retrieval and validation are pure functions, unit-tested in Node without a browser.
- **Defensive AI handling**: never trust model output shape; validate against a schema, normalise, and keep the user in control (Undo, truth check, review before sending).

## 3. AI engineering practices

| Practice | Implementation |
|---|---|
| Prompts as versioned artefacts | `prompts/*.md` with id/version/schema; `promptRef()` stored on each application |
| Output contracts | JSON Schema per JSON prompt, checked on every call |
| Guardrails | Truth rules in every prompt, structure-preserving merge, unconfirmed notes excluded, truth check (ADR-0007) |
| Retrieval | BM25 over structured chunks with a character budget (ADR-0004) |
| Regression safety | Golden prompt snapshots; e2e tests with a deterministic fake model |
| Evaluation | Offline metrics as a CI gate; live metrics (schema validity, ATS lift, truth flags, fit accuracy, latency) per prompt version |
| Observability | `AI_TRACE`: id@version, duration, size, contract issues (Settings → AI activity) |
| Cost and latency | Parallel calls, truncation budgets per contract, no hidden retries |
| Privacy | Bring-your-own-key, keys only in the browser, per-user data |

Known limitation found by the evals: whole-word keyword matching misses inflected words in Finnish postings (*Pythonilla*, *Kafkasta*). The app mitigates this by scoring against the English translation (F-LANG-01); a stemmer per language would remove it.

## 4. Porting the app (for example to Java)

The spec, the data schemas, the prompts and the domain rules are language-neutral, so the app can be rebuilt in another stack. A Java version is a good fit if it runs as a **web service with a browser UI** (or a desktop app); it can no longer run *inside* Claude as an artifact, because artifacts run JavaScript in the browser.

| Concern | Here (JavaScript) | Java equivalent |
|---|---|---|
| App / API | Single HTML file | Spring Boot 3 (Java 21) REST API |
| UI | Plain JS views | Keep this UI calling the API, or Thymeleaf + HTMX, or JavaFX for desktop |
| AI providers (Strategy) | `PROVIDERS`, `AI` | Spring AI or LangChain4j `ChatModel` beans (Anthropic, OpenAI, Gemini, Ollama) |
| Prompt registry | `prompts/*.md` + `renderPrompt` | Same `.md` files on the classpath; a `PromptRegistry` service (or Spring AI `PromptTemplate`) |
| Output contracts | JSON Schema subset | Jackson records + `networknt/json-schema-validator`, or structured output to Java records |
| Retrieval (BM25) | `ai/rag.js` | Apache Lucene (BM25 is its default similarity); pgvector later for hybrid |
| Storage (Repository) | `Store` (cloud + IndexedDB) | Spring Data JPA repositories on PostgreSQL (H2 for local), Flyway migrations |
| PDF design | jsPDF (`desk-pdf.js`) | OpenPDF or Apache PDFBox, same layout tokens (UI_SPEC §4) |
| DOCX / ODT / TXT | docx, JSZip | Apache POI (XWPF), ODF Toolkit |
| ATS engine, merge, truth check | pure JS functions | plain Java classes, ported with the same unit cases |
| Keys | browser localStorage | server-side secrets per user (more secure than this version) |
| Tests | node:test, Playwright, evals | JUnit 5, AssertJ, Testcontainers, Playwright for Java, the same eval cases |
| Build / CI | `build.mjs`, GitHub Actions | Maven or Gradle, GitHub Actions, Docker image |

Trade-offs: a server to host and pay for, user accounts and authentication to add, and no Claude-account mode; in return, keys stay server-side, the data can be shared across devices without Claude, and the stack matches typical enterprise Java teams. Port order: domain rules and their tests → storage → prompt registry and AI service → API → UI → evals.
