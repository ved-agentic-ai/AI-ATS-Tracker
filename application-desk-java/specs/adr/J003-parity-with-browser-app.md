# ADR-J003: Parity with the browser app proven by golden tests

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Two implementations of one spec drift unless something checks them. ATS scores, retrieval and prompts must be the same in both, or users get different results depending on the client.

## Decision

Record golden outputs from the JavaScript implementation (scripts/record-parity-golden.mjs, ApplicationDesk/tests/unit/golden) and require the Java port to reproduce them exactly: ATS scores and keyword lists, CV text, chunks, BM25 rankings and every prompt byte for byte.

## Consequences

- + Strong, automatic evidence of behavioural equivalence.
- + Floating-point order and JS string semantics were matched deliberately (e.g. 2.2 literal in BM25, JS-style number printing).
- − A deliberate behaviour change must be made in both runtimes and the goldens re-recorded.
