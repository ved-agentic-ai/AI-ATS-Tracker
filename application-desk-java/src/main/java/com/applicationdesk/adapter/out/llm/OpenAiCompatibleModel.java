package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Any OpenAI-compatible {@code POST <base>/chat/completions} endpoint: OpenAI, Google Gemini (OpenAI endpoint),
 * OpenRouter, Ollama, LM Studio, Groq, or an Amazon Bedrock access gateway. One adapter, many providers
 * (Adapter pattern over a de-facto standard API).
 */
public class OpenAiCompatibleModel implements LanguageModel {

    private final RestClient http;
    private final String apiKey;
    private final String model;
    private final String label;

    public OpenAiCompatibleModel(RestClient http, String apiKey, String model, String label) {
        this.http = http;
        this.apiKey = apiKey;
        this.model = model;
        this.label = label;
    }

    @Override
    public String complete(Request request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", request.maxTokens());
        body.put("messages", request.turns().stream().map(t -> Map.of("role", t.role(), "content", t.content())).toList());
        try {
            RestClient.RequestBodySpec spec = http.post().uri("/chat/completions").contentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.isBlank()) {
                spec = spec.header("Authorization", "Bearer " + apiKey); // local servers (Ollama) need no key
            }
            JsonNode res = spec.body(body).retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw HttpErrors.from(resp, label);
                    })
                    .body(JsonNode.class);
            JsonNode content = res == null ? null : res.at("/choices/0/message/content");
            if (content == null || content.isMissingNode() || content.isNull()) {
                throw new AiException(AiErrorCode.PROVIDER_ERROR, label + " answer had no message content");
            }
            return content.asText();
        } catch (ResourceAccessException e) {
            throw new AiException(AiErrorCode.NETWORK, label + " could not be reached: " + e.getMessage(), e);
        }
    }

    @Override
    public String describe() {
        return label + " · " + model;
    }
}
