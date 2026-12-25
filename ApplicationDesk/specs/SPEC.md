# Application Desk: product specification

| | |
|---|---|
| Status | Approved, implemented in v2.0.0 |
| Owner | Ved Tripathi |
| Last updated | 2026-12-16 |
| Related | [ARCHITECTURE](ARCHITECTURE.md) · [DATA_MODEL](DATA_MODEL.md) · [AI_CONTRACTS](AI_CONTRACTS.md) · [DOMAIN_RULES](DOMAIN_RULES.md) · [UI_SPEC](UI_SPEC.md) · [NFR](NFR.md) · [TRACEABILITY](TRACEABILITY.md) |

This document says **what** the app must do and **how we know it does it**. Every requirement has an ID (`F-…` for features, `NFR-…` for qualities). Code comments, tests and pull requests refer to these IDs; [TRACEABILITY.md](TRACEABILITY.md) maps each one to its code and tests. The spec is the source of truth: change the spec first, then the code.

## 1. Problem and goal

Job seekers in the Nordics send many applications. Each one needs a CV and cover letter tailored to the posting, passed through applicant-tracking systems (ATS), and followed up with recruiters. Doing this by hand is slow; doing it with a general chatbot loses context, invents facts and keeps nothing.

**Goal:** one workspace where a candidate pastes a job posting and gets, in about a minute, a truthful ATS-friendly CV and cover letter in their own design, a requirement-by-requirement fit check, and a place to track the application, the recruiter conversation and everything learned along the way.

**Non-goals (v2):** auto-applying to jobs, scraping job boards, multi-user teams, server-side accounts, payments.

## 2. Users

| Persona | Need |
|---|---|
| **Candidate (primary)** | Tailored, truthful documents fast; track many applications; answer recruiters well. |
| **Self-hoster** | Run the same app outside Claude with their own model key and keep data in their browser. |
| **Reviewer / colleague** | Open a shared link and see how the app works. |

## 3. Runtime modes

| Mode | Where | AI | Storage |
|---|---|---|---|
| **Claude** | Inside claude.ai as an artifact | The viewer's Claude account (`window.claude` *sample* capability) | Per-user cloud documents (*db* capability) + IndexedDB mirror |
| **Self-hosted** | Any static host or a local file | User's API key: Anthropic, OpenAI, Gemini, OpenRouter or any OpenAI-compatible URL | IndexedDB in the browser |

The same `index.html` runs in both modes and detects which one it is in at start-up (F-AI-01, F-DATA-01).

## 4. Functional requirements

Priority: **M** must, **S** should, **C** could. Each acceptance criterion is testable.

### 4.1 Master profile

**F-MASTER-01 (M) Master CV and master cover letter.** The candidate keeps one master CV (header, contacts, summary, experience with bullets, live projects, selected projects, skills, certifications, education, languages) and one master cover letter, edited section by section with a live PDF preview.
- Given an empty master, when the app opens without a view in the URL, then it opens the Master CV view.
- Given a master CV, when the candidate opens the *Cover letter* tab, then a master letter is shown (seeded from candidate notes if none exists) and can be previewed and downloaded.
- Text wrapped in `**double asterisks**` is bold in every export.

**F-MASTER-02 (S) Import a CV.** The candidate imports a PDF, Word or text CV; the AI converts it to the CV shape faithfully (prompt `cv.import`) and the candidate reviews it before it replaces the master.

**F-MASTER-03 (M) Candidate notes.** Free-text facts (location, notice period, preferences) used in letters, replies and chat; never shown as CV content.

### 4.2 Knowledge base: My work and projects

**F-WORK-01 (M) Import project notes.** The candidate imports JSON (an object, an array, or `{ projects: [...] }`) or plain text; each project becomes a document, can be edited, deleted, reordered, exported and switched off from retrieval.
- Fields named `toConfirm` and `id` are never sent to the AI.

**F-GEN-02 (M) Retrieval-augmented generation.** CV, letter, fit, gap answers, replies, improvement suggestions and chats include the most relevant project chunks (BM25, see DOMAIN_RULES §3) as evidence, inside a block that tells the model to use only those facts.

### 4.3 Applications

**F-GEN-01 (M) Generate an application.** The candidate pastes a posting (and optionally its URL) and presses *Generate CV, cover letter and fit check*.
- The tailored CV, cover letter and fit check are requested in parallel; progress shows each step.
- The result is saved as a new application with company, role, location and hiring manager taken from the letter answer.
- The tailored CV keeps every employer, title and date of the master (merge rules, DOMAIN_RULES §2); only title, summary, bullets and ordering change.
- The candidate can stop the generation; nothing is saved then.
- Each application records the prompt versions used (`prompts`).

**F-ORG-01 (M) Company folders.** The side panel groups applications by company (case- and space-insensitive). Folders expand and collapse, can be renamed, reordered by drag and drop or menu, and deleted with confirmation. Applications inside can be reordered and deleted.

**F-ORG-02 (M) Status tracking.** Each application has a status: Draft, Applied, Interview, Offer, Closed. The Applications view lists all of them with search, status filter, score rings and a summary strip.

**F-EDIT-01 (M) Section-wise editing.** Tailored CVs and letters are edited section by section (same editors as the master), with live PDF preview, then downloaded.

**F-EDIT-02 (S) Revise with the AI.** A free-text instruction revises the CV or letter; the previous version can be restored with *Undo*.

### 4.4 ATS scores and improvement

**F-ATS-01 (M) CV score.** Every application shows a 0–100 CV ATS score computed locally (DOMAIN_RULES §1), with matched and missing keywords highlighted in the posting.

**F-ATS-02 (M) Cover-letter score.** The letter shows its own keyword score (0–100) against the same posting.

**F-ATS-03 (M) Improve with before → after.** *Get suggestions* returns 3–7 evidence-backed changes plus keywords that can and cannot honestly be added (prompt `improve.suggest`). Applying a suggestion or *Improve score automatically* rewrites the document and records `{kind, before, after, label}` in the score log; the panel shows before → after with the delta and keeps a history.

**F-ATS-04 (S) Truth check.** The CV tab lists bold terms and numbers in the tailored CV that appear neither in the master CV nor in the project notes, so the candidate can remove anything untrue.

### 4.5 Fit check

**F-FIT-01 (M) Requirement-by-requirement fit.** The fit check lists every requirement of the posting (must/nice, met/partial/missing, evidence), a verdict (strong/good/partial/weak), a 0–100 score, what fits, gaps with severity and a suggestion, questions to ask and possible dealbreakers.

**F-FIT-02 (M) Gap answers.** For each gap the candidate can write an answer or ask the AI for an honest 60–110-word first-person answer; answers are kept when the fit check is re-run and are used in replies and chats.

### 4.6 Postings in any language

**F-LANG-01 (M)** When a posting is not in English, the app detects it locally, asks for a faithful English translation in parallel with generation, shows *English / Original / Side by side*, and scores ATS against the English text. Documents are written in English.

### 4.7 Recruiter replies

**F-REP-01 (M)** Each application has a conversation: the candidate pastes recruiter messages, asks for a suggested reply or a refinement of their own draft (prompt `reply.draft`), copies it, and marks it as sent. A global Replies view lists all conversations by last activity.

### 4.8 Chat

**F-CHAT-01 (M) Per-application chat** about the job, fit, documents, interview preparation and replies, using that application and the project notes.

**F-CHAT-02 (M) Ask your history.** A chat over all applications, replies, chats and projects: each question retrieves the most relevant records (BM25 over all of them) and the answer cites role, company and date.

### 4.9 Export

**F-EXP-01 (M)** PDF in the Application Desk design (UI_SPEC §4), previewed before download.
**F-EXP-02 (M)** Word (.docx).
**F-EXP-03 (M)** Plain text (.txt).
**F-EXP-04 (S)** OpenDocument (.odt), self-hosted only (the Claude viewer cannot save .odt).

### 4.10 Data

**F-DATA-01 (M) Never lose work.** Every change is saved immediately: to the user's Claude account (debounced 700 ms, one retry on transient errors) and to an IndexedDB mirror. If the cloud is unreachable at start, the mirror is used. The side panel shows the save state.
**F-DATA-02 (M) Backup and restore.** One JSON file with every document (schema `specs/schemas/data/backup.schema.json`); restore merges into what is there and works in both modes.
**F-DATA-03 (S) Download the app.** Inside Claude, Settings offers a clean copy of the app's own HTML for self-hosting.
**F-EXP-UNICODE (S) Every character in PDFs.** A CV or letter with characters the standard PDF font lacks (Polish ł, Czech ř, Greek, Cyrillic, …) embeds Liberation Sans (SIL OFL, same widths as Helvetica, so layout and page breaks are unchanged) and prints every character exactly; copied PDF text reads as typed. PDFs with only Western European text are unchanged (no embedded font). If the font files can't be loaded, the PDF uses the closest letters (never "?") and the download dialog says so. The Java service's PDF writer does the same.
**F-REPLY-TONE (S) Reply tone.** The reply box has a Tone dropdown (Default, Humble, Polite, Professional, Warm and friendly, Confident, Enthusiastic, Formal, Short and direct, Grateful), remembered per application, used by both Suggest a reply and Refine my draft. Refine my draft is enabled as soon as the user types a draft.
**F-ATS-MULTI (S) Apply several suggestions.** Improvement suggestions have checkboxes, "Select all" and "Apply selected (n)": the chosen ones are applied in one revision. Applied suggestions stay in the list, marked (check mark, "Applied" tag, time) and cannot be applied twice; Undo un-marks them. The suggestions section is collapsible.
**F-CV-LAYOUT (S) CV page layout.** The CV tab has a collapsible Page layout panel with the page count, "Let sections continue on the next page" (removes big empty gaps), "Tighter top and bottom margins", and "Fit to 1/2/3 pages", which applies the smallest layout change that fits and never changes words. Layout is stored on the CV (`cv.layout`), so preview and every export agree; Undo restores it. Defaults render exactly as before.
**F-CHAT-EDIT (S) Change documents from chat.** In an application's chat, a message that asks to change the CV, the cover letter or the CV's layout ("page 2 has a big gap, fix it", "fit the CV on 2 pages", "make the summary shorter") is carried out: layout changes first, content shortened only if layout is not enough; content edits keep the truth rules. The reply says what changed (ATS before → after, page count) and offers Undo and a link to the document. Questions are answered as before, with no extra AI call.
**F-STATUS-NOTE (S) Status notes.** Changing an application's status (Draft, Applied, Interview, Offer, Closed) logs the change and opens an optional note dialog with a hint for that status (e.g. why it was closed). Skip keeps the change without a note. The application page shows the latest status with its note and the full history, where notes can be added or edited later; the Applications list shows the latest note.
**F-JOB-DOCS (S) Employer documents.** On a new application and on any existing one, the user can attach up to 5 documents the employer shared (PDF, Word .docx, .txt, .md; text is extracted in the browser, files are not kept). Their text is given to every AI step as reference next to the posting, under a heading that says it describes the employer, never the candidate: CV tailoring and revisions, cover letter, fit check and gap answers, replies, suggestions and chat; they are also searchable in Ask your history. Each document shows its role: **Job posting** or **Reference**. Checking "This is the job posting" on one document (only one at a time) puts its text in the posting, labels the posting field with the document's name, and keeps it out of the reference section; unchecking puts back what the posting field held before unless it was edited. Reference documents can be marked "Count in ATS score" (off by default, so the score stays a match against the posting). With no posting pasted, the first document is marked as the posting when generating.
**F-STORE-02 (S) Storage always visible.** The header shows on every screen where the work is kept (Claude account, this browser, this computer, temporary, server database), amber when it would be lost. With the service on a laptop, Settings → Storage switches between a permanent database file on this computer (default) and temporary memory; the service restarts to apply it and the page reloads. Storage set by server configuration is shown but not switchable.
**F-STORE-01 (S) Service storage.** When the page is served by the Application Desk service (it carries `<meta name="appdesk-server">`), documents are saved to the service (`/api/documents`, scoped to the signed-in user) instead of the Claude account; the IndexedDB mirror, save states and backup work the same. Without the marker nothing changes.

### 4.11 AI connection

**F-AI-01 (M)** Outside Claude the candidate chooses a provider, enters a key, model and (for custom) a base URL, saves and tests the connection. Keys stay in this browser's localStorage and are sent only to the chosen provider. Inside Claude the key fields are visible but disabled, with an explanation and the *Download the app* button.
**F-AI-03 (S) Service model.** When served by the service, model calls go to `/api/ai/complete` with the prompt id, and the service runs them on its connected model (traced as id@version). On first visit with nothing connected and Claude Code installed on the service's machine, the app asks *"Claude Code was found on this computer. Connect?"* and connects only on yes. Settings names the service's model and keeps the option of a key in this browser.
**F-AI-02 (S) AI activity.** Settings lists the last model calls of the session: prompt id@version, time, duration, prompt size and contract issues.

### 4.12 Appearance

**F-THEME-01 (M)** Seven themes (Nordic default, Ocean, Sakura, Sunset, Aurora, Midnight, Graphite), switchable from the top bar, the side-panel palette and Settings; the choice is saved in preferences and restored on load. PDFs keep their own design regardless of theme.

## 5. Out of scope / future

- Calendar reminders for follow-ups (C).
- Embedding-based retrieval alongside BM25 (C), see ADR-0004.
- Multi-language document output (C).

## 6. Glossary

| Term | Meaning |
|---|---|
| Posting | The job advertisement text the candidate pastes. |
| Master | The candidate's master CV, letter and notes. |
| Application | One posting with its tailored CV, letter, fit, replies and chat (`job-*` document). |
| Knowledge base | The candidate's project notes (`pf-*` documents) used as evidence. |
| Truth rules | The no-invention rules every generation prompt carries (`prompts/rules.truth.md`). |
