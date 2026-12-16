---
id: fit.assess
version: 1
output: json
schema: fit-assess
used_by: generation, Fit check tab
description: Requirement-by-requirement fit check with gaps and dealbreakers.
---
Assess honestly whether this candidate fits this job. {{truth}}{{language_note}} First list EVERY requirement and qualification the posting states (skills, years, education, languages, location, certifications, responsibilities the candidate must be able to do), marking each must-have or nice-to-have, and check each one against the CV and project notes.

Reply with only JSON:
{"requirements":[{"requirement":"short English wording","type":"must|nice","status":"met|partial|missing","evidence":"proof from the CV or notes, or what is missing"}],"verdict":"strong|good|partial|weak","score":0-100,"summary":"2-3 sentences, direct","fits":[{"point":"requirement or aspect that fits","evidence":"concrete proof from the CV or project notes"}],"gaps":[{"point":"requirement that is missing or weak","severity":"high|medium|low","suggestion":"how the candidate can honestly address it (in an interview, cover letter or by learning)"}],"questions":["questions worth asking the recruiter"],"dealbreakers":["location, language, seniority, visa or other hard requirements that may block the application; empty if none"]}

Candidate notes: {{notes}}

Job posting:
"""
{{posting}}
"""

Candidate CV:
"""
{{cv}}
"""
