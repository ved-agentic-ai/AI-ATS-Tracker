package com.applicationdesk.application.rag;

/**
 * Builds the retrieval pipeline from {@link RetrievalSettings} (Factory + Decorator patterns):
 * <pre>
 *   base:  BM25 | Dense | Hybrid(BM25, Dense, RRF)
 *   then:  [MultiQuery]  →  [Rerank(lexical | LLM)]  →  [MMR]
 * </pre>
 * Every stage is a {@link Retriever}, so callers (KnowledgeBase, history chat) never know which pipeline runs.
 */
public final class RetrieverFactory {

    private final CachedEmbedder embedder;
    private final Reranker llmReranker;
    private final QueryRewriter rewriter;

    /** {@code llmReranker} and {@code rewriter} may be null when those options are not configured. */
    public RetrieverFactory(CachedEmbedder embedder, Reranker llmReranker, QueryRewriter rewriter) {
        this.embedder = embedder;
        this.llmReranker = llmReranker;
        this.rewriter = rewriter;
    }

    public Retriever build(RetrievalSettings s) {
        Retriever bm25 = new Bm25Retriever();
        Retriever r = switch (s.mode()) {
            case BM25 -> bm25;
            case DENSE -> new DenseRetriever(require(embedder, "an embedding model"), s.minSimilarity());
            case HYBRID -> new HybridRetriever(bm25, new DenseRetriever(require(embedder, "an embedding model"), s.minSimilarity()), s.candidates());
        };
        if (s.multiQuery()) {
            r = new MultiQueryRetriever(r, require(rewriter, "a query rewriter"), s.candidates());
        }
        r = switch (s.reranker()) {
            case NONE -> r;
            case LEXICAL -> new RerankingRetriever(r, new LexicalReranker(), s.candidates());
            case LLM -> new RerankingRetriever(r, require(llmReranker, "an LLM reranker"), s.candidates());
        };
        if (s.mmrLambda() > 0 && s.mmrLambda() < 1) {
            r = new MmrRetriever(r, require(embedder, "an embedding model"), s.mmrLambda(), s.candidates());
        }
        return r;
    }

    private static <T> T require(T t, String what) {
        if (t == null) {
            throw new IllegalStateException("This retrieval setting needs " + what);
        }
        return t;
    }
}
