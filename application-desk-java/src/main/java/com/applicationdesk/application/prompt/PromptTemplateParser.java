package com.applicationdesk.application.prompt;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a prompt file: YAML-like front matter between {@code ---} lines, then the template body.
 * Same rules as {@code parsePrompt} in {@code ApplicationDesk/scripts/build.mjs}: the body is everything after the
 * closing {@code ---} line minus one trailing newline. Windows line endings are normalised first, so a checkout
 * with {@code core.autocrlf=true} still renders byte-identical prompts.
 */
public final class PromptTemplateParser {

    private static final Pattern FILE = Pattern.compile("\\A---\\n(.*?)\\n---\\n(.*)\\z", Pattern.DOTALL);

    public PromptTemplate parse(String fileName, String raw) {
        String text = raw.replace("\r\n", "\n");
        Matcher m = FILE.matcher(text);
        if (!m.matches()) {
            throw new IllegalArgumentException(fileName + ": missing front matter");
        }
        Map<String, String> meta = new LinkedHashMap<>();
        for (String line : m.group(1).split("\n")) {
            int i = line.indexOf(':');
            if (i > 0) {
                meta.put(line.substring(0, i).trim(), line.substring(i + 1).trim());
            }
        }
        String id = meta.get("id");
        String version = meta.get("version");
        if (id == null || id.isEmpty() || version == null || version.isEmpty()) {
            throw new IllegalArgumentException(fileName + ": id and version are required");
        }
        String body = m.group(2);
        if (body.endsWith("\n")) {
            body = body.substring(0, body.length() - 1);
        }
        return new PromptTemplate(id, Integer.parseInt(version), meta.getOrDefault("output", "text"),
                meta.get("schema"), meta.getOrDefault("used_by", ""), meta.getOrDefault("description", ""), body);
    }
}
