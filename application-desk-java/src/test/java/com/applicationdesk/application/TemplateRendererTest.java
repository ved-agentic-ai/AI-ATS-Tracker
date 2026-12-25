package com.applicationdesk.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.prompt.PromptTemplateParser;
import com.applicationdesk.application.prompt.TemplateRenderer;
import com.applicationdesk.support.TestResources;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TemplateRendererTest {

    private final TemplateRenderer r = new TemplateRenderer();

    @Test
    @DisplayName("values fill in; blocks show only when their value is truthy")
    void sections() {
        String t = "A {{x}}.{{#extra}} Extra: {{extra}}.{{/extra}} End";
        assertEquals("A 1. End", r.render(t, Map.of("x", 1, "extra", "")));
        assertEquals("A 1. Extra: yes. End", r.render(t, Map.of("x", 1, "extra", "yes")));
    }

    @Test
    @DisplayName("a missing value is an error")
    void missing() {
        assertThrows(IllegalArgumentException.class, () -> r.render("{{nope}}", Map.of()));
    }

    @Test
    @DisplayName("user text is inserted literally ($, backslash and {{ }} stay as typed)")
    void literal() {
        Map<String, Object> v = new HashMap<>();
        v.put("v", "$& \\1 {{x}}");
        assertEquals("[$& \\1 {{x}}]", r.render("[{{v}}]", v));
    }

    @Test
    @DisplayName("Windows line endings in a template file do not change the prompt")
    void crlf() {
        var p = new PromptTemplateParser().parse("x.md", "---\r\nid: x\r\nversion: 2\r\noutput: json\r\nschema: s\r\n---\r\nLine 1\r\nLine 2\r\n");
        assertEquals("Line 1\nLine 2", p.body());
        assertEquals("x@2", p.ref());
    }

    @Test
    @DisplayName("every shared template has an id, a version and, for JSON, a known schema")
    void registryIsComplete() {
        PromptRegistry reg = TestResources.prompts();
        var contracts = TestResources.contracts();
        assertEquals(22, reg.all().size(), "16 product prompts (incl. chat.route) + 2 advanced-RAG prompts + 4 RAGAS judge prompts");
        reg.all().forEach(t -> {
            assertTrue(t.version() > 0, t.id());
            if (t.expectsJson()) {
                assertTrue(contracts.knows(t.schema()), t.id() + " schema " + t.schema());
            }
        });
    }
}
