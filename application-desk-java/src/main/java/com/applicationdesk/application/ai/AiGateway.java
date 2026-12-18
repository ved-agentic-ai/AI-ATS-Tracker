package com.applicationdesk.application.ai;

import com.applicationdesk.application.port.out.AiTraceRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.LanguageModel;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.prompt.PromptTemplate;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Facade over every model call (the Java twin of {@code AIService} in the browser app).
 *
 * <p>Services never call a {@link LanguageModel} directly. Going through here guarantees, for every call:
 * <ol>
 *   <li>the prompt id and <b>version</b> are known (traceability);</li>
 *   <li>JSON answers are parsed tolerantly and checked against their <b>output contract</b>;</li>
 *   <li>duration, sizes, outcome and contract issues are written to the <b>trace</b> (and to metrics by the
 *       trace adapter), success or failure;</li>
 *   <li>failures surface as {@link AiException} with a normalised code.</li>
 * </ol>
 * Retries and circuit breaking live in the model adapter (Resilience4j), so this class stays a pure policy object.
 */
public class AiGateway {

    private final LanguageModel model;
    private final PromptRegistry prompts;
    private final OutputContractValidator contracts;
    private final LooseJsonParser parser;
    private final AiTraceRepository traces;
    private final CurrentUser user;
    private final Clock clock;

    public AiGateway(LanguageModel model, PromptRegistry prompts, OutputContractValidator contracts, LooseJsonParser parser,
                     AiTraceRepository traces, CurrentUser user, Clock clock) {
        this.model = model;
        this.prompts = prompts;
        this.contracts = contracts;
        this.parser = parser;
        this.traces = traces;
        this.user = user;
        this.clock = clock;
    }

    /** A JSON-answer prompt. Returns the parsed answer; contract issues are traced, not thrown. */
    public JsonNode json(String promptId, String prompt) {
        PromptTemplate t = prompts.get(promptId);
        Instant start = clock.instant();
        String raw = null;
        try {
            raw = model.complete(LanguageModel.Request.single(prompt, true));
            JsonNode out = parser.parse(raw);
            List<String> issues = contracts.validate(t.schema(), out);
            trace(t, start, prompt.length(), raw.length(), true, null, issues);
            return out;
        } catch (AiException e) {
            trace(t, start, prompt.length(), raw == null ? 0 : raw.length(), false, e.code().name(), List.of());
            throw e;
        } catch (RuntimeException e) {
            trace(t, start, prompt.length(), 0, false, AiErrorCode.PROVIDER_ERROR.name(), List.of());
            throw new AiException(AiErrorCode.PROVIDER_ERROR, e.getMessage(), e);
        }
    }

    /** A plain-text prompt (gap answers, replies). */
    public String text(String promptId, String prompt) {
        return conversation(promptId, List.of(LanguageModel.Turn.user(prompt)));
    }

    /** A multi-turn conversation whose first turn was rendered from {@code promptId} (chats). */
    public String conversation(String promptId, List<LanguageModel.Turn> turns) {
        PromptTemplate t = prompts.get(promptId);
        Instant start = clock.instant();
        int chars = turns.stream().mapToInt(x -> x.content().length()).sum();
        try {
            String out = model.complete(new LanguageModel.Request(turns, false, 4000));
            trace(t, start, chars, out.length(), true, null, List.of());
            return out.strip();
        } catch (AiException e) {
            trace(t, start, chars, 0, false, e.code().name(), List.of());
            throw e;
        } catch (RuntimeException e) {
            trace(t, start, chars, 0, false, AiErrorCode.PROVIDER_ERROR.name(), List.of());
            throw new AiException(AiErrorCode.PROVIDER_ERROR, e.getMessage(), e);
        }
    }

    public String modelName() {
        return model.describe();
    }

    private void trace(PromptTemplate t, Instant start, int promptChars, int answerChars, boolean ok, String code, List<String> issues) {
        long ms = Math.max(0, clock.millis() - start.toEpochMilli());
        try {
            traces.record(new AiCallTrace(user.id(), t.id(), t.version(), model.describe(), start, ms, promptChars,
                    answerChars, ok, code, issues.size() > 8 ? issues.subList(0, 8) : issues));
        } catch (RuntimeException ignored) {
            // Observability must never break the user's request.
        }
    }
}
