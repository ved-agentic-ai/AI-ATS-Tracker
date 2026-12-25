package com.applicationdesk.domain.model;

/** One header contact line, e.g. {@code Email: alex@example.com}. */
public record Contact(String label, String value) {
    public Contact {
        label = Lists.text(label);
        value = Lists.text(value);
    }
}
