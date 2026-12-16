# Specifications

Application Desk is developed **spec first**: a change starts as an edit to these documents, gets reviewed, and only then becomes code, tests and prompts. The documents are written so that someone (a developer or a coding agent) can rebuild the same app from them alone.

| Document | Answers |
|---|---|
| [SPEC.md](SPEC.md) | What the app does: users, modes, every feature as a requirement with an ID and acceptance criteria. |
| [ARCHITECTURE.md](ARCHITECTURE.md) | How it is built: layers, build, runtime flows, storage, AI access, design patterns, SOLID assessment, test strategy. |
| [DATA_MODEL.md](DATA_MODEL.md) + [schemas/data](schemas/data) | What is stored, in which documents and shapes. |
| [AI_CONTRACTS.md](AI_CONTRACTS.md) + [../prompts](../prompts) + [schemas/ai](schemas/ai) | Every model call: template, inputs, answer schema, rules, failure handling, evaluation. |
| [DOMAIN_RULES.md](DOMAIN_RULES.md) | Deterministic rules: ATS scoring, CV merge, retrieval, language detection, truth check, folders. |
| [UI_SPEC.md](UI_SPEC.md) | Views, interactions, PDF design tokens, themes, icons. |
| [NFR.md](NFR.md) | Reliability, privacy, security, responsible AI, performance, portability, accessibility, observability. |
| [adr/](adr/README.md) | Why the architecture is the way it is. |
| [TRACEABILITY.md](TRACEABILITY.md) | Requirement → code → tests. |

## Workflow for a change

```mermaid
flowchart LR
  A[Issue] --> B[Spec change<br/>SPEC / AI_CONTRACTS / ADR] --> C[Review spec] --> D[Tests first<br/>unit · e2e · golden · eval case] --> E[Code + prompts] --> F[CI: build check, unit, evals, e2e] --> G[PR review<br/>with requirement IDs] --> H[Merge to main<br/>deploy: Vercel + Claude artifact]
```

1. Write or update the requirement (new ID, acceptance criteria). For AI behaviour, update the contract and, if needed, add an eval case.
2. Add or adjust tests that express the acceptance criteria; they fail first.
3. Implement. Reference requirement IDs in commit messages and code comments where it helps.
4. Update [TRACEABILITY.md](TRACEABILITY.md) and the [CHANGELOG](../CHANGELOG.md).

## Rebuilding the app from the spec

A complete re-implementation needs, in this order: DATA_MODEL (shapes and documents) → DOMAIN_RULES (pure functions, testable on their own) → AI_CONTRACTS + `prompts/` (copy the templates as they are) → ARCHITECTURE (runtime modes, storage, AI access) → SPEC features → UI_SPEC. The unit tests, golden prompts, e2e suite and evals then show whether the rebuild behaves the same.
