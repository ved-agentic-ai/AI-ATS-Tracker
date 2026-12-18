# ADR-J011: One UI for every host, switched by a service bridge

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Phase 3 needed a product UI on the service. Options: (a) a second front end (React/Thymeleaf) on the REST API, or (b) the existing browser app, which already has every feature and a tested e2e suite, talking to the service.

## Decision

Serve the built `ApplicationDesk/index.html` unchanged at `/`, adding one tag, `<meta name="appdesk-server">`. When that tag is present and no Claude runtime exists, `service-bridge.js` (first file of the app bundle) installs a `window.claude` with the same three capabilities the app already uses inside claude.ai: `db` → `/api/documents`, `user` → `/api/me`, `sample` → `/api/ai/complete`. `AIService` records the prompt id so the service traces calls as id@version. The bridge asks before connecting the Claude Code login.

## Consequences

- One UI to maintain and test; every existing feature works on the service on day one; the claude.ai, Vercel and file:// modes are untouched (an e2e test checks the bridge stays off without the marker).
- The browser keeps rendering prompts, so the service relays them (with limits) rather than running its own generation flow for UI calls; the REST use cases remain for API clients and the service's own RAG.
- Documents are stored as the app writes them (`user_document`), separate from the service's relational `job_application` rows. Unifying the two stores is a later migration.
