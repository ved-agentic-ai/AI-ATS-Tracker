package com.applicationdesk.application.port.in;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * F-AI-03: model calls prepared by the browser app when the service serves it. The browser renders its prompts as it
 * always does; the service only supplies the model (for example the local Claude Code login or a key kept in AWS
 * Secrets Manager), so a browser never needs a key, and every call is traced like the service's own.
 */
public interface RelayCompletionUseCase {

    record Message(String role, String content) {
    }

    record Command(String promptId, List<Message> input, boolean json) {
        public Command {
            input = input == null ? List.of() : List.copyOf(input);
        }
    }

    record Result(String text, JsonNode json, String prompt, List<String> contractIssues) {
    }

    Result complete(Command command);
}
