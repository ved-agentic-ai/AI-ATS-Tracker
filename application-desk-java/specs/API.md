# REST API

Base path `/api`. JSON in and out. Errors: RFC 9457 problem details (see JAVA_ARCHITECTURE §7). Live docs: `/swagger-ui.html`.

| Method | Path | Requirement | What it does |
|---|---|---|---|
| GET | `/ai/status` | F-AI-01 | Which model is connected |
| GET | `/ai/detect` | F-AI-01 | Is Claude Code installed / are keys in the environment (booleans only) |
| POST | `/ai/connect` | F-AI-01 | `{provider: ANTHROPIC \| OPENAI_COMPATIBLE \| CLAUDE_CODE \| DEMO, apiKey?, model?, baseUrl?}` |
| POST | `/ai/disconnect`, `/ai/test` | F-AI-01 | Disconnect; round-trip test |
| GET | `/ai/traces?limit=` | F-AI-02 | Recent model calls with prompt id@version and contract issues |
| GET / PUT | `/profile` | F-MASTER-01/03 | Master CV, master letter, notes, example letter |
| POST | `/profile/cv-import` | F-MASTER-02 | Raw CV text → CV JSON (review before saving) |
| GET / POST | `/projects` | F-WORK-01 | List / import project notes (JSON object, array, `{projects:[…]}`, or text) |
| PATCH / DELETE | `/projects/{id}` | F-WORK-01 | Switch retrieval on/off; delete |
| GET | `/knowledge/search?q=&k=` | F-GEN-02 | What retrieval returns |
| POST | `/applications` | F-GEN-01 | `{posting, url?}` → generated application (201) |
| GET | `/applications` | F-ORG-02 | Summaries, newest first |
| GET / PATCH / DELETE | `/applications/{id}` | F-ORG-02 | Read, update details, delete |
| PUT | `/applications/{id}/status` | F-ORG-02 | `saved \| applied \| interview \| offer \| rejected` |
| PUT | `/applications/{id}/cv`, `/letter` | F-EDIT-01 | Save manual edits |
| POST | `/applications/{id}/{cv\|letter}/undo` | F-EDIT-02 | Undo the last AI revision |
| GET | `/applications/{id}/{cv\|letter}/ats` | F-ATS-01/02 | Full ATS analysis |
| GET | `/applications/{id}/truth-check` | F-ATS-04 | Unsupported terms and numbers |
| POST | `/applications/{id}/{kind}/suggestions` | F-ATS-03 | Evidence-backed suggestions |
| POST | `/applications/{id}/{kind}/improve` | F-ATS-03 | Automatic improvement → `{kind, before, after, label}` |
| POST | `/applications/{id}/{kind}/revise` | F-EDIT-02 | `{instruction}` → before/after |
| POST | `/applications/{id}/fit` | F-FIT-01 | Re-run the fit check (keeps gap answers) |
| POST | `/applications/{id}/fit/gaps/{i}/suggestion` | F-FIT-02 | Suggest a gap answer |
| PUT | `/applications/{id}/fit/gaps/{i}` | F-FIT-02 | Save a gap answer |
| POST | `/applications/{id}/messages/incoming`, `/suggestion`, `/sent` | F-REP-01 | Recruiter conversation |
| POST | `/applications/{id}/chat` | F-CHAT-01 | Ask about one application (answer includes `sources`) |
| GET / POST / DELETE | `/history/chat` | F-CHAT-02 | Ask your history (RAG over everything) |
| GET | `/applications/{id}/{kind}/export?format=pdf\|docx\|odt\|txt` | F-EXP-01/03 | Download the CV or letter (default PDF, same design as the browser app) |
| GET | `/profile/{kind}/export?format=` | F-EXP-01 | Download the master CV or master letter |
| GET | `/me` | F-STORE-01 | `{id, authMode: local \| cognito}`: the signed-in user |
| GET | `/storage` | F-STORE-02 | `{active: file \| memory \| external, selected, changeable, location, restartRequired}` |
| PUT | `/storage` | F-STORE-02 | `{mode: file \| memory, restart}`: remember the choice; with `restart: true` the service restarts to apply it (local mode only, else 409) |
| GET | `/documents` | F-STORE-01 | The browser app's documents `[{id, data, updatedAt}]` (when the service serves the app) |
| PUT / DELETE | `/documents/{id}` | F-STORE-01 | Store (JSON object, ≤ 1 MB, 204) / delete (204, 404 if missing) one document |
| POST | `/ai/complete` | F-AI-03 | Browser-prepared call: `{promptId, json, input:[{role,content}]}` → `{text, json, prompt, contractIssues}`; traced as id@version |
| GET | `/evaluation/retrieval?k=3` | RAG eval | Retrieval benchmark on the golden set: BM25 baseline vs configured pipeline (no model calls) |
| POST | `/evaluation/rag?k=3&limit=5` | RAG eval | Full evaluation: RAG answers + RAGAS metrics + gates (calls the connected model) |

Outside `/api`: `GET /` serves the browser app (with the service marker), `/console.html` the developer console, `/actuator/health/{liveness,readiness}` the probes. In `cognito` mode every path except the probes needs a sign-in; signed-out `/api` calls get 401, pages redirect to the Cognito hosted UI. Changing requests from the browser carry the `X-XSRF-TOKEN` header; Bearer-token clients do not need it.

Enum values in responses are upper case Java names (`GOOD`, `MUST`, `ME`); statuses use the lower-case wire values above.
