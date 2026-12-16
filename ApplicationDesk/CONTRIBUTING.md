# Contributing

## Branches

- `main` is always releasable and deployed (Vercel serves `ApplicationDesk/`).
- Work on short-lived branches: `feature/<topic>`, `fix/<topic>`, `docs/<topic>`, `refactor/<topic>`.
- Open a pull request into `main`; merge after CI is green and the checklist is done.

## Commits

[Conventional Commits](https://www.conventionalcommits.org/): `type(scope): summary`, for example
`feat(fit): show requirement checklist (F-FIT-01)` or `fix(storage): retry once on unavailable (F-DATA-01)`.
Types: `feat`, `fix`, `refactor`, `test`, `docs`, `ci`, `chore`, `perf`. Mention requirement IDs.

## Definition of done

1. The requirement exists in `specs/SPEC.md` (or `NFR.md`) with acceptance criteria.
2. Tests express it: unit for rules, e2e for user flows, golden snapshot for prompt text, eval case for AI quality.
3. `npm run build` was run and `index.html` is committed.
4. `npm test` and `npm run test:e2e` pass locally; CI is green.
5. `specs/TRACEABILITY.md` and `CHANGELOG.md` are updated.
6. No secrets, keys or real personal data in code, fixtures or commits.

## Changing a prompt

Edit `prompts/<id>.md`, bump `version`, run `npm run golden:prompts`, run `npm run eval` (and `npm run eval:live` if you have a key), and put the before/after numbers in the PR. See `specs/AI_CONTRACTS.md` §1.

## Releasing

1. Move the *Unreleased* entries in `CHANGELOG.md` under a new version (semantic versioning: breaking data change → major, feature → minor, fix → patch).
2. Bump `version` in `package.json`, merge to `main`, tag `vX.Y.Z`.
3. Publish the same `index.html` to the Claude artifact.
