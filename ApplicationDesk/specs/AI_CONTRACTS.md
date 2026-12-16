# AI contracts

Every model call in the app is a **contract**: a versioned prompt template, the values it needs, the answer it must return, and the rules it must follow. This file is the index; the templates are in [`../prompts/`](../prompts) and the answer schemas in [`schemas/ai/`](schemas/ai).

## 1. How prompts work

- A prompt is a Markdown file with front matter:
  ```
  ---
  id: fit.assess
  version: 1
  output: json            # json | text
  schema: fit-assess      # specs/schemas/ai/fit-assess.schema.json (json only)
  used_by: generation, Fit check tab
  description: …
  ---
  Assess honestly whether this candidate fits this job. {{truth}}{{language_note}} …
  ```
- `{{name}}` inserts a value; `{{#name}}…{{/name}}` keeps a block only when the value is truthy. A missing value is an error.
- The build compiles all templates into `PROMPTS`; code renders them only with `renderPrompt(id, vars)` and sends them only through `AIService.json(id, …)` / `AIService.text(id, …)`.
- `AIService` records `id@version`, duration, prompt size and schema issues for each call (Settings → AI activity), and each new application stores the versions it was generated with.

### Changing a prompt

1. Edit `prompts/<id>.md` and **bump `version`**.
2. `npm run golden:prompts` to re-record `tests/unit/golden/prompts.v1.json`; review the diff in the pull request.
3. Run `npm run eval` (offline) and, if you have a key, `npm run eval:live`; note the numbers in the PR.
4. If the answer shape changes, update `specs/schemas/ai/*.schema.json`, the normaliser in code, and this file.

## 2. Rules every generation prompt carries

| Rule | Template | Enforced also by |
|---|---|---|
| **Truth**: never invent employers, titles, dates, numbers, tools, certifications, clients or achievements; reword and reorder only what exists. | `rules.truth` | `mergeCV` keeps structure (DOMAIN_RULES §2); truth check (F-ATS-04); golden test asserts the rule is in every generation prompt. |
| **Language**: the posting may be in any language; read it fully, write in English. | `rules.language-short`, `rules.language-note` | Translation for ATS scoring (F-LANG-01). |
| **Evidence**: project notes are evidence, unconfirmed items are excluded. | `kb.evidence` | `projectChunks` drops `toConfirm`; unit test asserts nothing marked unconfirmed reaches a prompt. |

## 3. Contracts

| Id | Output | Inputs (variables) | Retrieval (k) | Answer contract | Consumer |
|---|---|---|---|---|---|
| `cv.tailor` | json | truth, extra, posting (≤30 000 chars), master_cv (compact JSON with indexes) | 8 | [cv-tailor](schemas/ai/cv-tailor.schema.json): title, summary, experience[{i, bullets}], projects[{i, bullets}], projectOrder, skillsOrder | `mergeCV` |
| `letter.write` | json | truth, extra, notes, example (≤6 000), posting, cv | 7 | [letter-write](schemas/ai/letter-write.schema.json): company, role, location, hiringManager, toLine, re, salutation, paragraphs[], closing | `letterFrom`; job metadata |
| `fit.assess` | json | truth, language_note, notes, posting (≤25 000), cv | 8 | [fit-assess](schemas/ai/fit-assess.schema.json): requirements[], verdict, score, summary, fits[], gaps[], questions[], dealbreakers[] | `normFit` |
| `fit.gap-answer` | text | truth, gap, draft, posting (≤12 000), cv | 6 | 60–110 words, first person, plain text | gap answer |
| `reply.draft` | text | truth, draft, instruction, notes, gap_answers, role, company, status, thread, posting, cv | 6 | message text only, ready to paste | reply draft |
| `posting.translate` | json | posting (≤30 000) | — | [posting-translate](schemas/ai/posting-translate.schema.json): language, english | `postLang`, `postingEn` |
| `improve.suggest` | json | kind_name, truth, is_letter, missing, posting (≤20 000), doc_label, doc, cv | 10 | [improve-suggest](schemas/ai/improve-suggest.schema.json): suggestions[{title, detail, evidence}], canAdd[], cannotAdd[] | Improve panel |
| `cv.import` | json | shape, text (≤60 000) | — | [cv](schemas/ai/cv.schema.json) | `normCV`, review step |
| `chat.application` | text | truth, notes, role, company, location, status, posting, cv, letter, has_fit, fit_summary, fit_gaps, replies | 6 | first turn of the chat; last 24 messages follow | per-application chat |
| `chat.history` | text | today, index, records (14 chunks, ≤16 000 chars) | BM25 over all history | first turn; answers cite role, company, date | Ask your history |
| `kb.evidence` | text | chunks | — | appended block | `withKB` |
| `connection.test` | text | — | — | "OK" | Settings |

## 4. Failure handling

| Situation | Behaviour |
|---|---|
| Answer not parseable | `invalid_json` → "answer was cut short", nothing saved. |
| Answer parseable but violates its schema | Logged as contract issues in the trace; the normaliser keeps what is usable (e.g. `normFit` clamps the score, defaults the verdict). Required for a letter: `paragraphs` array, else `invalid_json`. |
| User presses Stop | `AbortController` cancels every call of that action; `cancelled` shows no error. |
| Key refused / model unknown / rate limited / offline | `bad_key`, `bad_model`, `rate_limited`, `network` → clear message pointing to Settings. |

## 5. Evaluation

`evals/` holds labelled cases (English, Swedish, Finnish, Norwegian postings) and two runners:

- **Offline** (`npm run eval`, no key, runs in CI): keyword-extraction recall against expected must-have skills, language-detection accuracy, retrieval recall@3 for labelled questions, prompt-size budget.
- **Live** (`npm run eval:live`, needs `ANTHROPIC_API_KEY` or `OPENAI_API_KEY`): sends real prompts and checks schema validity, ATS lift (tailored vs master), truth-check flags, fit verdict against the label, and latency. Results are written to `evals/results/` for comparison between prompt versions.
