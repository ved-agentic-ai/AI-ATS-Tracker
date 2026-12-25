package com.applicationdesk.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.applicationdesk.adapter.out.llm.AnthropicMessagesModel;
import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Wire-level contract with the Anthropic Messages API, using Spring's mock server (no network). */
class AnthropicMessagesModelTest {

    @Test
    void sendsKeyVersionAndMessagesAndReadsTextBlocks() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.anthropic.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "sk-test"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model").value("claude-test"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("Hello"))
                .andRespond(withSuccess("{\"content\":[{\"type\":\"text\",\"text\":\"Hi \"},{\"type\":\"text\",\"text\":\"there\"}]}", MediaType.APPLICATION_JSON));
        var model = new AnthropicMessagesModel(builder.build(), "sk-test", "claude-test");
        assertEquals("Hi there", model.complete(LanguageModel.Request.single("Hello", false)));
        server.verify();
    }

    @Test
    void mapsHttpErrorsToCodes() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.anthropic.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.anthropic.com/v1/messages")).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("{\"error\":\"invalid x-api-key\"}"));
        var model = new AnthropicMessagesModel(builder.build(), "bad", "claude-test");
        assertEquals(AiErrorCode.BAD_KEY, assertThrows(AiException.class, () -> model.complete(LanguageModel.Request.single("x", false))).code());
    }
}
