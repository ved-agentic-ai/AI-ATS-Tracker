# ADR-J009: RAGAS metrics implemented in Java with versioned judge prompts

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

RAGAS is a Python library. Running it would add a Python runtime to the service, a second model client, and judge prompts outside our versioning and tracing.

## Decision

Implement the four core RAGAS metrics (faithfulness, answer relevancy, context precision, context recall) in `RagasEvaluator`, with judge prompts as versioned templates (`eval.*`) and JSON contracts, executed through `AiGateway`. Keep the definitions faithful to RAGAS so numbers are comparable in spirit; exporting (question, contexts, answer, reference) rows to the Python library remains possible for cross-checking.

## Consequences

- One runtime, one model client, every judge call traced and contract-checked; metric math unit-tested with a scripted judge.
- Judge quality depends on the connected model; reports record the model and prompt versions so runs are comparable.
- Not byte-identical to the Python library's prompts; documented as "RAGAS-style".
