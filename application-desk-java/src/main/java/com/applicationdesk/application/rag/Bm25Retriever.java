package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Okapi BM25 ranking (k1 = 1.2, b = 0.75), port of {@code retrieve} in the browser app (ADR-0004).
 *
 * <pre>
 *   score(d, q) = Σ_{t ∈ q}  idf(t) · tf(t,d)·(k1+1) / ( tf(t,d) + k1·(1 − b + b·|d|/avgdl) )
 *   idf(t)      = ln( 1 + (N − df(t) + 0.5) / (df(t) + 0.5) )
 * </pre>
 * Why BM25: zero cost, instant, deterministic and explainable; CVs and postings share technical vocabulary, so
 * lexical matching is strong here. Its weakness (synonyms) is what Phase 2's hybrid retrieval addresses.
 *
 * <p>The operation order mirrors the JS code exactly so floating-point scores (and therefore rankings and
 * prompts) are identical across both runtimes; the parity tests depend on it.
 */
public final class Bm25Retriever implements Retriever {

    static final double K1 = 1.2;
    static final double B = 0.75;
    /** k1 + 1, written as the literal 2.2 (not K1 + 1) because 1.2 + 1 differs from 2.2 in the last bit. */
    static final double K1_PLUS_1 = 2.2;

    @Override
    public List<Chunk> retrieve(String query, List<Chunk> corpus, int k, int budget) {
        if (corpus == null || corpus.isEmpty()) {
            return List.of();
        }
        int n = corpus.size();
        List<List<String>> docs = new ArrayList<>(n);
        double total = 0;
        for (Chunk c : corpus) {
            List<String> toks = RagTokenizer.tokenize(c.title() + " " + c.text());
            docs.add(toks);
            total += toks.size();
        }
        double avg = total / n;
        Map<String, Integer> df = new HashMap<>();
        for (List<String> d : docs) {
            for (String w : new HashSet<>(d)) {
                df.merge(w, 1, Integer::sum);
            }
        }
        List<String> q = new ArrayList<>(new LinkedHashSet<>(RagTokenizer.tokenize(query)));

        record Scored(Chunk chunk, double score) {
        }
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<String> d = docs.get(i);
            Map<String, Integer> tf = new HashMap<>();
            d.forEach(w -> tf.merge(w, 1, Integer::sum));
            double s = 0;
            for (String w : q) {
                Integer f = tf.get(w);
                if (f == null) {
                    continue;
                }
                int dfw = df.get(w);
                double idf = Math.log(1 + (n - dfw + 0.5) / (dfw + 0.5));
                s += idf * (f * K1_PLUS_1) / (f + K1 * ((1 - B) + B * d.size() / avg));
            }
            if (s > 0) {
                scored.add(new Scored(corpus.get(i), s));
            }
        }
        scored.sort(Comparator.comparingDouble(Scored::score).reversed()); // stable, like Array.prototype.sort

        List<Chunk> out = new ArrayList<>();
        int used = 0;
        for (Scored x : scored) {
            if (out.size() >= k) {
                break;
            }
            int len = x.chunk().cost();
            if (used + len > budget && !out.isEmpty()) {
                continue; // too big for what is left; a smaller, lower-ranked chunk may still fit
            }
            out.add(x.chunk());
            used += len;
        }
        return out;
    }
}
