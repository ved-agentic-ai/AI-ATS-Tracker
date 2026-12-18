package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.RelayCompletionUseCase;
import com.applicationdesk.application.port.out.LanguageModel;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Checks a browser-prepared call and passes it to the {@link AiGateway}, which traces it under the prompt's id and
 * version and checks JSON answers against the prompt's contract when the prompt is registered here.
 *
 * <p>Limits stop the endpoint from being used as a free, unbounded model proxy: only user / assistant turns, at most
 * 60 turns and 400,000 characters (the app's largest prompt, a CV plus a long job ad, is under 60,000).
 */
public class RelayCompletionService implements RelayCompletionUseCase {

    static final int MAX_TURNS = 60;
    static final int MAX_CHARS = 400_000;
    private static final Pattern PROMPT_ID = Pattern.compile("[a-z0-9][a-z0-9._-]{0,79}");

    private final AiGateway ai;

    public RelayCompletionService(AiGateway ai) {
        this.ai = ai;
    }

    @Override
    public Result complete(Command c) {
        if (c.input().isEmpty() || c.input().size() > MAX_TURNS) {
            throw new IllegalArgumentException("Send between 1 and " + MAX_TURNS + " messages");
        }
        String promptId = c.promptId() == null || c.promptId().isBlank() ? null : c.promptId().strip();
        if (promptId != null && !PROMPT_ID.matcher(promptId).matches()) {
            throw new IllegalArgumentException("Unknown prompt id format");
        }
        long chars = 0;
        List<LanguageModel.Turn> turns = new java.util.ArrayList<>();
        for (Message m : c.input()) {
            if (m == null || m.content() == null || m.content().isBlank()) {
                throw new IllegalArgumentException("Messages must have content");
            }
            if (!"user".equals(m.role()) && !"assistant".equals(m.role())) {
                throw new IllegalArgumentException("Message role must be user or assistant");
            }
            chars += m.content().length();
            turns.add(new LanguageModel.Turn(m.role(), m.content()));
        }
        if (chars > MAX_CHARS) {
            throw new IllegalArgumentException("The request is too long (" + chars + " characters)");
        }
        if (!"user".equals(turns.get(turns.size() - 1).role())) {
            throw new IllegalArgumentException("The last message must be the user's");
        }
        AiGateway.Relayed r = ai.relay(promptId, turns, c.json());
        return new Result(r.text(), r.json(), r.promptRef(), r.contractIssues());
    }
}
