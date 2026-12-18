# Application Desk service (Java): specifications

This service implements the **same product specification** as the browser app. The requirements (`F-*`, `NFR-*`) live in
[`../../ApplicationDesk/specs/SPEC.md`](../../ApplicationDesk/specs/SPEC.md) and are not duplicated here. The documents in this folder add what is specific to the Java edition.

| Document | Answers |
|---|---|
| [JAVA_ARCHITECTURE.md](JAVA_ARCHITECTURE.md) | Hexagonal architecture, packages, flows (with swim-lane diagrams), model connection, persistence, errors, observability, security, SOLID and design patterns with class names, testing, AWS target. |
| [RAG.md](RAG.md) | Where RAG is used and why, the retrieval pipeline, advanced RAG (hybrid search, reranking, query rewriting…), and how RAG is evaluated (retrieval metrics, RAGAS). |
| [API.md](API.md) | REST endpoints mapped to requirements. Live contract: `/v3/api-docs`, Swagger UI at `/swagger-ui.html`. |
| [ROADMAP.md](ROADMAP.md) | Delivery phases and what each one contains. |
| [adr/](adr/README.md) | Java-specific architecture decisions. |

Shared with the browser app (single source of truth):

| Artefact | Location | How the service uses it |
|---|---|---|
| Prompt templates | `ApplicationDesk/prompts/*.md` | Copied to the classpath by Maven; rendered by `PromptRegistry`. |
| AI answer contracts | `ApplicationDesk/specs/schemas/ai/*.schema.json` | Copied to the classpath; checked by `OutputContractValidator`. |
| Domain rules | `ApplicationDesk/specs/DOMAIN_RULES.md` | Ported to `domain/*`; parity proven by golden tests. |
| Golden prompts | `ApplicationDesk/tests/unit/golden/prompts.v1.json` | `PromptParityTest` requires byte-identical prompts. |
