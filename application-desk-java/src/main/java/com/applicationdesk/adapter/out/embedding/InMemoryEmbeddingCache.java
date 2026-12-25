package com.applicationdesk.adapter.out.embedding;

import com.applicationdesk.application.port.out.EmbeddingCache;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Bounded LRU cache of vectors (default for local runs; the JPA cache persists them across restarts). */
public final class InMemoryEmbeddingCache implements EmbeddingCache {

    private final Map<String, float[]> lru;

    public InMemoryEmbeddingCache(int maxEntries) {
        this.lru = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
                return size() > maxEntries;
            }
        };
    }

    @Override
    public synchronized Optional<float[]> get(String modelId, String contentHash) {
        return Optional.ofNullable(lru.get(modelId + "|" + contentHash));
    }

    @Override
    public synchronized void putAll(String modelId, Map<String, float[]> vectorsByHash) {
        vectorsByHash.forEach((h, v) -> lru.put(modelId + "|" + h, v));
    }
}
