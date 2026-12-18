---
id: eval.answer-questions
version: 1
output: json
schema: eval-answer-questions
used_by: Java service: RagasEvaluator (answer relevancy)
description: RAGAS-style answer relevancy - generate the questions an answer responds to.
---
Read the answer and write {{n}} different questions that this answer would be a good, direct response to. Also say whether the answer is noncommittal (evasive or vague, like "I don't know" or "it depends" without substance).

Reply with only JSON:
{"questions":["..."],"noncommittal":false}

Answer:
"""
{{answer}}
"""
