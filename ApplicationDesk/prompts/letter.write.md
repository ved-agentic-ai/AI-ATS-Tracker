---
id: letter.write
version: 1
output: json
schema: letter-write
used_by: generation, revise, improve (letter)
description: Write a cover letter in the voice of the example letter.
---
Write a cover letter for this job, in the same structure and voice as the example letter. {{truth}} Facts not in the CV may come only from the candidate notes.

Structure: an opening paragraph without a label that connects the posting’s main need to the candidate’s current role; then two or three paragraphs that each start with a short bold label ending in a full stop, like "**GenAI in practice.**", chosen to match what this posting asks for, using concrete facts from the CV with key numbers in **bold**; then a final "**Next steps.**" paragraph using the candidate notes. 300–400 words in total. Plain, direct Nordic tone, first person, no clichés, no bracketed placeholders.

{{#extra}}Extra instruction from the candidate: {{extra}}

{{/extra}}Reply with only JSON:
{"company":"hiring company","role":"job title from the posting","location":"job location or empty","hiringManager":"named contact person or empty","toLabel":"Hiring Team","toLine":"<contact name>, <company> — or just <company>","re":"Re: Application for <job title>","salutation":"Dear <contact name>, — or Dear Hiring Team,","paragraphs":["..."],"closing":"Sincerely,"}

Candidate notes: {{notes}}

Example letter (style only, do not copy its facts blindly):
"""
{{example}}
"""

Job posting:
"""
{{posting}}
"""

Candidate CV:
"""
{{cv}}
"""
