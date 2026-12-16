# Non-functional requirements

| ID | Quality | Requirement | How it is checked |
|---|---|---|---|
| NFR-REL-01 | Reliability | Every view renders with no script errors in Chromium; every feature works with the fake Claude runtime. | e2e `test_boot_all_views_without_errors` and the rest of `tests/e2e` |
| NFR-REL-02 | Reliability | No data loss: each change is written to IndexedDB at once and to the cloud within ~1 s; a failed write is retried once and then shown. | `Store` design (ARCHITECTURE §6), e2e reload test |
| NFR-PRIV-01 | Privacy | API keys never leave the browser except to the chosen provider; never stored in documents or backups. | Code review checklist; `DATA_MODEL` rules |
| NFR-PRIV-02 | Privacy | Data is per user: in Claude mode documents live under the viewer's own user id; a shared link shows a colleague an empty desk, not the owner's data. | Platform `db` per-user paths |
| NFR-PRIV-03 | Privacy | Test fixtures and examples use fictional people only. | Review |
| NFR-SEC-01 | Security | All user and AI text is inserted with `textContent` (the `h()` helper), never as HTML, except fixed SVG icon markup. | Review; grep for `innerHTML` |
| NFR-SEC-02 | Security | Self-hosted calls go only to the provider's documented base URL or the custom URL the user typed. | `PROVIDERS` |
| NFR-TRUTH-01 | Responsible AI | Generated documents state only facts present in the master CV, candidate notes or confirmed project notes. | Truth rules in every generation prompt (golden test), `mergeCV` rules, truth check, live evals |
| NFR-PERF-01 | Performance | App shell interactive in < 1.5 s on a laptop (single 280 KB file, libraries lazy-loaded). Generation runs its AI calls in parallel. | Manual; Lighthouse |
| NFR-PERF-02 | Performance | Prompts stay within budget: postings truncated per contract, retrieval capped by characters. | AI_CONTRACTS §3; eval prompt-size check |
| NFR-PORT-01 | Portability | The same `index.html` runs as a Claude artifact, on any static host and from disk. | e2e runs from `file://`; manual on Vercel |
| NFR-A11Y-01 | Accessibility | Keyboard reachable, visible focus, labelled controls, colour contrast ≥ 4.5:1 for text in every theme, respects reduced motion. | Manual audit per theme |
| NFR-MAINT-01 | Maintainability | Build is reproducible and dependency-free; CI fails if `index.html` is stale; prompts change only with a version bump and golden update. | `npm run build:check`, golden prompt tests |
| NFR-OBS-01 | Observability | Each AI call is traced with prompt id@version, duration, size and contract issues. | Settings → AI activity; unit test |
