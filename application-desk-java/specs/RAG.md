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

## 3. Advanced RAG (Phase 2 design)

All of these plug in behind the existing `Retriever` interface or around `KnowledgeBase`, so services do not change.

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

| Technique | What it does | Why here | Implementation plan |
|---|---|---|---|
| **Hybrid retrieval** | Combine BM25 (exact terms like "Kafka", "GDPR") with dense vectors (meaning: "stream processing" ≈ Kafka). | BM25 misses synonyms and inflected Nordic words (the eval found *Kafkasta*, *Pythonilla*). | `HybridRetriever implements Retriever`; embeddings via an `EmbeddingModel` port (Bedrock Titan v2 / OpenAI / local); vectors in PostgreSQL **pgvector** (`chunk_embedding` table, HNSW index). |
| **Reciprocal Rank Fusion** | `score(d) = Σ 1 / (60 + rank_i(d))` over the lexical and dense lists. | Merges rankings without score calibration. | Inside `HybridRetriever`. |
| **Reranking** | A cross-encoder (e.g. Cohere Rerank on Bedrock) or the LLM scores (query, chunk) pairs on the top 30, keeps the best k. | Higher precision at small k = less noise in prompts. | `RerankingRetriever` decorator (Decorator pattern) with a `Reranker` port. |
| **Query rewriting** | Multi-query (several phrasings), HyDE (embed a hypothetical answer), condense follow-ups into a standalone question. | History chat follow-ups ("and what did they say then?") and short gap texts. | `QueryRewriter` step before retrieval; one cheap model call, cached. |
| **Metadata filtering / time awareness** | Filter or boost by source, company, date ("in November"). | History questions are often time-bound. | Chunk metadata already has `source`, `ref`, `when`. |
| **MMR (maximal marginal relevance)** | Penalise near-duplicate chunks. | Several chunks of one project crowd out others. | Post-ranking step. |
| **Small-to-big / parent document** | Retrieve small chunks, send their parent section. | Precise matching, complete context. | Chunk → parent ref already exists (`ref`). |
| **Contextual chunk headers** | Prefix each chunk with its document title and section before embedding. | Disambiguates "metrics" of project A vs B. | Titles already are "Project — section". |
| **Citations and attribution** | Answers cite `[n]`; the API returns which chunks were used. | Trust and verifiability. | `kb.evidence` is numbered already; Phase 2 returns used chunk ids. |
| **Caching** | Cache embeddings by content hash; cache retrieval per (query, corpus version). | Cost and latency. | Content hash column; Caffeine/ElastiCache. |

## 4. Evaluating RAG

Two separate questions: *did we retrieve the right evidence?* and *did the model use it faithfully?*

### 4.1 Retrieval metrics (deterministic, cheap, run in CI)

| Metric | Definition | Target |
|---|---|---|
| Hit rate@k / Recall@k | Share of labelled questions whose relevant chunk is in the top k | ≥ 0.95 at k=3 |
| Precision@k | Relevant chunks among the top k | report |
| MRR | Mean of 1/rank of the first relevant chunk | ≥ 0.8 |
| nDCG@k | Rank-weighted relevance with graded labels | report, compare versions |

Implemented today: recall@3 on labelled queries (`ApplicationDesk/evals`, CI gate) and exact ranking parity between JS and Java. Phase 2 adds MRR and nDCG to compare BM25 vs hybrid vs hybrid + rerank on the same labelled set.

### 4.2 Generation metrics: RAGAS

[RAGAS](https://docs.ragas.io) defines reference-free and reference-based metrics, computed with an LLM as judge:

| RAGAS metric | Question it answers | How it is computed |
|---|---|---|
| **Faithfulness** | Is every claim in the answer supported by the retrieved context? | Split the answer into claims; ask the judge whether each is entailed by the context; score = supported / total. |
| **Answer relevancy** | Does the answer address the question? | Generate questions from the answer; mean embedding similarity to the original question. |
| **Context precision** | Are the relevant chunks ranked at the top? | Judge labels each retrieved chunk relevant or not; precision weighted by rank. |
| **Context recall** | Does the context contain everything the reference answer needs? | Split the reference answer into statements; share attributable to the context. |
| **Answer correctness** (with reference) | Is the answer right? | Factual overlap with the reference + semantic similarity. |

How we apply it (Phase 2):

1. **Golden dataset** `evals/rag/*.jsonl`: question, expected relevant chunk refs, reference answer, for each RAG use case (history chat, gap answers, replies), built from fictional data.
2. **Runner**: either the Python `ragas` library on exported (question, contexts, answer, reference) rows, or a Java implementation of the same judge prompts through `AiGateway` (versioned like every prompt).
3. **Gates**: faithfulness ≥ 0.9 and context recall ≥ 0.85 on the golden set; a prompt or retriever change that lowers them fails the PR.
4. **Domain metrics next to RAGAS**: truth-check flags per document (should be 0), ATS lift (tailored − master), fit-verdict accuracy, schema-valid rate, latency and cost per call (from `ai_call_trace`).

### 4.3 Online monitoring

`ai_call_trace` + metrics give, per prompt version: error rate, contract-issue rate, latency percentiles. Phase 2 samples production answers (with consent) for offline faithfulness scoring and tracks user signals (Undo after an AI revision = negative signal).
