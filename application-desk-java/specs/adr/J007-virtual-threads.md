# ADR-J007: Virtual threads for model calls

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Generation makes up to four model calls that each take seconds and mostly wait on the network.

## Decision

Run them with CompletableFuture on a virtual-thread-per-task executor; enable virtual threads for request handling.

## Consequences

- + Latency = slowest call; thousands of concurrent waits are cheap.
- − Pinning on synchronized blocks must be avoided in adapters (none used on the call path).
