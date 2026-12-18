---
id: rag.multi-query
version: 1
output: json
schema: rag-multi-query
used_by: Java service: LlmQueryRewriter (app.rag.multi-query=true)
description: Rewrite a search query into alternative phrasings for multi-query retrieval.
---
You help a search engine find a job seeker's own notes (projects, applications, recruiter messages). Write {{n}} alternative search queries for the query below: use synonyms and the technical terms a candidate would write in project notes, expand abbreviations, and translate any non-English words to English. Keep each query short (under 15 words). Do not answer the query.

Reply with only JSON:
{"queries":["..."]}

Query:
"""
{{query}}
"""
