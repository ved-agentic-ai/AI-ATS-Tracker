/**
 * Model adapters: implementations of the {@link com.applicationdesk.application.port.out.LanguageModel} port.
 *
 * <pre>
 *                       ┌──────────────────────────────┐
 *  AiGateway ──────────►│ RoutingLanguageModel          │  Strategy + runtime switch + Resilience4j retry
 *                       └──────┬────────┬────────┬──────┘
 *                              │        │        │        │
 *               AnthropicMessages  OpenAiCompatible  ClaudeCodeCli   Demo
 *               (API key)          (OpenAI, Gemini,  (the user's     (offline,
 *                                   OpenRouter,       local Claude    deterministic)
 *                                   Ollama, Bedrock   Code login)
 *                                   gateway…)
 * </pre>
 * Which one is active is decided by {@link com.applicationdesk.adapter.out.llm.ModelConnectionService}:
 * configured provider → environment key → local Claude Code (offered to the user first, or connected automatically
 * when {@code app.ai.claude-code.auto-connect=always}) → none (the API answers "connect a model").
 */
package com.applicationdesk.adapter.out.llm;
