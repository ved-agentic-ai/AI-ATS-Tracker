package com.applicationdesk.application.prompt;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * All prompt templates by id (Template pattern: prompt text is data with versions, not code; ADR-0005).
 * Built once at start-up from {@code classpath:prompts/*.md}; immutable afterwards, so it is thread-safe.
 */
public final class PromptRegistry {

    private final Map<String, PromptTemplate> templates;
    private final TemplateRenderer renderer = new TemplateRenderer();

    public PromptRegistry(Collection<PromptTemplate> all) {
        Map<String, PromptTemplate> m = new LinkedHashMap<>();
        for (PromptTemplate t : all) {
            if (m.put(t.id(), t) != null) {
                throw new IllegalStateException("Duplicate prompt id " + t.id());
            }
        }
        this.templates = Map.copyOf(m);
    }

    public PromptTemplate get(String id) {
        PromptTemplate t = templates.get(id);
        if (t == null) {
            throw new IllegalArgumentException("Unknown prompt: " + id);
        }
        return t;
    }

    /** The template with this id, if registered (the browser relay accepts ids the service may not know yet). */
    public java.util.Optional<PromptTemplate> find(String id) {
        return java.util.Optional.ofNullable(id == null ? null : templates.get(id));
    }

    public String render(String id, Map<String, ?> vars) {
        return renderer.render(get(id).body(), Objects.requireNonNull(vars));
    }

    /** Body of a rule template (e.g. {@code rules.truth}) used as a building block of other prompts. */
    public String body(String id) {
        return get(id).body();
    }

    public String ref(String id) {
        return get(id).ref();
    }

    public Collection<PromptTemplate> all() {
        return templates.values();
    }
}
