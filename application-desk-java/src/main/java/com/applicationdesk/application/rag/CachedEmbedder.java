package com.applicationdesk.application.rag;

import com.applicationdesk.application.port.out.EmbeddingCache;
import com.applicationdesk.application.port.out.EmbeddingModel;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Embeds texts through a cache keyed by (model id, SHA-256 of the text): a chunk is embedded once per model, no
 * matter how many queries search it. Missing vectors are fetched in one batch call.
 */
public final class CachedEmbedder {

    private final EmbeddingModel model;
    private final EmbeddingCache cache;

    public CachedEmbedder(EmbeddingModel model, EmbeddingCache cache) {
        this.model = model;
        this.cache = cache;
    }

    public List<float[]> embed(List<String> texts) {
        float[][] out = new float[texts.size()][];
        Map<String, List<Integer>> missing = new LinkedHashMap<>();
        for (int i = 0; i < texts.size(); i++) {
            String h = sha256(texts.get(i));
            int idx = i;
            cache.get(model.id(), h).ifPresentOrElse(v -> out[idx] = v, () -> missing.computeIfAbsent(h, x -> new ArrayList<>()).add(idx));
        }
        if (!missing.isEmpty()) {
            List<String> hashes = new ArrayList<>(missing.keySet());
            List<String> batch = hashes.stream().map(h -> texts.get(missing.get(h).get(0))).toList();
            List<float[]> vectors = model.embed(batch);
            Map<String, float[]> fresh = new LinkedHashMap<>();
            for (int j = 0; j < hashes.size(); j++) {
                fresh.put(hashes.get(j), vectors.get(j));
                for (int idx : missing.get(hashes.get(j))) {
                    out[idx] = vectors.get(j);
                }
            }
            cache.putAll(model.id(), fresh);
        }
        return List.of(out);
    }

    public float[] embed(String text) {
        return embed(List.of(text)).get(0);
    }

    /** Cosine similarity of two L2-normalised vectors (= dot product). */
    public static double cosine(float[] a, float[] b) {
        double s = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            s += a[i] * b[i];
        }
        return s;
    }

    public String modelId() {
        return model.id();
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
