package com.applicationdesk.application.port.out;

import java.util.Map;
import java.util.Optional;

/** Stores vectors by (model id, content hash) so unchanged chunks are never embedded twice. */
public interface EmbeddingCache {
    Optional<float[]> get(String modelId, String contentHash);

    void putAll(String modelId, Map<String, float[]> vectorsByHash);
}
