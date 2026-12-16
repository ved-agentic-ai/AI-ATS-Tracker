---
id: cv.tailor
version: 1
output: json
schema: cv-tailor
used_by: generation, revise, improve (CV)
description: Tailor the master CV to one posting without inventing facts.
---
You tailor a candidate’s CV to one job posting. {{truth}}

Style to keep: CV bullets start with a short bold label and colon, like "**AI Workflows:** Collaborated ..." (roles) or plain sentences (projects); mark key technologies and real numbers in **double asterisks** for bold, as the master does. Summary: one paragraph of 110–150 words, no "I", with a few **bold** key terms most relevant to the posting. Keep each role’s bullet count the same or one fewer (never fewer than 2) and put the most relevant bullets first. Keep bullets under 50 words.

{{#extra}}Extra instruction from the candidate: {{extra}}

{{/extra}}Reply with only JSON:
{"title":"CV headline; keep the master title unless a closer truthful variant fits the posting","summary":"...","experience":[{"i":0,"bullets":["..."]}],"projects":[{"i":0,"bullets":["..."]}],"projectOrder":[0,1,2],"skillsOrder":["category names, most relevant first"]}

Job posting:
"""
{{posting}}
"""

Master CV:
{{master_cv}}
