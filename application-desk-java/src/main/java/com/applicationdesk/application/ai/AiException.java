package com.applicationdesk.application.ai;

/** A model call failed for a known reason ({@link AiErrorCode}). */
public class AiException extends RuntimeException {
    private final AiErrorCode code;

    public AiException(AiErrorCode code, String detail) {
        super(detail == null ? code.userMessage() : detail);
        this.code = code;
    }

    public AiException(AiErrorCode code, String detail, Throwable cause) {
        super(detail == null ? code.userMessage() : detail, cause);
        this.code = code;
    }

    public AiErrorCode code() {
        return code;
    }
}
