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
 * Anthropic Messages API ({@code POST /v1/messages}). The API key is sent only to Anthropic, in the
 * {@code x-api-key} header; it is never logged or stored by this class.
 */
public class AnthropicMessagesModel implements LanguageModel {

    static final String API_VERSION = "2023-06-01";
    private final RestClient http;
    private final String apiKey;
    private final String model;

    /** @param http a client whose base URL is the API root, e.g. {@code https://api.anthropic.com} */
    public AnthropicMessagesModel(RestClient http, String apiKey, String model) {
        this.http = http;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String complete(Request request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", request.maxTokens());
        body.put("messages", request.turns().stream().map(t -> Map.of("role", t.role(), "content", t.content())).toList());
        try {
            JsonNode res = http.post().uri("/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", API_VERSION)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw HttpErrors.from(resp, "Anthropic");
                    })
                    .body(JsonNode.class);
            return text(res);
        } catch (ResourceAccessException e) {
            throw new AiException(AiErrorCode.NETWORK, "Anthropic could not be reached: " + e.getMessage(), e);
        }
    }

    /** Concatenates the text blocks of the answer; a truncated answer is still returned (the parser decides). */
    static String text(JsonNode res) {
        if (res == null || !res.path("content").isArray()) {
            throw new AiException(AiErrorCode.PROVIDER_ERROR, "Anthropic answer had no content");
        }
        StringBuilder sb = new StringBuilder();
        for (JsonNode block : res.get("content")) {
            if ("text".equals(block.path("type").asText())) {
                sb.append(block.path("text").asText());
            }
        }
        return sb.toString();
    }

    @Override
    public String describe() {
        return "Anthropic · " + model;
    }
}
