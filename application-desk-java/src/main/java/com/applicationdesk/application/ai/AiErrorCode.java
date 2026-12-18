package com.applicationdesk.application.ai;

/**
 * Normalised failure reasons of model calls (same codes as the browser app's {@code claudeErr}).
 * The web layer maps each to an HTTP status and a message that tells the user what to do.
 */
public enum AiErrorCode {
    NO_AI("No AI model is connected. Open Settings and connect Claude Code, or add an API key.", 503),
    BAD_KEY("The API key was refused. Check it in Settings.", 502),
    BAD_MODEL("The model name is not available for this key. Pick another model in Settings.", 502),
    RATE_LIMITED("The model provider is rate-limiting requests. Wait a minute and try again.", 429),
    NETWORK("The model provider could not be reached. Check the connection and try again.", 504),
    TIMEOUT("The model took too long to answer. Try again.", 504),
    INVALID_JSON("The model's answer was cut short or malformed, so nothing was saved. Try again.", 502),
    PROVIDER_ERROR("The model provider returned an error. Try again later.", 502),
    CANCELLED("The request was cancelled.", 499);

    private final String userMessage;
    private final int httpStatus;

    AiErrorCode(String userMessage, int httpStatus) {
        this.userMessage = userMessage;
        this.httpStatus = httpStatus;
    }

    public String userMessage() {
        return userMessage;
    }

    public int httpStatus() {
        return httpStatus;
    }

    /** Transient failures are worth retrying (Resilience4j retry in the adapter). */
    public boolean transientFailure() {
        return this == RATE_LIMITED || this == NETWORK || this == TIMEOUT || this == PROVIDER_ERROR;
    }
}
