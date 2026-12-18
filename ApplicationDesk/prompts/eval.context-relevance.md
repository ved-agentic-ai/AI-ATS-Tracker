---
id: eval.context-relevance
version: 1
output: json
schema: eval-context-relevance
used_by: Java service: RagasEvaluator (context precision)
description: RAGAS-style context precision - judge whether each retrieved passage is useful for the question.
---
You are a judge for a retrieval system. For each numbered passage, decide whether it was useful for arriving at the reference answer to the question (true) or not (false).

Reply with only JSON:
{"verdicts":[{"i":1,"relevant":true,"reason":"short reason"}]}
Include every passage number exactly once.

Question:
"""
{{question}}
"""

Reference answer:
"""
{{reference}}
"""

Passages:
{{passages}}
