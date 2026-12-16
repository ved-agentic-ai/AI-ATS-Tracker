# ADR-0005: Prompts as versioned templates with golden tests

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

Prompts were string concatenations spread through the code. Changes were invisible in review, untested and untraceable to a generated document.

## Decision

Every prompt is a Markdown template in `prompts/` with `id`, `version`, `output` and `schema`. Code renders prompts only through `renderPrompt` and calls the model only through `AIService`. Golden snapshots freeze the exact text; a change needs a version bump and a reviewed snapshot update. Each application stores the prompt versions it was made with.

## Consequences

- + Prompt changes are reviewable diffs with a version history.
- + Output contracts (JSON Schema) are explicit and checked on every call.
- + The migration was proven safe: rendered prompts are byte-identical to the old strings.
- − One more build step (compile templates).

## Later

Add A/B comparison of two versions in `evals/`.
