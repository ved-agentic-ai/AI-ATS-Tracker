# Data model

All data is stored as JSON documents keyed by id. The same documents live in the Claude cloud (`data/users/<userId>/<id>`), in the IndexedDB mirror (database `application-desk`, store `docs`) and in backups. Formal JSON Schemas are in [`schemas/data/`](schemas/data) and [`schemas/ai/cv.schema.json`](schemas/ai/cv.schema.json).

```mermaid
erDiagram
  MASTER ||--o{ JOB : "tailored from"
  PROJECT }o--o{ JOB : "evidence for (retrieval)"
  JOB ||--o{ REPLY : has
  JOB ||--o{ CHAT_MSG : has
  JOB ||--o{ SCORE_LOG : has
  JOB ||--o| FIT : has
  HISTORY ||--o{ CHAT_MSG : has
  PREFS ||--o| JOB : "activeJobId"
```

## Documents

| Id | Schema | Content |
|---|---|---|
| `master` | [master](schemas/data/master.schema.json) | `cv` (CV), `letterFacts` (candidate notes), `styleLetter` (legacy example text), `letter` (master cover letter). |
| `prefs` | [prefs](schemas/data/prefs.schema.json) | `activeJobId`, `folderOrder` (company keys), `collapsed` (key → bool), `theme`. |
| `history` | — | `{ messages: [{ role, content, at }] }`, the *Ask your history* chat; capped at 200 messages. |
| `job-<id>` | [job](schemas/data/job.schema.json) | One application: posting, tailored `cv` and `letter`, `fit`, `replies`, `replyDraft`, `chat`, `scoreLog`, `improve`/`improveL` (suggestions), `postLang`/`postingEn`, `status`, `order`, `prompts` (id@version used). |
| `pf-<id>` | [project](schemas/data/project.schema.json) | One knowledge-base entry: `title`, `summary`, `data` (imported JSON object or text), `use` (in retrieval or not), `order`, `addedAt`. |

## Shapes

**CV** (`schemas/ai/cv.schema.json`): `name`, `title`, `contacts[{label,value}]`, `summary`, `experience[{role, company, dates, location, blurb, bullets[]}]`, `liveProjects{title, intro, tech, links[]} | null`, `projects[{name, client, tech, bullets[]}]`, `skills[{category, items}]`, `certifications[{name, issuer, date}]`, `education[{degree, school}]`, `languages[{name, level}]`. `normCV()` fills every missing array, so code can rely on the shape.

**Letter**: `date`, `toLabel`, `toLine`, `re`, `salutation`, `paragraphs[]`, `closing`. Paragraphs may start with a bold label (`**Label.**`). `normLetter()` fills defaults.

**Fit** (output of `normFit`): `verdict`, `score` (0–100, rounded and clamped), `summary`, `requirements[{requirement, type: must|nice, status: met|partial|missing, evidence}]`, `fits[{point, evidence}]`, `gaps[{point, severity, suggestion, answer}]`, `questions[]`, `dealbreakers[]`, `at`, `note`.

**Reply**: `{ from: "me"|"them", name?, at, text }`. **Chat message**: `{ role: "user"|"assistant", content, at }`. **Score log entry**: `{ kind: "cv"|"letter", before, after, label, at }` (last 30 kept).

## Rules

- Ids are created with `uid()` (time + random, base 36). Jobs: `job-…`; projects: `pf-` + the imported id (sanitised) or a uid.
- Company folders are derived, not stored: key = company lower-cased with collapsed spaces (`~none` when empty). Order lives in `prefs.folderOrder`; application order in `job.order`.
- A document is at most 256 KB in the cloud (platform limit); the save state shows an error if a write is refused.
- **Versioning:** backups carry `version: 2`. A change to a stored shape needs a migration in `applyDocs()` and a new version number; old backups must still restore.
- **Privacy:** no API key, token or secret is ever written to a document. Keys live only in `localStorage["application-desk-ai"]` of the browser that entered them.

## Browser keys

| Key | Where | Content |
|---|---|---|
| `application-desk-ai` | localStorage | `{ provider, key, model, baseUrl }` (self-hosted mode only) |
| `application-desk-theme` | localStorage | Theme id, applied before first paint |
| `application-desk-v1` | localStorage | Legacy v1 data, migrated once into IndexedDB |
