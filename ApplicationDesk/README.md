# Application Desk

Your job-application workspace: paste a job posting and Claude writes an ATS-friendly CV and cover letter, checks how well you fit, drafts replies to recruiters, and answers questions about any application — using your own project notes as evidence.

To run it you need only this one `index.html` file: no server, no install. Developers edit the sources in `src/` and `prompts/` and rebuild it (see *For developers* below).

## Two ways to run it

**1. Inside Claude (your account)**
Open https://claude.ai/artifact/GqAz9Ra9zQ1XSAyeZjFgc9 — it uses your Claude account automatically and saves to your account, with a copy in the browser.

**2. Self-hosted (anyone, no Claude subscription needed)**
- Open `index.html` in a browser, or put it on any static host:
  - **Vercel:** `npx vercel deploy` in this folder (or drag the folder onto vercel.com/new).
  - **Netlify:** drag the folder onto app.netlify.com/drop.
  - **GitHub Pages:** push this folder to a repo and turn on Pages.
- The app opens on **Settings → AI model connection**. Pick a provider, paste a key, type the model name, click **Save**, then **Test connection**:

| Provider | Where to get a key | Model name |
|---|---|---|
| Anthropic (Claude API) | console.anthropic.com | `claude-sonnet-5-5` (preset) |
| OpenAI | platform.openai.com/api-keys | the model name OpenAI lists |
| Google Gemini | aistudio.google.com/apikey | the Gemini model name |
| OpenRouter | openrouter.ai/keys | any model id on OpenRouter |
| Other OpenAI-compatible | — | set Base URL, e.g. `http://localhost:11434/v1` for Ollama (start it with `OLLAMA_ORIGINS=*`) |

- The key stays in that browser only and is sent only to the provider chosen.
- Data is saved in the browser (IndexedDB). Use **Settings → Download full backup** regularly.

## Moving your data

- In either version: **Settings → Download full backup** gives one JSON file with everything (master CV, applications, CVs, letters, fit checks, replies, chats, projects, history).
- **Settings → Restore from backup** loads it into the other version.

## Sections

- **New application** – paste a posting; get a tailored CV, cover letter and fit check.
- **Applications** / **Companies** (side panel) – every application grouped by company; reorder, rename, collapse, delete.
- Inside an application: **CV** (section editor, ATS score, suggestions, automatic improvement), **Cover letter**, **Fit check** (what fits, gaps with your answers), **Replies** (paste their message, get or refine your reply), **Chat**, **Posting and match**.
- **Replies** – all recruiter conversations in one inbox.
- **Ask your history** – ask anything about past applications, messages, chats and projects.
- **My work and projects** – import project notes as JSON or text; Claude uses them as evidence.
- **Master CV and letter** – your master CV and master cover letter; every new application starts from them.
- **Settings** – Claude connection, backups.

Downloads: PDF, Word (.docx), OpenDocument (.odt, self-hosted only) and plain text.

## For developers

The app is specified before it is coded. Start with [`specs/README.md`](specs/README.md).

```
ApplicationDesk/
  index.html            built app (commit it; Vercel and Claude serve this file)
  build.manifest.json   load order of the sources
  src/                  sources by layer: config, shared, state, storage, ai, domain, export, services, features, ui, app
  prompts/              every AI prompt as a versioned template (id, version, output schema)
  specs/                product spec, architecture, data model, AI contracts, domain rules, UI, NFRs, ADRs, JSON schemas
  tests/unit            node:test unit, contract and golden-prompt tests
  tests/e2e             Playwright end-to-end suite with a fake Claude runtime
  evals/                labelled cases + offline and live evaluation runner
  scripts/              build and golden-snapshot tools
```

| Command | What it does |
|---|---|
| `npm run build` | Build `index.html` from `src/` and `prompts/` (no dependencies) |
| `npm test` | Build check + unit tests + offline evals (what CI runs first) |
| `npm run test:e2e` | End-to-end suite (`pip install -r tests/requirements.txt && python -m playwright install chromium`) |
| `npm run eval:live` | Evaluate prompts against a real model (`ANTHROPIC_API_KEY` or `OPENAI_API_KEY`) |
| `npm run golden:prompts` | Re-record prompt snapshots after an intentional prompt change |

How we work (branches, commits, reviews, releases) is in [`CONTRIBUTING.md`](CONTRIBUTING.md); engineering notes, SOLID and design patterns are in [`docs/ENGINEERING.md`](docs/ENGINEERING.md).

