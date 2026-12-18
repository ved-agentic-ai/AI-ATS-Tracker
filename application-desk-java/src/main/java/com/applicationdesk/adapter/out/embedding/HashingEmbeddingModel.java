package com.applicationdesk.adapter.out.embedding;

import com.applicationdesk.application.port.out.EmbeddingModel;
import com.applicationdesk.application.rag.RagTokenizer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Local, offline embedding model: <b>signed feature hashing</b> of word tokens and character trigrams into a fixed
 * vector, with sublinear term weighting and L2 normalisation.
 *
 * <p>Why it exists: it makes semantic-style retrieval work with zero cost, zero network and fully deterministic
 * tests. Character trigrams give sub-word matching, so inflected Nordic forms match their stems ("Kafkasta" ↔ "Kafka",
 * "Pythonilla" ↔ "Python"), which BM25's whole-word matching misses (a gap found by the offline evals). It is not a
 * neural model: true synonyms ("stream processing" ↔ "Kafka") need a real embedding model, configured with
 * {@code app.rag.embedding.provider=openai-compatible}.
 *
 * <pre>
 *  v[h(f) mod D] += sign(f) · w(f)      for every feature f of the text
 *  w(word) = 1.0, w(trigram) = 0.5, tf → 1 + ln(tf), then v / ‖v‖
 * </pre>
 */
public final class HashingEmbeddingModel implements EmbeddingModel {

    public static final int DEFAULT_DIMENSIONS = 1024;
    private final int dims;

    public HashingEmbeddingModel() {
        this(DEFAULT_DIMENSIONS);
    }

    public HashingEmbeddingModel(int dims) {
        if (dims < 64) {
            throw new IllegalArgumentException("Use at least 64 dimensions");
        }
        this.dims = dims;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        List<float[]> out = new ArrayList<>(texts.size());
        for (String t : texts) {
            out.add(embedOne(t));
        }
        return out;
    }

    float[] embedOne(String text) {
        java.util.Map<String, Integer> tf = new java.util.HashMap<>();
        for (String w : RagTokenizer.tokenize(text)) {
            tf.merge("w:" + w, 1, Integer::sum);
            String padded = "#" + w + "#";
            for (int i = 0; i + 3 <= padded.length(); i++) {
                tf.merge("c:" + padded.substring(i, i + 3), 1, Integer::sum);
            }
        }
        double[] v = new double[dims];
        tf.forEach((feature, count) -> {
            long h = fnv1a64(feature);
            int idx = (int) Math.floorMod(h, (long) dims);
            double sign = ((h >>> 63) == 0) ? 1.0 : -1.0;
            double weight = (feature.startsWith("w:") ? 1.0 : 0.5) * (1 + Math.log(count));
            v[idx] += sign * weight;
        });
        double norm = 0;
        for (double x : v) {
            norm += x * x;
        }
        norm = Math.sqrt(norm);
        float[] f = new float[dims];
        if (norm > 0) {
            for (int i = 0; i < dims; i++) {
                f[i] = (float) (v[i] / norm);
            }
        }
        return f;
    }

    /** FNV-1a 64-bit: fast, well-distributed and stable across JVMs (unlike String.hashCode mixing). */
    static long fnv1a64(String s) {
        long h = 0xcbf29ce484222325L;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            h ^= (b & 0xff);
            h *= 0x100000001b3L;
        }
        return h;
    }

    @Override
    public int dimensions() {
        return dims;
    }

    @Override
    public String id() {
        return "local-hashing-v1-" + dims;
    }
}
