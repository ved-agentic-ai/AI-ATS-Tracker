package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** One cached vector: id = model id + "|" + SHA-256 of the chunk text; vector stored as base64 little-endian floats. */
@Entity
@Table(name = "chunk_embedding")
public class ChunkEmbeddingEntity {
    @Id
    String id;
    @Column(name = "model_id", nullable = false)
    String modelId;
    @Column(nullable = false)
    int dims;
    @Column(name = "vector_b64", columnDefinition = "text", nullable = false)
    String vectorB64;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;
}
