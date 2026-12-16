# ADR-0007: Layered truth guardrails for generated documents

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

A tailored CV that invents a skill or a number can cost the candidate the job or worse. A prompt instruction alone is not enough.

## Decision

Four layers: (1) truth rules in every generation prompt; (2) the model may only rewrite bullets by index, and `mergeCV` keeps employers, roles and dates; (3) unconfirmed project notes never reach a prompt; (4) a truth check flags bold terms and numbers the evidence lacks, before the candidate sends anything.

## Consequences

- + Defence in depth, testable at each layer.
- − The truth check is lexical: rewording can hide a new claim, and true synonyms can be flagged. It informs, it does not block.

## Later

Add an LLM-as-judge faithfulness check to the live evals.
