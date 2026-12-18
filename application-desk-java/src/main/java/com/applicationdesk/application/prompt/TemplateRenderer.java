package com.applicationdesk.application.prompt;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders a template: {@code {{name}}} inserts a value, {@code {{#name}}...{{/name}}} keeps the block only when
 * the value is truthy. A missing value is an error (a silently empty prompt section is a bug that is hard to see).
 *
 * <p>Values are inserted literally: {@code $}, {@code \} and {@code {{x}}} typed by a user stay as typed, because the
 * replacement text is never re-scanned (prompt-injection hygiene, and parity with the JS renderer).
 */
public final class TemplateRenderer {

    private static final Pattern SECTION = Pattern.compile("\\{\\{#(\\w+)\\}\\}(.*?)\\{\\{/\\1\\}\\}", Pattern.DOTALL);
    private static final Pattern VALUE = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    public String render(String body, Map<String, ?> vars) {
        // Pass 1: resolve sections against the template only.
        String withSections = replace(SECTION, body, m -> truthy(vars.get(m.group(1))) ? m.group(2) : "");
        // Pass 2: insert values; inserted text is not scanned again.
        return replace(VALUE, withSections, m -> {
            String k = m.group(1);
            if (!vars.containsKey(k)) {
                throw new IllegalArgumentException("Prompt variable missing: " + k);
            }
            return String.valueOf(vars.get(k));
        });
    }

    /** JavaScript truthiness, so templates behave the same in both runtimes. */
    static boolean truthy(Object v) {
        if (v == null) {
            return false;
        }
        if (v instanceof Boolean b) {
            return b;
        }
        if (v instanceof CharSequence s) {
            return !s.isEmpty();
        }
        if (v instanceof Number n) {
            return n.doubleValue() != 0 && !Double.isNaN(n.doubleValue());
        }
        return true;
    }

    private static String replace(Pattern p, String input, java.util.function.Function<Matcher, String> f) {
        Matcher m = p.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(f.apply(m)));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
