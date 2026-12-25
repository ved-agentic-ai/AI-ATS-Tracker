# LinkedIn post: Application Desk

Before posting, replace the [links]. Best reach: attach "Application Desk - product walkthrough.pdf" as a document post (or 8-10 of its slides).

---

## Long version

**I built an AI job-application assistant from scratch, and treated it like a real product.** 🚀

**Why:** During my own Nordic job search I was tailoring a CV and cover letter for every posting (many in Swedish or Norwegian), tracking recruiter replies across mail and spreadsheets, and fighting ATS filters. General chatbots were faster, but they forgot context and invented skills I never had.

**What Application Desk does:**
✅ Paste a job posting (plus any role profile the employer sent) and get a tailored CV, cover letter and an honest fit check in about a minute
✅ ATS score with suggestions: tick several and apply them in one go (81 → 86 in the demo)
✅ Truth check: flags anything not in your own CV. It never invents experience
✅ Chat that acts: "page 2 has a gap, fix it" or "fit it on 2 pages", with Undo
✅ Recruiter replies in the tone you choose: humble, formal, confident…
✅ Status tracking with notes, and "Ask your history": "which roles asked for Kafka?"
✅ PDF and Word export that prints every character: Sławińska, Łódź, Ελένη

**How I built it, like a professional AI engineer:**
📄 BRD → design doc → ADRs: personas, touchpoints, requirements with acceptance criteria
📐 Spec-driven development: every feature has an ID and a test; 22 versioned prompts; a JSON Schema for every AI output; golden prompt tests
🔎 Advanced RAG: hybrid BM25 + dense retrieval with Reciprocal Rank Fusion, multi-query, rerank, MMR, evaluated with RAGAS. Recall on Nordic postings went from 0.25 to 0.88 once I measured and fixed it
🤖 Agentic AI, with boundaries: tool routing, parallel orchestration, self-check and repair, guardrails, memory, human in the loop. The AI proposes, the candidate approves
🏗️ Java 21 / Spring Boot 3.4 with hexagonal architecture, SOLID and design patterns, enforced by ArchUnit
☁️ AWS: ECS Fargate, RDS, Cognito, WAF, Secrets Manager, Terraform, GitHub Actions with OIDC
🧪 153 automated tests: unit, Playwright e2e with a fake Claude, and Java

**Biggest lesson:** in AI products, the model is the easy part. Contracts, evaluation, guardrails and the human in the loop are what make it trustworthy.

👉 Try it: [link]
📊 Walkthrough deck: [link]
💻 Code: [GitHub link]

Feedback welcome, especially from recruiters and fellow job seekers!

#AIEngineering #GenerativeAI #RAG #AgenticAI #Claude #Java #SpringBoot #AWS #SpecDrivenDevelopment #JobSearch #BuildInPublic

---

## Short version

My job search pushed me to build a product 😄

**Application Desk**: paste a job posting and get a truthful, ATS-ready CV, a cover letter and a fit check in about a minute. It also tracks every recruiter reply and lets you chat with your whole job-search history.

Built end to end, like a real product: BRD → design → spec-driven development → hybrid RAG (BM25 + dense, RAGAS-evaluated) → bounded agentic AI → Java 21 / Spring Boot (hexagonal) → AWS with Terraform and CI/CD → 153 tests.

Try it: [link] · Deck: [link]

#AIEngineering #RAG #AgenticAI #Java #AWS #BuildInPublic

---

## Online versions (private until you share them)

- Deck: https://claude.ai/artifact/XXBskvpUyuvDRVbvdS8w6P (Share › Export gives PowerPoint)
- BRD: https://claude.ai/artifact/QuZCrNnRf3sBiTVaZbizwC
- Design doc: https://claude.ai/artifact/MxwCo4yGG9Crv3Hm7eTUVv
- App: https://claude.ai/artifact/GqAz9Ra9zQ1XSAyeZjFgc9
