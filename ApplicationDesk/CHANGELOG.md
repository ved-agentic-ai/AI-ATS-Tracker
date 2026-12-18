# Changelog

All notable changes to Application Desk. Format: [Keep a Changelog](https://keepachangelog.com/); versions follow [Semantic Versioning](https://semver.org/).

## [2.1.0] - 2026-12-18

### Added
- Reply tone dropdown (Humble, Polite, Professional, Warm, Confident…), remembered per application (F-REPLY-TONE; `reply.draft` v2, default prompt unchanged).
- Apply several ATS suggestions at once (checkboxes, Select all, Apply selected); applied ones stay marked; collapsible suggestions (F-ATS-MULTI).
- CV page layout: no-gap page breaks, tighter margins, Fit to N pages (F-CV-LAYOUT).
- Change the CV, its layout or the cover letter by asking in the application's chat, with Undo (F-CHAT-EDIT; new prompt `chat.route`).
- Optional note on every status change, with status history (F-STATUS-NOTE).
- **Employer documents** (F-JOB-DOCS): attach PDFs, Word files or text the employer shared to a new or existing application. Every AI step (CV, letter, fit check, gap answers, replies, suggestions, chat) uses them as reference next to the posting; Ask your history searches them; each one can be viewed, removed, used as the posting, or counted in the ATS score.
- Header shows where your work is saved on every screen (F-STORE-02); service bridge for the Java edition (F-STORE-01, F-AI-03).

- PDFs print every character (Polish, Czech, Greek, Cyrillic…) by embedding Liberation Sans when needed; layout unchanged (F-EXP-UNICODE). Font files in `fonts/` (SIL OFL 1.1).

### Fixed
- PDF: names with letters like ł printed a "?" (Sławińska → S?awinska). Letters with a stroke now map to their base letter (Slawinska), as accented letters already did; Word and ODT exports keep the exact letters. Same fix in the Java PDF writer.
- Replies: Refine my draft stayed disabled after typing a draft until a suggestion had been made.

## [2.0.0] - 2026-12-16

Spec-driven rebuild of the engineering around the app. No user-facing behaviour was removed or changed except the additions below.

### Added
- `specs/`: product spec with requirement IDs and acceptance criteria, architecture, data model, AI contracts, domain rules, UI spec, NFRs, seven ADRs, traceability matrix, JSON Schemas for stored documents and AI answers.
- `prompts/`: all 15 prompts as versioned templates; prompt versions are stored on each new application.
- AI output contracts checked on every call; **Settings → AI activity** shows the last calls with prompt version, time, size and issues.
- **Truth check** in the CV tab: flags bold terms and numbers not found in the master CV or project notes.
- Test suites: 13 end-to-end tests, 43 unit/contract tests including golden prompt snapshots.
- `evals/`: labelled cases (English, Swedish, Finnish, Norwegian) with offline metrics as a CI gate and a live runner.
- CI workflow, pull-request template, contributing guide, engineering notes.

### Changed
- Sources split from a few large files into `src/` by layer; `scripts/build.mjs` builds the same single `index.html` (byte-identical before the feature work above).
- All model calls go through `AIService`; exporters go through one factory.

## [1.x] - 2026-11

- Prompt-driven prototype: CV, cover letter, fit check, replies, chat, history, company folders, themes, PDF/DOCX/ODT/TXT, Claude account + self-hosted key mode.
