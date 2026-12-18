package com.applicationdesk.adapter.out.llm;

/** Model providers the service can talk to. */
public enum ProviderType {
    /** Anthropic Messages API with an API key. */
    ANTHROPIC,
    /** Any OpenAI-compatible chat/completions API: OpenAI, Gemini, OpenRouter, Ollama, LM Studio, Groq, a Bedrock gateway. */
    OPENAI_COMPATIBLE,
    /** The local Claude Code CLI, using the login of the person running the service (no API key needed). */
    CLAUDE_CODE,
    /** Deterministic offline model for demos and end-to-end tests. Never used unless chosen explicitly. */
    DEMO
}
