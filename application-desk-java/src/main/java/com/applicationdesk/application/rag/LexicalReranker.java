package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Cheap, deterministic cross-feature reranker (no model call). Scores each (query, chunk) pair on:
 * <ul>
 *   <li><b>coverage</b>: share of distinct query terms present in the chunk (BM25 can rank a chunk high on one
 *       rare term; coverage prefers chunks that answer the whole query);</li>
 *   <li><b>bigrams</b>: share of query word pairs that appear as adjacent pairs in the chunk (phrase evidence);</li>
 *   <li><b>title</b>: share of query terms in the chunk title (section relevance).</li>
 * </ul>
 * {@code score = 0.6·coverage + 0.25·bigrams + 0.15·title}; ties keep the incoming order (stable).
 */
public final class LexicalReranker implements Reranker {

    @Override
    public List<Chunk> rerank(String query, List<Chunk> candidates) {
        List<String> q = new ArrayList<>(new LinkedHashSet<>(RagTokenizer.tokenize(query)));
        if (q.isEmpty()) {
            return candidates;
        }
        Set<String> qBigrams = bigrams(RagTokenizer.tokenize(query));
        record Scored(Chunk c, double s) {
        }
        List<Scored> scored = new ArrayList<>();
        for (Chunk c : candidates) {
            List<String> body = RagTokenizer.tokenize(c.title() + " " + c.text());
            Set<String> bodySet = new HashSet<>(body);
            Set<String> titleSet = new HashSet<>(RagTokenizer.tokenize(c.title()));
            double coverage = q.stream().filter(bodySet::contains).count() / (double) q.size();
            double title = q.stream().filter(titleSet::contains).count() / (double) q.size();
            Set<String> b = bigrams(body);
            double bigram = qBigrams.isEmpty() ? 0 : qBigrams.stream().filter(b::contains).count() / (double) qBigrams.size();
            scored.add(new Scored(c, 0.6 * coverage + 0.25 * bigram + 0.15 * title));
        }
        scored.sort(Comparator.comparingDouble(Scored::s).reversed());
        return scored.stream().map(Scored::c).toList();
    }

    private static Set<String> bigrams(List<String> toks) {
        Set<String> out = new HashSet<>();
        for (int i = 0; i + 1 < toks.size(); i++) {
            out.add(toks.get(i) + " " + toks.get(i + 1));
        }
        return out;
    }

    @Override
    public String name() {
        return "lexical";
    }
}
