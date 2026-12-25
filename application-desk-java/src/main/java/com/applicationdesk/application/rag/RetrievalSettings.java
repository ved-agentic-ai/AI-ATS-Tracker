package com.applicationdesk.application.rag;

import java.util.Locale;

/**
 * How retrieval is assembled ({@code app.rag.*}).
 *
 * @param mode        BM25 (parity with the browser app), DENSE or HYBRID
 * @param reranker    NONE, LEXICAL (free, deterministic) or LLM (one model call per retrieval)
 * @param mmrLambda   0..1; 1 disables diversity, values around 0.7 trade a little relevance for variety
 * @param multiQuery  add model-generated query rewrites (one model call per retrieval)
 * @param candidates  pool size each stage passes on (e.g. 30)
 * @param minSimilarity cosine floor for dense retrieval
 */
public record RetrievalSettings(Mode mode, RerankerType reranker, double mmrLambda, boolean multiQuery, int candidates, double minSimilarity) {

    public enum Mode { BM25, DENSE, HYBRID }

    public enum RerankerType { NONE, LEXICAL, LLM }

    public RetrievalSettings {
        mode = mode == null ? Mode.HYBRID : mode;
        reranker = reranker == null ? RerankerType.NONE : reranker;
        candidates = candidates <= 0 ? 30 : candidates;
        minSimilarity = minSimilarity <= 0 ? 0.05 : minSimilarity;
    }

    public static RetrievalSettings parse(String mode, String reranker, double mmrLambda, boolean multiQuery, int candidates, double minSimilarity) {
        return new RetrievalSettings(Mode.valueOf(up(mode, "HYBRID")), RerankerType.valueOf(up(reranker, "NONE")), mmrLambda, multiQuery,
                candidates, minSimilarity);
    }

    private static String up(String s, String d) {
        return s == null || s.isBlank() ? d : s.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    }

    /** Human-readable pipeline, e.g. "hybrid(bm25+dense, rrf) → rerank:lexical → mmr(0.70)". */
    public String describe() {
        StringBuilder sb = new StringBuilder(switch (mode) {
            case BM25 -> "bm25";
            case DENSE -> "dense";
            case HYBRID -> "hybrid(bm25+dense, rrf)";
        });
        if (multiQuery) {
            sb.insert(0, "multi-query → ");
        }
        if (reranker != RerankerType.NONE) {
            sb.append(" → rerank:").append(reranker.name().toLowerCase(Locale.ROOT));
        }
        if (mmrLambda > 0 && mmrLambda < 1) {
            sb.append(String.format(Locale.ROOT, " → mmr(%.2f)", mmrLambda));
        }
        return sb.toString();
    }
}
