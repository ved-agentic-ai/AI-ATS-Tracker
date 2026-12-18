---
id: eval.context-recall
version: 1
output: json
schema: eval-context-recall
used_by: Java service: RagasEvaluator (context recall)
description: RAGAS-style context recall - check which statements of the reference answer the retrieved context supports.
---
Split the reference answer into short factual statements. For each statement, decide whether it can be attributed to the context below (the context states it or it follows directly from it).

Reply with only JSON:
{"statements":[{"statement":"...","attributed":true}]}

Reference answer:
"""
{{reference}}
"""

Context:
{{context}}
