package com.applicationdesk.application.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses JSON from a model answer that may wrap it in prose or a Markdown fence (port of {@code parseLooseJSON}).
 * Tries, in order: the whole text, the first {@code ```json} fence, the span from the first '{' or '[' to the last
 * '}' or ']'. Anything else is {@link AiErrorCode#INVALID_JSON}.
 */
public final class LooseJsonParser {

    private static final Pattern FENCE = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```");
    private final ObjectMapper mapper;

    public LooseJsonParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public JsonNode parse(String raw) {
        String t = raw == null ? "" : raw.strip();
        JsonNode n = tryParse(t);
        if (n != null) {
            return n;
        }
        Matcher f = FENCE.matcher(t);
        if (f.find() && (n = tryParse(f.group(1))) != null) {
            return n;
        }
        int a = minPositive(t.indexOf('{'), t.indexOf('['));
        int b = Math.max(t.lastIndexOf('}'), t.lastIndexOf(']'));
        if (a >= 0 && b > a && (n = tryParse(t.substring(a, b + 1))) != null) {
            return n;
        }
        throw new AiException(AiErrorCode.INVALID_JSON, null);
    }

    private JsonNode tryParse(String s) {
        try {
            JsonNode n = mapper.readTree(s);
            return n == null || n.isMissingNode() || !(n.isObject() || n.isArray()) ? null : n;
        } catch (Exception e) {
            return null;
        }
    }

    private static int minPositive(int x, int y) {
        if (x < 0) {
            return y;
        }
        return y < 0 ? x : Math.min(x, y);
    }
}
