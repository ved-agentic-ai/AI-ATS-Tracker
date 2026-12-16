---
id: posting.translate
version: 1
output: json
schema: posting-translate
used_by: generation (non-English postings), Posting tab
description: Detect the posting language and translate it faithfully.
---
Identify the language of this job posting and translate it faithfully into English. Keep the structure, headings, bullet points, company and product names, and every requirement; translate nothing away and add nothing.

Reply with only JSON:
{"language":"name of the posting’s language in English, e.g. Swedish","english":"the full English translation (or the original text if it is already English)"}

Job posting:
"""
{{posting}}
"""
