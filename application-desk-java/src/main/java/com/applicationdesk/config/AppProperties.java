package com.applicationdesk.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration ({@code app.*} in application.yml). Secrets (API keys) come from environment variables or,
 * on AWS, from Secrets Manager injected as environment variables by ECS; they never live in the repository.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Ai ai, String timeZone, Security security) {

    public AppProperties {
        ai = ai == null ? new Ai(null, null, null, null, null, null) : ai;
        timeZone = timeZone == null || timeZone.isBlank() ? "Europe/Stockholm" : timeZone;
        security = security == null ? new Security(null) : security;
    }

    /**
     * @param provider   anthropic | openai | claude-code | demo | (empty = decide at start-up, see ModelConnectionService)
     * @param apiKey     key for anthropic/openai-compatible providers
     * @param model      model name for the provider
     * @param baseUrl    API root for openai-compatible providers (OpenAI, Gemini, OpenRouter, Ollama, Bedrock gateway)
     * @param timeout    per-call timeout
     * @param claudeCode local Claude Code CLI settings
     */
    public record Ai(String provider, String apiKey, String model, String baseUrl, Duration timeout, ClaudeCode claudeCode) {
        public Ai {
            timeout = timeout == null ? Duration.ofSeconds(180) : timeout;
            claudeCode = claudeCode == null ? new ClaudeCode(null, null, null) : claudeCode;
        }
    }

    /**
     * @param executable  path or name of the CLI ({@code claude})
     * @param model       optional model alias passed with {@code --model}
     * @param autoConnect ask (default: the UI asks the user) | always | never
     */
    public record ClaudeCode(String executable, String model, String autoConnect) {
        public ClaudeCode {
            executable = executable == null || executable.isBlank() ? "claude" : executable;
            autoConnect = autoConnect == null || autoConnect.isBlank() ? "ask" : autoConnect;
        }
    }

    /** @param localUserId owner id used when no identity provider is configured (local, single user) */
    public record Security(String localUserId) {
        public Security {
            localUserId = localUserId == null || localUserId.isBlank() ? "local-user" : localUserId;
        }
    }
}
