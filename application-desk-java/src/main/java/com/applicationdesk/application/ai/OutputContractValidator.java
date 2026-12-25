package com.applicationdesk.application.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks a model's JSON answer against its contract ({@code specs/schemas/ai/*.schema.json}): the JSON Schema
 * subset the browser app uses (type, enum, minimum, maximum, required, properties, items). Same messages as the JS
 * validator so traces from both runtimes compare.
 *
 * <p>Validation reports, it does not reject: the domain normalisers decide what is usable (ADR-0005). Issues go to
 * the AI trace and to metrics, where a rising rate after a prompt change is the signal to look at.
 */
public final class OutputContractValidator {

    private final Map<String, JsonNode> schemas;

    public OutputContractValidator(Map<String, JsonNode> schemasById) {
        this.schemas = Map.copyOf(schemasById);
    }

    public boolean knows(String schemaId) {
        return schemaId != null && schemas.containsKey(schemaId);
    }

    public List<String> validate(String schemaId, JsonNode value) {
        List<String> errs = new ArrayList<>();
        JsonNode s = schemaId == null ? null : schemas.get(schemaId);
        if (s != null) {
            check(s, value, "$", errs);
        }
        return errs;
    }

    private void check(JsonNode schema, JsonNode v, String path, List<String> errs) {
        String t = typeOf(v);
        List<String> types = new ArrayList<>();
        JsonNode ty = schema.get("type");
        if (ty != null) {
            if (ty.isArray()) {
                ty.forEach(x -> types.add(x.asText()));
            } else {
                types.add(ty.asText());
            }
        }
        if (!types.isEmpty() && types.stream().noneMatch(x -> x.equals(t) || ("integer".equals(x) && "number".equals(t) && v.canConvertToExactIntegral()))) {
            errs.add(path + ": expected " + String.join("|", types) + ", got " + t);
            return;
        }
        JsonNode en = schema.get("enum");
        if (en != null && en.isArray()) {
            boolean ok = false;
            for (JsonNode e : en) {
                ok |= e.equals(v);
            }
            if (!ok) {
                List<String> vals = new ArrayList<>();
                en.forEach(e -> vals.add(e.asText()));
                errs.add(path + ": not one of " + String.join(", ", vals));
            }
        }
        if ("number".equals(t)) {
            if (schema.has("minimum") && v.asDouble() < schema.get("minimum").asDouble()) {
                errs.add(path + ": below " + schema.get("minimum").asText());
            }
            if (schema.has("maximum") && v.asDouble() > schema.get("maximum").asDouble()) {
                errs.add(path + ": above " + schema.get("maximum").asText());
            }
        }
        if ("object".equals(t)) {
            JsonNode req = schema.get("required");
            if (req != null) {
                req.forEach(k -> {
                    if (!v.has(k.asText())) {
                        errs.add(path + "." + k.asText() + ": missing");
                    }
                });
            }
            JsonNode props = schema.get("properties");
            if (props != null) {
                props.fields().forEachRemaining(e -> {
                    if (v.has(e.getKey())) {
                        check(e.getValue(), v.get(e.getKey()), path + "." + e.getKey(), errs);
                    }
                });
            }
        }
        if ("array".equals(t) && schema.has("items")) {
            for (int i = 0; i < Math.min(50, v.size()); i++) {
                check(schema.get("items"), v.get(i), path + "[" + i + "]", errs);
            }
        }
    }

    private static String typeOf(JsonNode v) {
        if (v == null || v.isNull()) {
            return "null";
        }
        if (v.isArray()) {
            return "array";
        }
        if (v.isObject()) {
            return "object";
        }
        if (v.isNumber()) {
            return "number";
        }
        if (v.isBoolean()) {
            return "boolean";
        }
        return "string";
    }
}
