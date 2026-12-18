package com.applicationdesk.application.prompt;

/**
 * One versioned prompt template ({@code ApplicationDesk/prompts/<id>.md}). See {@code specs/AI_CONTRACTS.md}.
 *
 * @param output "json" or "text": what the model must answer with
 * @param schema id of the JSON Schema the answer must satisfy (json prompts only)
 */
public record PromptTemplate(String id, int version, String output, String schema, String usedBy, String description, String body) {

    /** {@code id@version}, stored on every generated application for traceability. */
    public String ref() {
        return id + "@" + version;
    }

    public boolean expectsJson() {
        return "json".equals(output);
    }
}
