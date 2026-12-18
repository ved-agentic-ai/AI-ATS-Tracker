package com.applicationdesk.domain.model;

import java.time.Instant;

/** One message in a recruiter conversation ({@code from} = ME or THEM). */
public record Message(Party from, String name, Instant at, String text) {
    public enum Party { ME, THEM }

    public Message {
        from = from == null ? Party.THEM : from;
        name = Lists.text(name);
        at = at == null ? Instant.EPOCH : at;
        text = Lists.text(text);
    }
}
