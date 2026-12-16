# ADR-0006: Plain JavaScript, a single state object and full re-render

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

The app has about 3 000 lines and one user at a time. A virtual-DOM framework would add a build step that conflicts with ADR-0001.

## Decision

Keep one state object `S`, small DOM builder `h()`, and re-render the current view after each change. Use patterns where they pay off (Strategy for providers, Repository for storage, Facade for AI, Factory for exporters, Memento for undo).

## Consequences

- + Simple mental model; no framework upgrades.
- − Re-rendering a whole view can lose focus in edge cases; editors patch in place where needed.

## Later

Introduce small reactive stores per feature if views grow.
