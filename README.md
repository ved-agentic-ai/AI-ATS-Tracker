# AI ATS Tracker

**New here or confused? Read [START_HERE.md](START_HERE.md) first**: what runs where, which branch has what, how to run it, and where your data goes.

| Folder | What |
|---|---|
| [`ApplicationDesk/`](ApplicationDesk) | **Application Desk**, the current app: tailored CVs and cover letters, fit check, recruiter replies, RAG chat. Spec-driven; start at [`ApplicationDesk/specs/README.md`](ApplicationDesk/specs/README.md). Deployed by Vercel (`vercel.json`) and as a Claude artifact. |
| [`application-desk-java/`](application-desk-java) | **Java / Spring Boot service**: same spec and prompts, hexagonal architecture, RAG, Claude Code / API-key models, PostgreSQL, Docker, AWS-ready. Start at [`application-desk-java/README.md`](application-desk-java/README.md). |
| `src/`, `index.html`, `vite.config.js` | The first React + Vite prototype (kept for reference). |
| `.github/` | CI (build check, unit tests, offline evals, end-to-end tests, Java `mvn verify` and image build) and PR / issue templates. |
