package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.port.in.NotFoundException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns exceptions into RFC 9457 problem details with a message the user can act on. AI failures carry their
 * normalised {@code code} so the UI can react (e.g. open Settings on {@code NO_AI}). Unexpected errors are logged with
 * a stack trace but answered without internals.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(AiException.class)
    ResponseEntity<ProblemDetail> ai(AiException e) {
        log.warn("AI call failed: {} ({})", e.code(), e.getMessage());
        int s = e.code().httpStatus();
        HttpStatus status = s == 499 ? HttpStatus.BAD_REQUEST : HttpStatus.valueOf(s); // 499 "cancelled" is not a standard status
        ProblemDetail p = problem(status, e.code().userMessage(), "ai-" + e.code().name().toLowerCase(java.util.Locale.ROOT));
        p.setProperty("code", e.code().name());
        // The technical reason (e.g. what Claude Code printed), shortened. Shown in the app's AI activity so the user
        // can see *why* a call failed. Messages are built by our adapters: they never contain keys or prompt text.
        if (e.getMessage() != null && !e.getMessage().isBlank()) {
            String r = e.getMessage().strip();
            p.setProperty("reason", r.length() > 500 ? r.substring(0, 500) + "…" : r);
        }
        return ResponseEntity.status(p.getStatus()).body(p);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(NotFoundException e) {
        return respond(problem(HttpStatus.NOT_FOUND, e.getMessage(), "not-found"));
    }

    @ExceptionHandler({IllegalArgumentException.class})
    ResponseEntity<ProblemDetail> badRequest(RuntimeException e) {
        return respond(problem(HttpStatus.BAD_REQUEST, e.getMessage(), "bad-request"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> invalid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream().map(f -> f.getField() + " " + f.getDefaultMessage()).findFirst()
                .orElse("Invalid request");
        return respond(problem(HttpStatus.BAD_REQUEST, msg, "validation"));
    }

    @ExceptionHandler({IllegalStateException.class, JobApplicationRepository.ConcurrentModificationException.class})
    ResponseEntity<ProblemDetail> conflict(RuntimeException e) {
        return respond(problem(HttpStatus.CONFLICT, e.getMessage(), "conflict"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception e) {
        log.error("Unexpected error", e);
        return respond(problem(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Try again.", "internal"));
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String type) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detail);
        p.setType(URI.create("https://applicationdesk.dev/problems/" + type));
        return p;
    }

    private static ResponseEntity<ProblemDetail> respond(ProblemDetail p) {
        return ResponseEntity.status(p.getStatus()).body(p);
    }
}
