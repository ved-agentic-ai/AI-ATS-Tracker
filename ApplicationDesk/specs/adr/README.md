# Architecture decision records

One file per significant decision: context, decision, consequences. New decisions get the next number; a reversed decision is marked *Superseded by ADR-xxxx*, never deleted.

- [ADR-0001](0001-single-file-html-build.md): Single self-contained HTML file, built from layered sources
- [ADR-0002](0002-storage-cloud-plus-indexeddb.md): Store documents in the Claude account with an IndexedDB mirror
- [ADR-0003](0003-ai-provider-strategy.md): Claude account inside claude.ai, bring-your-own-key outside
- [ADR-0004](0004-bm25-retrieval.md): BM25 keyword retrieval instead of embeddings
- [ADR-0005](0005-prompts-as-versioned-templates.md): Prompts as versioned templates with golden tests
- [ADR-0006](0006-plain-js-and-pragmatic-patterns.md): Plain JavaScript, a single state object and full re-render
- [ADR-0007](0007-truth-guardrails.md): Layered truth guardrails for generated documents
