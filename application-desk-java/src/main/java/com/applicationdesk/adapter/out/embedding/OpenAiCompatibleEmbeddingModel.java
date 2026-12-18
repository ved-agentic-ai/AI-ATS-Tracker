package com.applicationdesk.adapter.out.embedding;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.EmbeddingModel;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Neural embeddings from any OpenAI-compatible {@code POST <base>/embeddings} endpoint: OpenAI
 * ({@code text-embedding-3-small}), Ollama ({@code nomic-embed-text}), Gemini's OpenAI endpoint, or a Bedrock access
 * gateway (Titan / Cohere embeddings). Batches requests and L2-normalises the vectors so cosine = dot product.
 */
public class OpenAiCompatibleEmbeddingModel implements EmbeddingModel {

    static final int BATCH = 64;
    private final RestClient http;
    private final String apiKey;
    private final String model;
    private final int dimensions;

    public OpenAiCompatibleEmbeddingModel(RestClient http, String apiKey, String model, int dimensions) {
        this.http = http;
        this.apiKey = apiKey;
        this.model = model;
        this.dimensions = dimensions;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        List<float[]> out = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i += BATCH) {
            out.addAll(batch(texts.subList(i, Math.min(texts.size(), i + BATCH))));
        }
        return out;
    }

    private List<float[]> batch(List<String> texts) {
        try {
            RestClient.RequestBodySpec spec = http.post().uri("/embeddings").contentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.isBlank()) {
                spec = spec.header("Authorization", "Bearer " + apiKey);
            }
            JsonNode res = spec.body(Map.of("model", model, "input", texts)).retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new AiException(resp.getStatusCode().value() == 401 ? AiErrorCode.BAD_KEY : AiErrorCode.PROVIDER_ERROR,
                                "Embedding endpoint returned HTTP " + resp.getStatusCode().value());
                    })
                    .body(JsonNode.class);
            List<float[]> vectors = new ArrayList<>();
            for (JsonNode item : res.path("data")) {
                JsonNode e = item.path("embedding");
                float[] v = new float[e.size()];
                double norm = 0;
                for (int i = 0; i < v.length; i++) {
                    v[i] = (float) e.get(i).asDouble();
                    norm += v[i] * v[i];
                }
                norm = Math.sqrt(norm);
                for (int i = 0; i < v.length && norm > 0; i++) {
                    v[i] /= (float) norm;
                }
                vectors.add(v);
            }
            if (vectors.size() != texts.size()) {
                throw new AiException(AiErrorCode.PROVIDER_ERROR, "Embedding endpoint returned " + vectors.size() + " vectors for " + texts.size() + " texts");
            }
            return vectors;
        } catch (ResourceAccessException e) {
            throw new AiException(AiErrorCode.NETWORK, "Embedding endpoint could not be reached: " + e.getMessage(), e);
        }
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    @Override
    public String id() {
        return "openai-compatible:" + model;
    }
}
