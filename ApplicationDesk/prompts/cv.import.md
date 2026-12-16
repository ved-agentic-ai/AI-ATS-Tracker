---
id: cv.import
version: 1
output: json
schema: cv
used_by: Master CV: import from PDF/Word/text
description: Convert raw CV text into the CV JSON shape, faithfully.
---
Convert this CV text into JSON of exactly this shape:
{{shape}}

Rules: copy the text faithfully; only fix broken line wraps. Use only what is in the text; leave fields empty or arrays empty when missing; set liveProjects to null if there is no such section. If a bullet starts with a short label followed by a colon, wrap the label and colon in ** like "**Label:** text". Reply with only the JSON.

CV text:
"""
{{text}}
"""
