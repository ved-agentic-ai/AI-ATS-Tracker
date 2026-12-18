# ADR-J001: Hexagonal architecture (ports and adapters)

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

The service must support several model providers (including a local CLI), two databases and later a cloud identity provider, and its business rules must be provably identical to the browser app's.

## Decision

Organise code as domain → application (use cases, ports) → adapters, with a composition root. Enforce the dependency rule with ArchUnit.

## Consequences

- + Providers, databases and identity are replaceable without touching business code.
- + The core is unit-testable without Spring (41 tests run as plain JUnit).
- − More interfaces and wiring than a layered CRUD app; justified by the number of integrations.
