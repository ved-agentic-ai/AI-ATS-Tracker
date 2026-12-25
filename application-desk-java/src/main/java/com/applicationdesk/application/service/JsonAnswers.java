package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.domain.cv.TailoringChanges;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts parsed model answers (Jackson trees) into the framework-free shapes the domain expects.
 * Lenient on purpose: wrong types become "absent" instead of exceptions, because the domain rules decide.
 */
final class JsonAnswers {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };
    private final ObjectMapper mapper;

    JsonAnswers(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    Map<String, Object> toMap(JsonNode n) {
        if (n == null || !n.isObject()) {
            throw new AiException(AiErrorCode.INVALID_JSON, "Expected a JSON object");
        }
        return mapper.convertValue(n, MAP);
    }

    TailoringChanges tailoring(JsonNode n) {
        if (n == null || !n.isObject()) {
            return null;
        }
        return new TailoringChanges(text(n, "title"), text(n, "summary"), indexed(n.get("experience")), indexed(n.get("projects")),
                n.has("projectOrder") && n.get("projectOrder").isArray() ? ints(n.get("projectOrder")) : null,
                n.has("skillsOrder") && n.get("skillsOrder").isArray() ? strings(n.get("skillsOrder")) : null);
    }

    static List<String> strings(JsonNode arr) {
        List<String> out = new ArrayList<>();
        if (arr != null && arr.isArray()) {
            arr.forEach(x -> out.add(x.isTextual() ? x.asText() : x.toString()));
        }
        return out;
    }

    private static List<TailoringChanges.IndexedBullets> indexed(JsonNode arr) {
        List<TailoringChanges.IndexedBullets> out = new ArrayList<>();
        if (arr != null && arr.isArray()) {
            arr.forEach(x -> {
                if (x.isObject() && x.has("i") && x.get("i").canConvertToExactIntegral()) {
                    out.add(new TailoringChanges.IndexedBullets(x.get("i").asInt(), strings(x.get("bullets"))));
                }
            });
        }
        return out;
    }

    private static List<Integer> ints(JsonNode arr) {
        List<Integer> out = new ArrayList<>();
        arr.forEach(x -> {
            if (x.canConvertToExactIntegral()) {
                out.add(x.asInt());
            }
        });
        return out;
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v != null && v.isTextual() ? v.asText() : null;
    }
}
