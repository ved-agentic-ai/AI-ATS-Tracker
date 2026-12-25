# ADR-J002: No framework annotations in domain and application

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Annotating services with @Service/@Transactional is convenient but ties use cases to Spring and makes them harder to test and to port.

## Decision

Domain and application classes are plain Java; CoreConfig creates them as beans. Transactions live in the persistence adapters (one aggregate per transaction).

## Consequences

- + Use cases run in tests with in-memory ports and a scripted model in milliseconds.
- + The same core could run in AWS Lambda or a CLI.
- − Wiring is explicit (CoreConfig is long), which is also its documentation.
