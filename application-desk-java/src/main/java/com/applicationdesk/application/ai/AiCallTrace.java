package com.applicationdesk.application.ai;

import java.time.Instant;
import java.util.List;

/** One model call, for the AI activity view, metrics and audits. Contains no prompt text (privacy). */
public record AiCallTrace(String ownerId, String promptId, int promptVersion, String model, Instant startedAt,
                          long durationMs, int promptChars, int answerChars, boolean ok, String errorCode,
                          List<String> issues) {
    public AiCallTrace {
        issues = issues == null ? List.of() : List.copyOf(issues);
    }
}
