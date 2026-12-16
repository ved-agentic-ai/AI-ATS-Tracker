# Architecture

How Application Desk is built, why, and where each responsibility lives. Requirements are in [SPEC.md](SPEC.md); the decisions behind this design are in [adr/](adr/).

## 1. Constraints that shape everything

1. **One self-contained HTML file.** The same file must run as a Claude artifact (no server, no bundler at runtime, strict content-security policy) and on any static host or from disk (ADR-0001).
2. **No backend.** Data lives in the user's Claude account or in their browser; AI calls go to Claude or straight from the browser to the provider the user chose (ADR-0002, ADR-0003).
3. **Truthful output.** Generated documents must not invent facts, so prompts, retrieval, merge rules and a truth check all enforce the same rule (AI_CONTRACTS §2).

## 2. System context

```mermaid
flowchart LR
  U[Candidate] -->|browser| APP[Application Desk<br/>index.html]
  subgraph Claude mode
    APP -->|window.claude.use: sample| CL[Claude account]
    APP -->|db| CDB[(Per-user cloud docs)]
    APP -->|downloads| DL[File saves]
  end
  subgraph Self-hosted mode
    APP -->|HTTPS + user key| LLM[Anthropic / OpenAI / Gemini /<br/>OpenRouter / custom]
  end
  APP --> IDB[(IndexedDB mirror)]
  APP -->|CDN, on demand| LIB[jsPDF · pdf.js · docx · JSZip · mammoth]
```

## 3. Layers

Source lives in `src/` by responsibility. A layer may use the layers below it, never above.

```mermaid
flowchart TB
  subgraph UI["ui/ (views, components, rail, themes, icons)"]
  end
  subgraph FEAT["features/ (fit, replies, chat, improve, scores, language, work, export) · services/generation"]
  end
  subgraph AI["ai/ (AIService, prompt registry, providers, RAG, knowledge base, errors)"]
  end
  subgraph DOM["domain/ (ATS engine, CV model, merge rules) · export/ (blocks, exporters, PDF)"]
  end
  subgraph INFRA["storage/ (Store, IndexedDB) · platform/ · shared/ · config/ · state/"]
  end
  UI --> FEAT --> AI --> DOM --> INFRA
  FEAT --> DOM
  UI --> INFRA
```

| Folder | Responsibility | Key names |
|---|---|---|
| `config/` | Constants: library URLs, views, statuses | `LIBS`, `VIEWS`, `STATUSES` |
| `shared/` | DOM builder and small helpers | `h`, `append`, `uid`, `clone`, `loadScript`, `capUse` |
| `state/` | The single in-memory state object | `S`, `activeJob` |
| `platform/` | Self-copy of the app for "Download the app" | `APP_SOURCE` |
| `storage/` | Repository over cloud documents + IndexedDB mirror | `Store`, `IDB` |
| `ai/` | Model access and everything sent to it | `AIService`, `AI`, `PROVIDERS`, `renderPrompt`, `PROMPTS`, `validateSchema`, `truthCheck`, `retrieve`, `withKB` |
| `domain/` | Pure business rules, no DOM | `analyzeATS`, `normCV`, `normLetter`, `mergeCV`, `letterFrom` |
| `export/` | Format-neutral blocks and file writers; PDF design | `cvBlocks`, `letterBlocks`, `blocksToDocx/Odt/Text`, `DESK` |
| `services/` | Use-case orchestration | `generateApplication`, `reviseWithClaude` |
| `features/` | One folder file per feature (state changes + its UI pieces) | `runFit`, `draftReply`, `runChat`, `applyImprovement`, `EXPORTERS` |
| `ui/` | Views, editors, side panel, top bar, themes | `viewApp`, `renderRail`, `topBar`, `applyTheme` |
| `app/` | Routing and boot | `route`, `applyDocs`, `boot` |
| `prompts/` (top level) | Versioned prompt templates | `*.md` |
| `specs/schemas/` | JSON contracts for AI answers and stored documents | `*.schema.json` |

## 4. Build

`scripts/build.mjs` reads `build.manifest.json` and writes `index.html`:

```
document-start.html
<style data-app>  base.css + themes-and-components.css  </style>
document-end.html
<script data-app> domain/ats-engine.js </script>
<script data-app> export/desk-pdf.js  </script>
<script data-app> app bundle: prelude … generated:prompts, generated:schemas … boot.js </script>
body-end.html
```

- The app bundle is one IIFE: files share one scope, so **order in the manifest matters** for top-level `const`s (functions are hoisted). New files are added to the manifest at the layer they belong to.
- `generated:prompts` compiles `prompts/*.md` into `PROMPTS`; `generated:schemas` compiles `specs/schemas/ai/*.schema.json` into `OUTPUT_SCHEMAS`.
- No dependencies, no transpiling. `npm run build:check` fails CI when the committed `index.html` is stale.
- Third-party libraries are loaded from jsDelivr only when a feature needs them (`loadScript`).

## 5. Runtime flow: generate an application (F-GEN-01)

```mermaid
sequenceDiagram
  actor C as Candidate
  participant V as viewNew
  participant G as generateApplication
  participant P as Prompt builders
  participant R as RAG (retrieve)
  participant A as AIService
  participant M as Domain (mergeCV, letterFrom, normFit)
  participant S as Store
  C->>V: paste posting, Generate
  V->>G: start (AbortController)
  par CV
    G->>P: cvPrompt(master, posting)
    P->>R: top project chunks
    G->>A: json("cv.tailor")
  and Letter
    G->>A: json("letter.write")
  and Fit
    G->>A: json("fit.assess")
  and Translation (non-English only)
    G->>A: json("posting.translate")
  end
  A-->>G: answers (+ trace, contract check)
  G->>M: merge into master, normalise
  G->>S: write job-<id> (cloud + IndexedDB)
  G-->>C: Application view (CV tab)
```

## 6. Storage

`Store` is a repository with one interface (`init`, `load`, `write`, `remove`, `flushAll`) and two back ends chosen at start-up:

- **cloud**: `db` and `user` capabilities available. Documents at `data/users/<userId>/<docId>`. Writes are coalesced per document (700 ms), retried once on `unavailable`/`resource_exhausted`, and mirrored to IndexedDB. If the cloud read fails, the mirror is used.
- **local**: IndexedDB database `application-desk`, store `docs`. Migrates the v1 localStorage format once.

Document ids: `master`, `prefs`, `history`, `job-*`, `pf-*` ([DATA_MODEL.md](DATA_MODEL.md)).

## 7. AI access

```mermaid
flowchart LR
  F[feature code] -->|id + rendered prompt| SVC[AIService.json / .text]
  SVC --> AI[AI facade: mode claude or key]
  AI -->|claude| SMP[sample / sample.json]
  AI -->|key| PRV{PROVIDERS strategy}
  PRV --> ANT[Anthropic Messages API]
  PRV --> OAI[OpenAI-compatible chat/completions<br/>OpenAI · Gemini · OpenRouter · custom]
  SVC --> TR[(AI_TRACE)]
  SVC --> VAL[validateSchema vs OUTPUT_SCHEMAS]
```

- Prompts are rendered only through `renderPrompt(id, vars)` from `PROMPTS` ([AI_CONTRACTS.md](AI_CONTRACTS.md)).
- JSON answers in key mode are parsed tolerantly (`parseLooseJSON`); in Claude mode `sample.json` returns parsed JSON.
- Errors are normalised to codes (`no_ai`, `bad_key`, `bad_model`, `network`, `rate_limited`, `invalid_json`, `cancelled`, …) and turned into user text by `claudeErr`.

## 8. Design patterns used

| Pattern | Where | Why |
|---|---|---|
| **Strategy** | `PROVIDERS` + `AI.api` / `AI.openai` | Swap model providers without touching features. |
| **Facade** | `AIService` | One entry point for model calls: id, version, timing, contract check, trace. |
| **Repository** + write-behind cache | `Store` over cloud docs and `IDB` | Features save documents without knowing where they go. |
| **Template** (prompt registry) | `prompts/*.md` + `renderPrompt` | Prompt text is data with versions, not code. |
| **Factory / registry** | `EXPORTERS` | Add an export format by adding one entry. |
| **Pipeline / fan-out** | `generateApplication` | Independent AI steps run in parallel, then merge. |
| **Memento** | `S.ui.prevDoc`, `undoDoc` | Undo the last AI revision. |
| **Event log** | `scoreLog`, `AI_TRACE` | Before → after history; observability. |
| **Single source of state** | `S` + `render()` | Simple, predictable re-render after each change. |
| **Adapter** | `cvBlocks`/`letterBlocks` → DOCX/ODT/TXT | One neutral document model, many file formats. |

## 9. SOLID: honest assessment

| Principle | Where it holds | Where it doesn't yet | Next step |
|---|---|---|---|
| **S**ingle responsibility | Domain rules (`analyzeATS`, `mergeCV`), retrieval, exporters, prompt registry each do one thing; each `src/` file owns one area. | Feature files mix state changes with their UI (e.g. `features/fit.js` has `runFit` and `fitTab`). | Split each feature into `*.service.js` and `*.view.js`. |
| **O**pen/closed | New provider = entry in `PROVIDERS`; new export format = entry in `EXPORTERS`; new prompt = new `.md` file. | New views still need edits in `renderView` and `VIEWS`. | View registry like `EXPORTERS`. |
| **L**iskov substitution | All providers satisfy the same `text`/`json` contract; both storage back ends satisfy `Store`. | Self-hosted ODT export differs from Claude mode (documented limitation, F-EXP-04). | — |
| **I**nterface segregation | Features depend on small functions (`retrieve`, `renderPrompt`, `AIService.json`) rather than big objects. | `S` is one shared state object every view reads. | Per-feature selectors. |
| **D**ependency inversion | Features call `AIService` and `Store`, not `fetch`/IndexedDB; domain code has no DOM. | Modules reach globals in one shared scope instead of receiving dependencies. | Move to ES modules with explicit imports (ADR-0001 notes the trade-off). |

## 10. Testing strategy

| Level | Tool | What |
|---|---|---|
| Unit | `node:test` (`tests/unit`) | ATS engine, RAG, JSON parsing, merge rules, export blocks, language detection, prompt registry, contracts, truth check. Browser sources are loaded into a `vm` context. |
| Contract | Golden prompts (`tests/unit/golden`) | Every prompt the app sends equals its snapshot; changes must be intentional. |
| End to end | Playwright + pytest (`tests/e2e`) | Real `index.html` with a fake Claude runtime: every feature in SPEC §4. |
| Evaluation | `evals/` | Quality metrics: keyword recall, retrieval recall@k, language detection; live LLM checks with a key. |
