package com.applicationdesk.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration ({@code app.*} in application.yml). Secrets (API keys) come from environment variables or,
 * on AWS, from Secrets Manager injected as environment variables by ECS; they never live in the repository.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Ai ai, String timeZone, Security security, Rag rag) {

    public AppProperties {
        ai = ai == null ? new Ai(null, null, null, null, null, null) : ai;
        timeZone = timeZone == null || timeZone.isBlank() ? "Europe/Stockholm" : timeZone;
        security = security == null ? new Security(null, null, null) : security;
        rag = rag == null ? new Rag(null, null, 1.0, false, 30, 0.05, null, null) : rag;
    }

    /**
     * Retrieval pipeline (Phase 2). Defaults: hybrid BM25 + dense with RRF, no reranker, no MMR, no multi-query,
     * local hashing embeddings: the best pipeline in the offline benchmark that needs no paid calls (specs/RAG.md §5).
     */
    public record Rag(String mode, String reranker, double mmrLambda, boolean multiQuery, int candidates, double minSimilarity,
                      Embedding embedding, Evaluation evaluation) {
        public Rag {
            mode = mode == null || mode.isBlank() ? "hybrid" : mode;
            reranker = reranker == null || reranker.isBlank() ? "none" : reranker;
            mmrLambda = mmrLambda <= 0 ? 1.0 : mmrLambda;
            candidates = candidates <= 0 ? 30 : candidates;
            minSimilarity = minSimilarity <= 0 ? 0.05 : minSimilarity;
            embedding = embedding == null ? new Embedding(null, null, null, null, 0) : embedding;
            evaluation = evaluation == null ? new Evaluation(0, 0, 0) : evaluation;
        }
    }

    /** @param provider local (hashing, offline) | openai-compatible (OpenAI, Ollama, Gemini, Bedrock gateway) */
    public record Embedding(String provider, String model, String baseUrl, String apiKey, int dimensions) {
        public Embedding {
            provider = provider == null || provider.isBlank() ? "local" : provider;
            dimensions = dimensions <= 0 ? 1024 : dimensions;
        }
    }

    /** Quality gates for the RAG evaluation report. */
    public record Evaluation(double faithfulnessGate, double contextRecallGate, double retrievalRecallGate) {
        public Evaluation {
            faithfulnessGate = faithfulnessGate <= 0 ? 0.9 : faithfulnessGate;
            contextRecallGate = contextRecallGate <= 0 ? 0.85 : contextRecallGate;
            retrievalRecallGate = retrievalRecallGate <= 0 ? 0.85 : retrievalRecallGate;
        }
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
    /**
     * Who may call the service.
     *
     * @param localUserId owner id in {@code local} mode (single user on this machine)
     * @param mode        {@code local} (no sign-in, for a laptop) or {@code cognito} (Amazon Cognito: browser sign-in
     *                    through the hosted UI, and Bearer JWTs for API clients)
     * @param logoutUrl   where to send the browser after sign-out in {@code cognito} mode (the Cognito /logout URL)
     */
    public record Security(String localUserId, String mode, String logoutUrl) {
        public Security {
            localUserId = localUserId == null || localUserId.isBlank() ? "local-user" : localUserId;
            mode = mode == null || mode.isBlank() ? "local" : mode.strip().toLowerCase(java.util.Locale.ROOT);
            if (!mode.equals("local") && !mode.equals("cognito")) {
                throw new IllegalArgumentException("app.security.mode must be local or cognito, not " + mode);
            }
            logoutUrl = logoutUrl == null ? "" : logoutUrl;
        }
    }
}
