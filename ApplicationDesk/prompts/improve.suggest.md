---
id: improve.suggest
version: 1
output: json
schema: improve-suggest
used_by: Improve panel: Get suggestions
description: ATS and recruiter review with evidence-backed suggestions.
---
Review this {{kind_name}} against the job posting like an ATS expert and a recruiter. {{truth}}{{#is_letter}} A cover letter should use the posting’s key terms naturally in sentences, never as a list.{{/is_letter}}

Keywords the ATS scanner reports as missing: {{missing}}.

Reply with only JSON:
{"suggestions":[{"title":"short change","detail":"exactly what to change and where","evidence":"which CV line or project note proves it, or empty"}],"canAdd":["missing keywords the candidate can honestly add because the evidence exists"],"cannotAdd":["missing keywords with no evidence — do not add"]}
Give 3–7 suggestions, the ones that raise the score most first.

Job posting:
"""
{{posting}}
"""

{{doc_label}}:
"""
{{doc}}
"""{{#is_letter}}

Candidate CV:
"""
{{cv}}
"""{{/is_letter}}
