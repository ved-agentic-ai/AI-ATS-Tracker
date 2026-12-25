# Retrieval-augmented generation (RAG)

RAG here means: before asking the model, **find the candidate's own evidence** (project notes, past applications,
recruiter messages, chats) that is relevant to the task, and put it into the prompt as numbered, citable facts,
with an instruction to use only those facts. It is what lets the app write *specific* and *true* CVs, letters and
answers instead of generic ones.

## 1. Where RAG is used and why

| Use case | Requirement | Corpus | Query | k | Budget (chars) | Why RAG helps |
|---|---|---|---|---|---|---|
| Tailor CV | F-GEN-01 | project notes (switched on) | posting + extra instruction | 8 | 10,000 | Bullets can cite real project metrics and tools the master CV only summarises. |
| Write cover letter | F-GEN-01 | project notes | posting + instruction | 7 | 10,000 | Concrete stories ("3-second mainframe budget") instead of clichés. |
| Fit check | F-FIT-01 | project notes | posting | 8 | 10,000 | A requirement can be "met" by a project even if the CV doesn't name it. |
| Gap answer | F-FIT-02 | project notes | gap + start of posting | 6 | 10,000 | Honest answers grounded in actual experience. |
| Recruiter reply | F-REP-01 | project notes | last recruiter message + instruction + posting | 6 | 10,000 | Replies can answer technical questions with evidence. |
| Improve suggestions | F-ATS-03 | project notes | posting + missing keywords | 10 | 10,000 | Suggest only keywords the evidence supports (the "can / cannot honestly add" lists). |
| Application chat | F-CHAT-01 | project notes | the question | 6 | 10,000 | Interview prep tied to real projects. |
| **Ask your history** | F-CHAT-02 | project notes **+ every application's posting, status, fit, letter, messages, chats** | question + last 6 messages | 14 | 16,000 | Answers questions over months of activity ("what did I tell Robin about relocation?") that no context window could hold whole. |
| Knowledge search | — | same as history | free text | ≤ 20 | 16,000 | Transparency: shows exactly what the model would see (`GET /api/knowledge/search`). |

Not RAG on purpose: ATS scoring (deterministic, must be reproducible), translation (needs only the posting), CV import.

## 2. Phase 1 pipeline (implemented, parity with the browser app)

```mermaid
flowchart LR
  subgraph Ingest
    N[Project note<br/>JSON or text] --> PC[ProjectChunker<br/>structure-aware]
    J[Application<br/>posting, fit, letter,<br/>messages, chat] --> AC[ApplicationChunker]
  end
  PC --> CH[(Chunks<br/>source · ref · title · text · when)]
  AC --> CH
  Q[Query] --> T[RagTokenizer]
  CH --> T
  T --> BM[Bm25Retriever<br/>k1=1.2, b=0.75]
  BM --> BUD[Top-k under a<br/>character budget]
  BUD --> FMT["[1] title\ntext …"]
  FMT --> KB[KnowledgeBase.augment<br/>kb.evidence template]
  KB --> P[Prompt]
```

- **Chunking** is structure-aware: an overview chunk from the headline fields, one chunk per other field, one per list item; plain text by paragraphs up to 1,200 characters. `toConfirm` and `id` are never indexed (guardrail).
- **Ranking** is Okapi BM25 with the same tokenizer and floating-point order as the JS app, so both runtimes cite identical evidence (`RagParityTest`).
- **Budget**: the best chunk is always kept; lower-ranked chunks are added while they fit; a chunk too big for what is left is skipped so a smaller one can still fit.
- **Grounding**: the `kb.evidence` block says the evidence may be used only as stated; the truth check later flags terms the evidence does not contain.

## 3. Advanced RAG (Phase 2, implemented)

All of these plug in behind the existing `Retriever` interface (Strategy + Decorator), assembled by `RetrieverFactory` from `app.rag.*`, so no service changed.

```mermaid
flowchart LR
  Q[Query] --> RW[Query rewriting<br/>multi-query · HyDE ·<br/>follow-up condensation]
  RW --> L[Lexical: BM25]
  RW --> V[Dense: embeddings<br/>pgvector / Bedrock Titan]
  L --> F[Fusion: RRF]
  V --> F
  F --> MF[Metadata filters<br/>source · date · company]
  MF --> RR[Reranker<br/>cross-encoder / LLM judge]
  RR --> MMR[MMR diversity +<br/>parent-chunk expansion]
  MMR --> CC[Context compression<br/>+ citations]
  CC --> P[Prompt]
```

| Technique | What it does | Why here | Implementation |
|---|---|---|---|
| **Hybrid retrieval** | Combine BM25 (exact terms like "Kafka", "GDPR") with dense vectors (meaning and sub-words). | BM25 misses inflected Nordic words (*Kafkasta*, *Pythonilla*) and morphology (*microservice* vs *microservices*). | ✅ `HybridRetriever` (BM25 + `DenseRetriever`); `EmbeddingModel` port with `HashingEmbeddingModel` (offline, char-trigram aware) and `OpenAiCompatibleEmbeddingModel` (OpenAI, Ollama, Gemini, Bedrock gateway); vectors cached by content hash (`CachedEmbedder`, `chunk_embedding` table for remote models). Default pipeline. |
| **Reciprocal Rank Fusion** | `score(d) = Σ 1 / (60 + rank_i(d))` over the lexical and dense lists. | Merges rankings without score calibration. | ✅ `RankFusion.rrf`. |
| **Reranking** | Second stage on the top 30 candidates. | Higher precision at small k = less noise in prompts. | ✅ `RerankingRetriever` decorator with `LexicalReranker` (free: coverage, bigrams, title) or `LlmReranker` (prompt `rag.rerank`, listwise 0–3 scores, safe fallback). A cross-encoder (Cohere Rerank on Bedrock) is one more `Reranker`. |
| **Query rewriting** | Multi-query: synonyms, expanded abbreviations, English translations of the query, fused with RRF. | Short gap texts, recruiter phrasing, non-English questions. | ✅ `MultiQueryRetriever` + `LlmQueryRewriter` (prompt `rag.multi-query`, cached). Follow-up condensation: the history chat adds the last 6 messages to the query. |
| **Metadata filtering / time awareness** | Filter or boost by source, company, date ("in November"). | History questions are often time-bound. | Next: chunk metadata already has `source`, `ref`, `when`. |
| **MMR (maximal marginal relevance)** | Penalise near-duplicate chunks. | Several chunks of one project crowd out others. | ✅ `MmrRetriever` decorator (λ configurable, embedding cosine). |
| **Small-to-big / parent document** | Retrieve small chunks, send their parent section. | Precise matching, complete context. | Next: chunk → parent ref already exists (`ref`). |
| **Contextual chunk headers** | Index each chunk with its document title and section. | Disambiguates "metrics" of project A vs B. | ✅ BM25 and embeddings both index `title + text`. |
| **Citations and attribution** | Answers cite `[n]`; the API returns which chunks were used. | Trust and verifiability. | ✅ `kb.evidence` is numbered; chat answers now return `sources` (titles of the evidence used). |
| **Caching** | Never embed the same text twice. | Cost and latency. | ✅ content-hash cache (memory LRU + database for remote models); query rewrites cached. |

## 4. Evaluating RAG

Two separate questions: *did we retrieve the right evidence?* and *did the model use it faithfully?*

### 4.1 Retrieval metrics (deterministic, cheap, run in CI)

| Metric | Definition | Target |
|---|---|---|
| Hit rate@k / Recall@k | Share of labelled questions whose relevant chunk is in the top k | ≥ 0.95 at k=3 |
| Precision@k | Relevant chunks among the top k | report |
| MRR | Mean of 1/rank of the first relevant chunk | ≥ 0.8 |
| nDCG@k | Rank-weighted relevance with graded labels | report, compare versions |

✅ Implemented: `RetrievalMetrics` + `RetrievalEvaluator` on the labelled golden set `src/main/resources/evaluation/rag-golden.json` (6 projects, 3 applications with recruiter messages, 20 questions in six types: exact, morphology, Nordic languages, history, multi-document, paraphrase; graded relevance). Run in every build by `RetrievalEvaluationTest` (gates below) and on demand with `GET /api/evaluation/retrieval`.

### 4.2 Generation metrics: RAGAS

[RAGAS](https://docs.ragas.io) defines reference-free and reference-based metrics, computed with an LLM as judge:

| RAGAS metric | Question it answers | How it is computed |
|---|---|---|
| **Faithfulness** | Is every claim in the answer supported by the retrieved context? | Split the answer into claims; ask the judge whether each is entailed by the context; score = supported / total. |
| **Answer relevancy** | Does the answer address the question? | Generate questions from the answer; mean embedding similarity to the original question. |
| **Context precision** | Are the relevant chunks ranked at the top? | Judge labels each retrieved chunk relevant or not; precision weighted by rank. |
| **Context recall** | Does the context contain everything the reference answer needs? | Split the reference answer into statements; share attributable to the context. |
| **Answer correctness** (with reference) | Is the answer right? | Factual overlap with the reference + semantic similarity. |

How it is implemented (✅ Phase 2):

1. **Golden dataset**: the same `rag-golden.json`; every question has a reference answer.
2. **System under test**: the production RAG path, configured retriever + the real `chat.history` prompt (`RagEvaluationService`).
3. **Judges**: `RagasEvaluator` implements the four RAGAS metrics in Java with versioned judge prompts (`eval.faithfulness`, `eval.answer-questions`, `eval.context-relevance`, `eval.context-recall`) through `AiGateway`, so judge calls are contract-checked and traced. A failed judgement is `null` (unknown), never a fake score. Answer relevancy uses the configured embedding model.
4. **Gates**: faithfulness ≥ 0.9, context recall ≥ 0.85, retrieval recall@3 ≥ 0.85 (configurable, `app.rag.evaluation.*`); the report says pass/fail per gate. Run with `POST /api/evaluation/rag?limit=5` (about five model calls per question).
4. **Domain metrics next to RAGAS**: truth-check flags per document (should be 0), ATS lift (tailored − master), fit-verdict accuracy, schema-valid rate, latency and cost per call (from `ai_call_trace`).

### 4.3 Online monitoring

`ai_call_trace` + metrics give, per prompt version: error rate, contract-issue rate, latency percentiles. Phase 2 samples production answers (with consent) for offline faithfulness scoring and tracks user signals (Undo after an AI revision = negative signal).

## 5. Benchmark results (offline, deterministic)

Golden set, k = 3, document-level relevance. Reproduce with `mvn test -Dtest=RetrievalEvaluationTest` or `GET /api/evaluation/retrieval`.

| Pipeline | Hit@3 | Recall@3 | Precision@3 | MRR | nDCG@3 |
|---|---|---|---|---|---|
| BM25 (Phase 1, browser app) | 0.85 | 0.80 | 0.28 | 0.83 | 0.81 |
| Dense (local hashing embeddings) | 1.00 | 0.93 | 0.33 | 0.98 | 0.96 |
| **Hybrid BM25 + dense, RRF (default)** | **1.00** | **0.93** | **0.33** | **0.95** | **0.94** |
| Hybrid + lexical rerank | 1.00 | 0.93 | 0.33 | 0.93 | 0.92 |
| Hybrid + MMR (λ 0.7) | 1.00 | 0.93 | 0.33 | 0.95 | 0.94 |

By question type: BM25 reaches recall 0.25 on **Nordic-language** questions (e.g. *"kokemus Kafkasta"*, *"Pythonilla tehty koneoppimismalli"*), hybrid 0.88. Exact, morphology, history and paraphrase questions are at 1.00 recall for both. Multi-document questions stay at 0.50 for every pipeline: the secondary document is not in the top 3; this is the next thing to improve (MMR at document level, query decomposition).

Reading the numbers honestly:
- **Why hybrid is the default although dense alone scores slightly higher here:** the golden set is small (20 questions) and dense with hashing embeddings is fragile for rare exact terms (skill names, acronyms) that BM25 nails; hybrid keeps BM25's precision and gains dense's recall. The difference between 0.98 and 0.95 MRR is one question.
- **The lexical reranker does not help on this set** (MRR 0.95 → 0.93), so it is off by default. The LLM reranker and multi-query need a model to evaluate; run `POST /api/evaluation/rag` with them switched on and compare.
- **Precision@3 is bounded** at about 0.35 because most questions have a single relevant document; recall, MRR and nDCG are the informative metrics.
- **Generation metrics (RAGAS) depend on the connected model**, so they are produced by the evaluation endpoint, not committed as fixed numbers.

To keep the browser app and the service citing the same evidence, set `RAG_MODE=bm25` (Phase 1 behaviour; the prompt parity tests use BM25).
