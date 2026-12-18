package com.applicationdesk.domain.model;

import java.time.Instant;

/** One chat message (per-application chat or history chat). */
public record ChatTurn(Role role, String content, Instant at) {
    public enum Role { USER, ASSISTANT }

    public ChatTurn {
        role = role == null ? Role.USER : role;
        content = Lists.text(content);
        at = at == null ? Instant.EPOCH : at;
    }
}
