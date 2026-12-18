# ADR-J004: Prompts and contracts shared with the browser app

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Copying prompt files into the Java module would let the two runtimes drift.

## Decision

Maven adds ApplicationDesk/prompts and ApplicationDesk/specs/schemas/ai to the classpath at build time. The Docker build uses the repository root as context for the same reason.

## Consequences

- + One edit, one version bump, both runtimes.
- − The Java module is not buildable outside the repository (acceptable: it is a monorepo).
