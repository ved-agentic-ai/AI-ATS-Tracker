package com.applicationdesk.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.ai.LooseJsonParser;
import com.applicationdesk.support.InMemoryStores;
import com.applicationdesk.support.ScriptedModel;
import com.applicationdesk.support.TestResources;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiGatewayTest {

    private final InMemoryStores.Traces traces = new InMemoryStores.Traces();

    private AiGateway gateway(ScriptedModel m) {
        return new AiGateway(m, TestResources.prompts(), TestResources.contracts(), new LooseJsonParser(TestResources.MAPPER),
                traces, InMemoryStores.USER, Clock.systemUTC());
    }

    @Test
    @DisplayName("parses fenced JSON, checks the contract and traces id@version")
    void contractIssuesAreTraced() {
        var g = gateway(new ScriptedModel().on("P", "Sure:\n```json\n{\"verdict\":\"great\",\"score\":140}\n```"));
        var out = g.json("fit.assess", "P");
        assertEquals("great", out.get("verdict").asText());
        var t = traces.all.get(0);
        assertEquals("fit.assess", t.promptId());
        assertTrue(t.ok());
        assertTrue(t.issues().contains("$.verdict: not one of strong, good, partial, weak"), t.issues().toString());
        assertTrue(t.issues().contains("$.score: above 100"), t.issues().toString());
    }

    @Test
    @DisplayName("unparseable answers fail with INVALID_JSON and are traced as failures")
    void invalidJson() {
        var g = gateway(new ScriptedModel().on("P", "I cannot help with that."));
        AiException e = assertThrows(AiException.class, () -> g.json("cv.tailor", "P"));
        assertEquals(AiErrorCode.INVALID_JSON, e.code());
        assertFalse(traces.all.get(0).ok());
        assertEquals("INVALID_JSON", traces.all.get(0).errorCode());
    }

    @Test
    @DisplayName("provider errors keep their code")
    void providerErrors() {
        var g = gateway(new ScriptedModel().failWhen("P"));
        assertEquals(AiErrorCode.RATE_LIMITED, assertThrows(AiException.class, () -> g.text("reply.draft", "P")).code());
    }
}
