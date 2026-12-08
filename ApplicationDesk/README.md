# Application Desk

Your job-application workspace: paste a job posting and Claude writes an ATS-friendly CV and cover letter, checks how well you fit, drafts replies to recruiters, and answers questions about any application — using your own project notes as evidence.

The whole app is this one `index.html` file. No server, no build step.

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
