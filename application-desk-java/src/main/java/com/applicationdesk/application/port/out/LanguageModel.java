package com.applicationdesk.application.port.out;

import java.util.List;

/**
 * A chat-style foundation model. Implementations: Anthropic Messages API, OpenAI-compatible APIs, the local
 * Claude Code CLI login, and a deterministic demo model (see {@code adapter.out.llm}).
 */
public interface LanguageModel {

    /** One request: the conversation so far (the last message is the user's) and output hints. */
    record Request(List<Turn> turns, boolean expectJson, int maxTokens) {
        public Request {
            turns = List.copyOf(turns);
            if (turns.isEmpty()) {
                throw new IllegalArgumentException("A model request needs at least one message");
            }
        }

        public static Request single(String prompt, boolean expectJson) {
            return new Request(List.of(Turn.user(prompt)), expectJson, expectJson ? 8000 : 4000);
        }
    }

    record Turn(String role, String content) {
        public static Turn user(String c) {
            return new Turn("user", c);
        }

        public static Turn assistant(String c) {
            return new Turn("assistant", c);
        }
    }

    /** Raw text answer. Implementations throw {@link com.applicationdesk.application.ai.AiException} with a code. */
    String complete(Request request);

    /** Human-readable "provider · model", shown in traces and settings. */
    String describe();
}
