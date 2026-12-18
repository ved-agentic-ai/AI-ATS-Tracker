# Java architecture

## 1. Goals and constraints

| Goal | How |
|---|---|
| Same behaviour as the browser app | Same spec, same prompt files, same contracts; parity tests compare ATS scores, chunks, retrieval and every prompt byte for byte. |
| Enterprise-ready | Hexagonal architecture, framework-free core, optimistic locking, problem-detail errors, health probes, metrics, tracing of every model call, Flyway migrations, container image, AWS deployment path. |
| Any model, including the user's own Claude login | `LanguageModel` port with adapters for Anthropic, any OpenAI-compatible API, the local **Claude Code** CLI, and an offline demo model. |
| Explainable AI | Deterministic ATS scoring, versioned prompts, output contracts, truth check, RAG evidence that can be inspected (`/api/knowledge/search`). |

## 2. Hexagonal architecture (ports and adapters)

```mermaid
flowchart LR
  subgraph in["Driving adapters"]
    WEB["REST controllers<br/>adapter.in.web"]
    UI["Console page<br/>static/index.html"]
  end
  subgraph core["Application core (no Spring, no JPA)"]
    direction TB
    PIN["Inbound ports<br/>GenerateApplicationUseCase, FitCheckUseCase,<br/>ImproveDocumentUseCase, ChatUseCase, …"]
    SVC["Use-case services<br/>application.service"]
    AI["AiGateway · PromptFactory · PromptRegistry<br/>OutputContractValidator · LooseJsonParser"]
    RAG["RAG: ProjectChunker, ApplicationChunker,<br/>Retriever (BM25), KnowledgeBase"]
    DOM["Domain: JobApplication, Cv, FitAssessment,<br/>AtsEngine, CvMerger, TruthChecker, …"]
    POUT["Outbound ports<br/>LanguageModel, *Repository, CurrentUser, IdGenerator"]
    PIN --> SVC --> AI --> POUT
    SVC --> RAG
    SVC --> DOM
    SVC --> POUT
  end
  subgraph out["Driven adapters"]
    LLM["adapter.out.llm<br/>Routing → Anthropic · OpenAI-compatible ·<br/>Claude Code CLI · Demo"]
    DB["adapter.out.persistence<br/>JPA + Flyway: H2 · PostgreSQL/RDS"]
    MET["Micrometer → Prometheus / CloudWatch"]
  end
  UI --> WEB --> PIN
  POUT --> LLM
  POUT --> DB
  DB --> MET
```

**The dependency rule** (enforced by `ArchitectureTest` with ArchUnit on every build):

| Layer | Package | May depend on | Must not depend on |
|---|---|---|---|
| Domain | `com.applicationdesk.domain` | JDK only | Spring, JPA, Jackson, other layers |
| Application | `com.applicationdesk.application` | Domain, Jackson (parsing model JSON) | Spring, JPA, HTTP, adapters |
| Adapters | `com.applicationdesk.adapter` | Application, Domain, Spring | — (controllers must use ports, not services or repositories) |
| Config | `com.applicationdesk.config` | everything | — (composition root) |

`CoreConfig` is the composition root: the only class that instantiates domain and application classes, which therefore carry no annotations and are unit-tested as plain Java.

## 3. Package map

```
com.applicationdesk
├── domain
│   ├── model        Cv, CoverLetter, JobApplication (aggregate root), FitAssessment, Message, ChatTurn, ScoreEntry, ProjectNote, CandidateProfile
│   ├── ats          AtsEngine, AtsResult, JobKeywords             (DOMAIN_RULES §1)
│   ├── cv           CvMerger, TailoringChanges, TruthChecker, LetterFactory   (§2, §5)
│   ├── fit          FitNormalizer                                 (§6)
│   ├── lang         LanguageDetector                              (§4)
│   └── text         CvTextRenderer, Markdown
├── application
│   ├── port.in      use-case interfaces + NotFoundException
│   ├── port.out     LanguageModel, JobApplicationRepository, CandidateProfileRepository, ProjectNoteRepository,
│   │                HistoryChatRepository, AiTraceRepository, CurrentUser, IdGenerator
│   ├── prompt       PromptTemplate, PromptTemplateParser, TemplateRenderer, PromptRegistry, PromptFactory, PromptIds
│   ├── rag          Chunk, chunkers, Retriever + Bm25Retriever, DenseRetriever, HybridRetriever, RankFusion, Reranker
│   │                (Lexical, Llm), RerankingRetriever, MmrRetriever, MultiQueryRetriever, LlmQueryRewriter, CachedEmbedder,
│   │                RetrievalSettings, RetrieverFactory, KnowledgeBase
│   ├── evaluation   RagGoldenSet, RetrievalMetrics, RetrievalEvaluator, RagasEvaluator, RagEvaluationService
│   ├── ai           AiGateway, AiException, AiErrorCode, LooseJsonParser, OutputContractValidator, AiCallTrace
│   └── service      GenerationService, ApplicationService, FitService, ImproveService, RepliesService, ChatService,
│                    ProfileService, KnowledgeBaseService
├── adapter
│   ├── in.web       controllers, request/response records, ApiExceptionHandler
│   ├── out.embedding  HashingEmbeddingModel, OpenAiCompatibleEmbeddingModel, InMemoryEmbeddingCache
│   ├── out.llm      RoutingLanguageModel, ModelConnectionService, AnthropicMessagesModel, OpenAiCompatibleModel,
│   │                ClaudeCodeCliModel, DemoModel, NoModel
│   └── out.persistence  entities, Spring Data repositories, persistence adapters, JsonCodec
└── config           CoreConfig, AiConfig, RagConfig, AppProperties, LocalCurrentUser
```

## 4. Flow: generate an application (F-GEN-01)

Swim lanes show who does what; the four model calls run in parallel on virtual threads.

```mermaid
sequenceDiagram
  autonumber
  actor U as Candidate
  box Web
    participant C as ApplicationController
  end
  box Application core
    participant G as GenerationService
    participant K as KnowledgeBaseService (RAG)
    participant P as PromptFactory
    participant A as AiGateway
  end
  box Domain
    participant D as CvMerger / LetterFactory / FitNormalizer
  end
  box Adapters
    participant M as RoutingLanguageModel
    participant R as JobApplicationRepository
  end
  U->>C: POST /api/applications {posting}
  C->>G: generate(Command)
  G->>K: projectEvidence()
  G->>P: cvTailor / letterWrite / fitAssess (+ BM25 evidence)
  par CV
    G->>A: json("cv.tailor")
    A->>M: complete()
  and Letter
    G->>A: json("letter.write")
    A->>M: complete()
  and Fit (best effort)
    G->>A: json("fit.assess")
    A->>M: complete()
  and Translation (non-English only)
    G->>A: json("posting.translate")
    A->>M: complete()
  end
  Note over A: parse · contract check · trace (id@version, ms, issues)
  G->>D: merge (keeps employers, dates) · letter defaults · normalise fit
  G->>R: save(JobApplication) — optimistic lock
  G-->>C: JobApplication
  C-->>U: 201 ApplicationView (+ CV and letter ATS scores)
```

Failure policy: CV and letter are required (any failure aborts and nothing is saved); fit and translation are best effort.

## 5. Flow: connect a model, including the local Claude login (F-AI-01)

```mermaid
flowchart TD
  S([Service starts]) --> A{app.ai.provider set?}
  A -- yes --> C1[Connect that provider]
  A -- no --> B{ANTHROPIC_API_KEY or<br/>OPENAI_API_KEY in env?}
  B -- yes --> C2[Connect key provider]
  B -- no --> D{Claude Code CLI installed?<br/>claude --version}
  D -- no --> N[Not connected:<br/>requests answer 503 NO_AI]
  D -- yes --> E{claude-code.auto-connect}
  E -- always --> C3[Connect Claude Code]
  E -- never --> N
  E -- ask --> Q[[Console / Settings asks:<br/>Claude Code was found. Connect?]]
  Q -- Yes --> C3
  Q -- Not now --> N
  N -. user enters an API key .-> C2
```

`ClaudeCodeCliModel` runs `claude -p --output-format json` in an empty temporary directory, writes the prompt to standard input and reads the `result` field. It uses the login of the OS user running the service, so it is for local use; in AWS the service uses an API key (Secrets Manager) or an OpenAI-compatible Bedrock gateway.

## 6. Persistence

| Table | Holds | Notes |
|---|---|---|
| `candidate_profile` | master CV, letter, notes, example letter | one row per owner |
| `job_application` | indexed columns + JSON text columns (cv, letter, fit, messages, chat, score log, prompt versions, undo copies) | `version` column for optimistic locking |
| `project_note` | knowledge-base entries (JSON or text) | `use_in_retrieval` switch |
| `history_chat` | "Ask your history" conversation | one row per owner |
| `chunk_embedding` | cached vectors by (model, content hash), base64 float32 | Phase 2; remote embedding models only |
| `ai_call_trace` | every model call: prompt id@version, model, duration, sizes, outcome, contract issues | no prompt text (privacy) |

Why JSON columns for nested values: the documents are always read and written whole, their shape evolves with the prompts, and the browser app stores the same documents; relational columns are kept for what is filtered or sorted (owner, status, dates, company). See ADR-J006.

## 7. Errors

All errors are RFC 9457 problem details. Model failures carry a `code`:

| Code | HTTP | Meaning / user action |
|---|---|---|
| `NO_AI` | 503 | Nothing connected → connect Claude Code or add a key |
| `BAD_KEY` | 502 | Key refused / Claude Code not logged in |
| `BAD_MODEL` | 502 | Model name not available |
| `RATE_LIMITED` | 429 | Retried twice with backoff, then reported |
| `NETWORK`, `TIMEOUT` | 504 | Retried, then reported |
| `INVALID_JSON` | 502 | Answer cut short or malformed; nothing saved |
| validation | 400 | Bean-validation message |
| not found | 404 | Wrong id or another user's document |
| conflict | 409 | Stale version (optimistic lock) or invalid state (e.g. nothing to undo) |

## 8. Observability

- **Traces of model calls** (`ai_call_trace`, `GET /api/ai/traces`): prompt id@version, model, duration, prompt/answer size, outcome, contract issues.
- **Metrics** (`/actuator/prometheus`): `appdesk.ai.calls` timer tagged by prompt, version, outcome, error; `appdesk.ai.contract.issues` counter; JVM, HTTP, Hikari pool metrics.
- **Health** `/actuator/health/liveness` and `/readiness` for ECS/Kubernetes probes.
- **Logs**: structured JSON (ECS format) in the `aws` profile for CloudWatch Logs Insights.

## 9. Security

| Concern | Measure |
|---|---|
| Tenant isolation | Every repository call takes the owner id from `CurrentUser`; queries filter by `owner_id` (NFR-PRIV-02). |
| Secrets | Keys from environment / AWS Secrets Manager, or entered at runtime and kept **in memory only**; never in DB, logs or traces. |
| Prompt injection hygiene | User text is inserted literally (no template re-scan); unconfirmed project facts are never indexed; models can only rewrite CV bullets by index (`CvMerger`). |
| Input limits | Bean validation sizes on every request body; prompt truncation per contract. |
| Local CLI | Claude Code runs in an empty temp directory with a timeout and output cap. |
| Phase 3 | Spring Security resource server with Amazon Cognito JWTs (replaces `LocalCurrentUser`), AWS WAF on the load balancer. |

## 10. SOLID in this codebase

| Principle | Where, concretely |
|---|---|
| **S**ingle responsibility | `AtsEngine` only scores; `CvMerger` only merges; `PromptFactory` only builds prompts; `AiGateway` only runs model calls with tracing and contracts; each service implements one use-case port. Controllers only translate HTTP. |
| **O**pen/closed | New model provider = new `LanguageModel` adapter + one switch case in `ModelConnectionService`; new retrieval strategy = new `Retriever` bean (Phase 2 hybrid + reranker) with no service change; new prompt = new `.md` file. |
| **L**iskov substitution | Every `LanguageModel` (Anthropic, OpenAI-compatible, Claude Code, Demo, NoModel) honours the same contract and error codes; tests swap in `ScriptedModel` and in-memory repositories freely. |
| **I**nterface segregation | Small inbound ports per use case (`FitCheckUseCase`, `RecruiterRepliesUseCase`, …) and small outbound ports per resource; controllers see only what they need. |
| **D**ependency inversion | The core owns its ports; adapters implement them; `CoreConfig` wires them. Enforced by ArchUnit (`ArchitectureTest`). |

## 11. Design patterns

| Pattern | Class(es) | Why |
|---|---|---|
| Hexagonal / Ports and Adapters | `application.port.*`, `adapter.*` | Replaceable infrastructure, testable core |
| Strategy | `LanguageModel`, `EmbeddingModel`, `Retriever`, `Reranker` implementations | Swap providers / retrieval without changing callers |
| Decorator | `RerankingRetriever`, `MmrRetriever`, `MultiQueryRetriever` | Stack retrieval stages on any base retriever |
| Factory | `RetrieverFactory` | Build the pipeline from configuration |
| Facade | `AiGateway` | One policy point for every model call |
| Template (prompt templates) | `PromptRegistry`, `TemplateRenderer` | Prompt text is versioned data |
| Builder | `JobApplication.Builder` | Readable creation and rehydration of the aggregate |
| Aggregate root (DDD) | `JobApplication` | Invariants in one place (gap answers kept, caps, undo) |
| Memento | `JobApplication.applyAiRevision` / `undo` | Undo the last AI revision |
| Repository | `*Repository` ports + JPA adapters | Persistence ignorance |
| Null Object | `NoModel` | "Not connected" without null checks |
| Retry / Circuit-breaker style resilience | `RoutingLanguageModel` (Resilience4j) | Transient provider failures |
| Fan-out / fan-in | `GenerationService` (`CompletableFuture` on virtual threads) | Latency = slowest call, not the sum |
| Adapter | `OpenAiCompatibleModel` | One adapter for many OpenAI-compatible providers |
| Composition root | `CoreConfig` | Framework-free classes, explicit wiring |

## 12. Testing

```mermaid
flowchart TB
  E2E["API flow test (SpringBootTest + MockMvc + H2 + Flyway + demo model)"]
  ADP["Adapter tests: Anthropic wire contract (MockRestServiceServer), Claude Code CLI (stand-in script)"]
  ARCH["Architecture tests (ArchUnit): dependency rule, framework-free core"]
  PAR["Parity tests vs. the browser app: ATS scores, CV text, chunks, BM25 rankings, every prompt byte-identical"]
  UNIT["Unit and use-case tests: domain rules, renderer, contracts, gateway, services with in-memory ports"]
  E2E --- ADP --- ARCH --- PAR --- UNIT
```

| Suite | Count | Runs where |
|---|---|---|
| Domain, application, parity, RAG strategies, retrieval benchmark, RAGAS, Claude Code adapter | 57 | plain JUnit, no Spring (verified while building) |
| Anthropic adapter, ArchUnit, API flow | 8 | `mvn verify` (needs Maven Central) |

## 13. AWS target architecture (Phase 3)

```mermaid
flowchart LR
  User((Candidate)) --> CF[Amazon CloudFront<br/>+ AWS WAF]
  CF --> S3[(S3: browser app<br/>index.html)]
  CF --> ALB[Application Load Balancer]
  subgraph VPC
    ALB --> ECS[ECS Fargate service<br/>application-desk container<br/>2+ tasks, multi-AZ]
    ECS --> RDS[(Amazon RDS PostgreSQL<br/>Multi-AZ, pgvector in Phase 2)]
  end
  ECS --> SM[Secrets Manager<br/>DB + model keys]
  ECS --> BR[Amazon Bedrock<br/>Claude + Titan embeddings]
  ECS --> CW[CloudWatch<br/>logs, metrics, alarms]
  User -. sign-in .-> COG[Amazon Cognito]
  ALB -. JWT .-> COG
```

Infrastructure as code (AWS CDK or Terraform), CI/CD with GitHub Actions (build → test → image to ECR → deploy to ECS with health-checked rolling update) are Phase 3 deliverables; the service is already prepared for them (stateless, container image, health probes, env-based config, structured logs, Flyway).
