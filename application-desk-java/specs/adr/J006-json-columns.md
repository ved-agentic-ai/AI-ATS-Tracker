# ADR-J006: Relational tables with JSON text columns for nested values

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Applications contain nested, evolving structures (CV, letter, fit, messages). The browser app stores them as documents.

## Decision

Store scalar fields used for filtering and sorting as columns and nested value objects as JSON text (TEXT, portable across H2 and PostgreSQL). Switch to PostgreSQL jsonb when querying inside documents becomes necessary.

## Consequences

- + Schema stays stable as prompts evolve; same shapes as the browser app's documents and backups.
- − No SQL querying inside nested values yet.
