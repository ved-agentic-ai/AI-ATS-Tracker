package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.client.ClientHttpResponse;

/** Maps provider HTTP failures to the service's error codes (one place, same for every provider). */
final class HttpErrors {
    private HttpErrors() {
    }

    static AiException from(ClientHttpResponse res, String provider) throws IOException {
        int status = res.getStatusCode().value();
        String body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
        String detail = provider + " returned HTTP " + status + (body.isBlank() ? "" : ": " + abbreviate(body));
        AiErrorCode code = switch (status) {
            case 401, 403 -> AiErrorCode.BAD_KEY;
            case 404 -> AiErrorCode.BAD_MODEL;
            case 408 -> AiErrorCode.TIMEOUT;
            case 429, 529 -> AiErrorCode.RATE_LIMITED;
            default -> status == 400 && body.toLowerCase().contains("model") ? AiErrorCode.BAD_MODEL : AiErrorCode.PROVIDER_ERROR;
        };
        return new AiException(code, detail);
    }

    private static String abbreviate(String s) {
        return s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }
}
