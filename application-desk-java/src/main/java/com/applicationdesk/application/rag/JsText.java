package com.applicationdesk.application.rag;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converts generic JSON values to text the way JavaScript's {@code String(v)} does, so chunk texts (and therefore
 * retrieval results and prompts) are identical to the browser app's.
 */
final class JsText {
    private JsText() {
    }

    static String of(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Double d && d == Math.rint(d) && !d.isInfinite() && Math.abs(d) < 1e15) {
            return String.valueOf(d.longValue()); // JS prints 3.0 as "3"
        }
        if (v instanceof List<?> l) {
            return l.stream().map(x -> x == null ? "" : of(x)).collect(Collectors.joining(","));
        }
        if (v instanceof Map<?, ?>) {
            return "[object Object]";
        }
        return String.valueOf(v);
    }

    /** JavaScript truthiness for JSON values ([] and {} are truthy, "" and 0 are not). */
    static boolean truthy(Object v) {
        if (v == null) {
            return false;
        }
        if (v instanceof Boolean b) {
            return b;
        }
        if (v instanceof String s) {
            return !s.isEmpty();
        }
        if (v instanceof Number n) {
            return n.doubleValue() != 0 && !Double.isNaN(n.doubleValue());
        }
        return true;
    }

    /** {@code typeof x === "object"} in JS: maps, lists and null. */
    static boolean isObjectLike(Object v) {
        return v == null || v instanceof Map<?, ?> || v instanceof List<?>;
    }
}
