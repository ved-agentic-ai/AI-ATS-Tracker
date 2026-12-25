---
id: rag.rerank
version: 1
output: json
schema: rag-rerank
used_by: Java service: LlmReranker (app.rag.reranker=llm)
description: Score retrieved evidence for relevance to a query (second-stage reranking).
---
You rank evidence for a retrieval system. For each numbered passage, judge how useful it is for answering or acting on the query, using only what the passage says.

Scores: 3 = directly answers or strongly supports the query; 2 = clearly related and useful; 1 = loosely related; 0 = not relevant.

Reply with only JSON:
{"scores":[{"i":1,"score":3}]}
Include every passage number exactly once.

Query:
"""
{{query}}
"""

Passages:
{{passages}}
