package com.applicationdesk.adapter.out.persistence;

import com.applicationdesk.adapter.out.embedding.InMemoryEmbeddingCache;
import com.applicationdesk.application.port.out.EmbeddingCache;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Two-level embedding cache: an in-memory LRU in front of the {@code chunk_embedding} table, so vectors from a paid
 * embedding API survive restarts and are shared by all service instances (ECS tasks). Not a Spring bean by itself:
 * RagConfig creates it only when a remote embedding model is configured. Each repository call runs in its own
 * transaction (Spring Data defaults), which is all a cache needs.
 */
public class JpaEmbeddingCache implements EmbeddingCache {

    private final ChunkEmbeddingJpa jpa;
    private final InMemoryEmbeddingCache l1 = new InMemoryEmbeddingCache(20_000);

    public JpaEmbeddingCache(ChunkEmbeddingJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<float[]> get(String modelId, String contentHash) {
        Optional<float[]> hit = l1.get(modelId, contentHash);
        if (hit.isPresent()) {
            return hit;
        }
        Optional<float[]> stored = jpa.findById(modelId + "|" + contentHash).map(e -> decode(e.vectorB64));
        stored.ifPresent(v -> l1.putAll(modelId, Map.of(contentHash, v)));
        return stored;
    }

    @Override
    public void putAll(String modelId, Map<String, float[]> vectorsByHash) {
        l1.putAll(modelId, vectorsByHash);
        List<ChunkEmbeddingEntity> rows = new ArrayList<>();
        vectorsByHash.forEach((hash, v) -> {
            ChunkEmbeddingEntity e = new ChunkEmbeddingEntity();
            e.id = modelId + "|" + hash;
            e.modelId = modelId;
            e.dims = v.length;
            e.vectorB64 = encode(v);
            e.createdAt = Instant.now();
            rows.add(e);
        });
        jpa.saveAll(rows);
    }

    static String encode(float[] v) {
        ByteBuffer b = ByteBuffer.allocate(v.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float f : v) {
            b.putFloat(f);
        }
        return Base64.getEncoder().encodeToString(b.array());
    }

    static float[] decode(String s) {
        ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(s)).order(ByteOrder.LITTLE_ENDIAN);
        float[] v = new float[b.remaining() / 4];
        for (int i = 0; i < v.length; i++) {
            v[i] = b.getFloat();
        }
        return v;
    }
}
