# ADR-J005: Local Claude login through the Claude Code CLI, asked first

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Users with a Claude subscription but no API key want to use their own account locally. The Claude Code CLI is authenticated per OS user and has a non-interactive print mode with JSON output.

## Decision

A ClaudeCodeCliModel adapter runs `claude -p --output-format json` in an empty temp directory with a timeout. The service detects the CLI and, by default, the UI asks the user before connecting (`auto-connect: ask`); `always` and `never` are configurable. Not used in the cloud profile.

## Consequences

- + No key handling for local users; uses their existing account and limits.
- − Process start per call (slower than HTTP); single-prompt mode, so chats are flattened into a transcript.
- − Depends on the CLI's output format; isolated in one adapter with its own tests.
