# Domain rules

Deterministic rules that do not depend on the AI. They are implemented as pure functions and unit-tested, so they can be reimplemented in any language (see `docs/ENGINEERING.md` → Porting).

## 1. ATS score (F-ATS-01, F-ATS-02) — `src/domain/ats-engine.js`

**Keyword extraction** from the posting:
- *Hard skills*: terms from a fixed vocabulary (~110 technologies and domains: Java, Kafka, AWS, Kubernetes, GDPR, …) found as whole words (`termRegex`, case-insensitive, tolerant of `.js`, `#`, `+`). A shorter term covered by a longer found term is dropped (REST vs REST APIs, Go vs Golang).
- *Soft skills*: fixed vocabulary (Leadership, Communication, Stakeholder Management, …).
- *General keywords*: tokens (lower-cased, letters/digits/`+#.-`, stop words removed in English, Swedish and Finnish, numbers removed, length > 3) appearing at least twice and not covered by the skills; top 15 by frequency.

**Scores** (each 0–100, rounded):

| Score | Formula |
|---|---|
| hardSkillsScore | hard skills found in the CV / hard skills in posting (80 if none) |
| softSkillsScore | same for soft skills (75 if none) |
| generalScore | same for general keywords (70 if none) |
| **keywordScore** | 0.5·hard + 0.3·general + 0.2·soft |
| formatScore | 100 − 15 (no email+phone) − 10 (no location) − 15 (no numbers) − 20 (< 150 words) − 5 (no summary > 40 chars); minimum 30 |
| marketScore (Nordic) | 80 − 15 (no language levels) − 15 (no location) − 10 (posting names a Nordic language the CV lacks); minimum 30 |
| **overallScore** (CV) | 0.45·keyword + 0.25·hard + 0.15·format + 0.15·market |

- CV score = `overallScore` of the tailored CV as text. Letter score = `keywordScore` of `re + salutation + paragraphs`.
- For non-English postings with a translation, scoring uses the English text (`postingForATS`).
- Colour bands: ≥ 75 high, ≥ 55 medium, otherwise low.

## 2. Merging a tailored CV (F-GEN-01) — `mergeCV(base, answer)`

Start from a normalised copy of the base CV, then:
- `title`, `summary`: replace when the answer has a non-empty string.
- `experience[i].bullets`, `projects[i].bullets`: replace only for indexes that exist, only with a non-empty list; empty strings removed.
- `projectOrder`: reorder by valid, unique indexes; projects not listed keep their relative order at the end.
- `skillsOrder`: sort skill categories by the listed names (case-insensitive); unlisted last.
- Never added, removed or changed: employers, roles, dates, locations, contacts, certifications, education, languages.

## 3. Retrieval (F-GEN-02, F-CHAT-02) — `src/ai/rag.js`

**Chunking**
- Project JSON object: one *overview* chunk (title, oneLiner, clientLabel, period, role, domain, problem, architecture), then one chunk per remaining field; arrays of objects give one chunk per item. `id` and `toConfirm` are skipped.
- Project text: paragraphs merged up to ~1 200 characters per chunk.
- Application: posting (first 2 500 chars), status + notes, fit summary + fits + gaps (with answers), cover letter, each reply, each user/assistant chat pair.

**Ranking**: BM25 over tokens (lower-case, letters/digits/`+#.-`, English stop words removed) with k1 = 1.2, b = 0.75, idf = ln(1 + (N − df + 0.5)/(df + 0.5)). Results with score 0 are dropped.

**Budget**: take the top *k* chunks while the total title + text length stays under the budget (default 9 000 characters; prompts use 10 000; history uses 14 chunks and 16 000). The first hit is always kept.

## 4. Language detection (F-LANG-01)

A posting counts as English when at least 7 % of its words are common English function words (`looksEnglish`); texts under 15 words count as English. Otherwise it is translated (prompt `posting.translate`).

## 5. Truth check (F-ATS-04) — `truthCheck(cv, masterCv, kbText)`

Collect bold terms (`**…**`, 2–60 chars, trailing `:`/`.` removed) and numbers (with optional `%`, `percent`, `x`) from the tailored summary and bullets. Flag each one whose lower-cased text does not occur in the master CV text plus all project-note text. At most 12 flags. It is a review hint, not a block.

## 6. Fit normalisation — `normFit(answer)`

Clamp `score` to 0–100 and round; default `verdict` to `partial`; requirement `type` defaults to `must`, `status` to `partial` when not one of met/partial/missing; gaps get an empty `answer`. Re-running a fit check keeps answers for gaps with the same `point`.

## 7. Company folders (F-ORG-01)

Folder key = company trimmed, lower-cased, inner spaces collapsed; `~none` when empty. Folders not yet in `prefs.folderOrder` come first, newest application first (so a new company appears at the top); then the folders in `prefs.folderOrder`, in that order. Applications in a folder sort by `order`, else newest first.
