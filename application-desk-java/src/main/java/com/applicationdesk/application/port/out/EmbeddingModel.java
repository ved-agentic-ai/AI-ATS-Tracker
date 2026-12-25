package com.applicationdesk.application.port.out;

import java.util.List;

/**
 * Turns texts into dense vectors whose cosine similarity reflects meaning (semantic retrieval, Phase 2 RAG).
 * Implementations: a local hashing model (offline, deterministic, sub-word aware) and any OpenAI-compatible
 * {@code /embeddings} endpoint (OpenAI, Ollama, Gemini, a Bedrock gateway).
 */
public interface EmbeddingModel {

    /** One vector per text, same order, all of {@link #dimensions()} length and L2-normalised. */
    List<float[]> embed(List<String> texts);

    int dimensions();

    /** Stable id of the model, part of the embedding-cache key (vectors of different models never mix). */
    String id();
}
