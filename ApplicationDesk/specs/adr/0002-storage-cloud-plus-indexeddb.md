# ADR-0002: Store documents in the Claude account with an IndexedDB mirror

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

Work must never be lost (the first version of the app was lost with an account change). Inside Claude, a per-user document store is available; outside Claude there is no backend.

## Decision

Use a repository (`Store`) with two back ends: per-user cloud documents when the `db` and `user` capabilities exist, IndexedDB otherwise. Always mirror every write to IndexedDB. Offer a full JSON backup and restore that works in both modes.

## Consequences

- + Data survives reloads, devices (cloud) and outages (mirror).
- + Same documents and backup format everywhere.
- − Two copies can diverge if the cloud write fails; the save state makes failures visible and retries once.
- − 256 KB per document limit in the cloud.

## Later

Add a conflict check (updatedAt) if multi-device editing becomes common.
