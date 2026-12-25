package com.applicationdesk.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * One chat message (per-application chat or history chat). Assistant answers carry {@code sources}: the titles of
 * the retrieved evidence the answer was grounded on (citations), so the user can check where a statement came from.
 */
public record ChatTurn(Role role, String content, Instant at, List<String> sources) {
    public enum Role { USER, ASSISTANT }

    public ChatTurn {
        role = role == null ? Role.USER : role;
        content = Lists.text(content);
        at = at == null ? Instant.EPOCH : at;
        sources = Lists.copy(sources);
    }

    public ChatTurn(Role role, String content, Instant at) {
        this(role, content, at, List.of());
    }
}
