# Delivery phases

| Phase | Scope | Status |
|---|---|---|
| **1. Core service** | Spec, hexagonal architecture, domain rules ported with parity tests, prompt registry on the shared templates, output contracts, AI gateway with tracing, BM25 RAG, all use cases (generate, edit, score, improve, undo, fit, gap answers, replies, chat, history chat, knowledge base, profile, CV import), REST API with OpenAPI, JPA + Flyway (H2/PostgreSQL), model adapters (Anthropic, OpenAI-compatible, **Claude Code login with ask-first connection**, demo), resilience, metrics, problem details, Docker image, compose with PostgreSQL, ArchUnit rules. | **This branch** |
| **2. Advanced RAG + evaluation** | Embedding port and pgvector, hybrid retrieval with RRF, reranking decorator, query rewriting, MMR, citations; RAG golden set; MRR/nDCG; RAGAS metrics (faithfulness, answer relevancy, context precision/recall) as CI gates; cost tracking per call. | Next |
| **3. Product UI + cloud** | Full web UI on the API (or the browser app switching to the API as its storage/AI back end), PDF/DOCX/ODT export (OpenPDF, Apache POI, ODF Toolkit) with the same design tokens, Cognito authentication, AWS CDK/Terraform (ECS Fargate, RDS, Secrets Manager, CloudFront, WAF, CloudWatch alarms), GitHub Actions build → ECR → ECS. | Later |
