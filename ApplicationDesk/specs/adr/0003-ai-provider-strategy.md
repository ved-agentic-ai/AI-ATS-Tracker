# ADR-0003: Claude account inside claude.ai, bring-your-own-key outside

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

Inside claude.ai the artifact cannot call other hosts (CSP) but can use the viewer's Claude account. Self-hosters want to choose their provider.

## Decision

An `AI` facade with two modes. *claude*: the `sample` capability. *key*: a provider strategy (`PROVIDERS`) for the Anthropic Messages API and any OpenAI-compatible endpoint (OpenAI, Gemini, OpenRouter, Ollama/LM Studio/Groq via custom URL), with streaming. All feature code goes through `AIService`.

## Consequences

- + No server and no shared key: each user pays for and controls their own usage.
- + Adding a provider is one entry.
- − Keys sit in the browser's localStorage; acceptable for a personal tool, documented in NFR-PRIV-01.
- − Browser-direct calls need providers that allow CORS.

## Later

If the app ever serves many users, add a small proxy that holds keys server-side.
