package com.applicationdesk.domain.model;

import java.util.List;
import java.util.Objects;

/** Small helpers that keep the records' compact constructors short and consistent. */
final class Lists {
    private Lists() {
    }

    /** Null-safe immutable copy; {@code null} elements are dropped. */
    static <T> List<T> copy(List<T> in) {
        return in == null ? List.of() : in.stream().filter(Objects::nonNull).toList();
    }

    /** Null becomes the empty string, so text fields are never null. */
    static String text(String s) {
        return s == null ? "" : s;
    }
}
