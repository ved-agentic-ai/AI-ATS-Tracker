-- Phase 2 RAG: persistent embedding cache (vectors from remote embedding models survive restarts and are shared
-- by all instances). Per-user corpora are small, so similarity runs in memory; pgvector is the scale-out path (ADR-J008).
CREATE TABLE chunk_embedding (
    id          VARCHAR(200) PRIMARY KEY,      -- model id | sha256(chunk text)
    model_id    VARCHAR(120) NOT NULL,
    dims        INTEGER      NOT NULL,
    vector_b64  TEXT         NOT NULL,         -- little-endian float32, base64
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_chunk_embedding_model ON chunk_embedding (model_id);
