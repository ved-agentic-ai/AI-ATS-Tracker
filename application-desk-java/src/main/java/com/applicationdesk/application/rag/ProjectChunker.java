package com.applicationdesk.application.rag;

import com.applicationdesk.domain.model.ProjectNote;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Splits a knowledge-base entry into chunks by its structure (DOMAIN_RULES §3, port of {@code projectChunks}).
 *
 * <p>Why structure-aware chunking instead of fixed-size windows: project notes are already organised by topic
 * (problem, architecture, decisions, metrics...). One chunk per topic keeps each piece of evidence coherent and
 * makes citations meaningful ("Screening Gateway API — decisions 1").
 * <ul>
 *   <li>JSON object: one <b>overview</b> chunk from the headline fields, then one chunk per other field;
 *       a list of objects gives one chunk per item.</li>
 *   <li>Plain text: paragraphs merged up to ~1,200 characters.</li>
 *   <li>{@code id} and {@code toConfirm} are never indexed: unconfirmed facts must not reach a prompt.</li>
 * </ul>
 */
public final class ProjectChunker {

    static final List<String> HEAD_KEYS = List.of("title", "oneLiner", "clientLabel", "period", "role", "domain", "problem", "architecture");
    static final int TEXT_CHUNK_CHARS = 1200;

    public List<Chunk> chunk(ProjectNote p) {
        String title = p.title();
        List<Chunk> out = new ArrayList<>();
        Object d = p.content();
        if (d instanceof Map<?, ?> map) {
            push(out, p, title, "overview", HEAD_KEYS.stream().filter(k -> JsText.truthy(map.get(k)))
                    .map(k -> k + ": " + JsText.of(map.get(k))).collect(Collectors.joining("\n")));
            for (Map.Entry<?, ?> e : map.entrySet()) {
                String k = String.valueOf(e.getKey());
                if (HEAD_KEYS.contains(k) || k.equals("id") || k.equals("toConfirm")) {
                    continue;
                }
                Object v = e.getValue();
                if (v instanceof List<?> list && !list.isEmpty() && JsText.isObjectLike(list.get(0))) {
                    for (int i = 0; i < list.size(); i++) {
                        push(out, p, title, k + " " + (i + 1), flatten(list.get(i)));
                    }
                } else {
                    push(out, p, title, k, flatten(v));
                }
            }
        } else {
            String txt = d instanceof String s ? s : flatten(d);
            StringBuilder buf = new StringBuilder();
            for (String par : txt.split("\\n\\s*\\n", -1)) {
                if (buf.length() + par.length() > TEXT_CHUNK_CHARS && !buf.isEmpty()) {
                    push(out, p, title, "", buf.toString());
                    buf.setLength(0);
                }
                buf.append(buf.isEmpty() ? "" : "\n\n").append(par);
            }
            push(out, p, title, "", buf.toString());
        }
        return out;
    }

    /** Nested JSON → readable "key: value" lines (port of {@code flattenText}). */
    static String flatten(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof List<?> l) {
            return l.stream().map(x -> JsText.isObjectLike(x) ? flatten(x) : "- " + JsText.of(x)).collect(Collectors.joining("\n"));
        }
        if (v instanceof Map<?, ?> m) {
            return m.entrySet().stream()
                    .filter(e -> !"toConfirm".equals(e.getKey()) && !"id".equals(e.getKey()))
                    .map(e -> JsText.isObjectLike(e.getValue()) ? e.getKey() + ":\n" + flatten(e.getValue()) : e.getKey() + ": " + JsText.of(e.getValue()))
                    .collect(Collectors.joining("\n"));
        }
        return JsText.of(v);
    }

    private static void push(List<Chunk> out, ProjectNote p, String title, String part, String text) {
        String t = text == null ? "" : text.strip();
        if (!t.isEmpty()) {
            out.add(new Chunk(Chunk.Source.PROJECT, p.id(), title + (part.isEmpty() ? "" : " — " + part), t, null));
        }
    }
}
