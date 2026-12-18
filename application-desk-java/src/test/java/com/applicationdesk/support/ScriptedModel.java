package com.applicationdesk.support;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic fake model: answers by recognising a phrase of each prompt template and records every request,
 * so tests can assert on exactly what was sent (prompt-level testing without network or cost).
 */
public class ScriptedModel implements LanguageModel {

    private final Map<String, String> answers = new LinkedHashMap<>();
    public final List<Request> requests = Collections.synchronizedList(new ArrayList<>());
    private String failWhenContains;

    public ScriptedModel on(String phrase, String answer) {
        answers.put(phrase, answer);
        return this;
    }

    public ScriptedModel failWhen(String phrase) {
        this.failWhenContains = phrase;
        return this;
    }

    @Override
    public String complete(Request request) {
        requests.add(request);
        String first = request.turns().get(0).content();
        if (failWhenContains != null && first.contains(failWhenContains)) {
            throw new AiException(AiErrorCode.RATE_LIMITED, null);
        }
        return answers.entrySet().stream().filter(e -> first.contains(e.getKey())).map(Map.Entry::getValue).findFirst().orElse("OK");
    }

    @Override
    public String describe() {
        return "scripted · test";
    }

    public List<String> firstTurns() {
        synchronized (requests) {
            return requests.stream().map(r -> r.turns().get(0).content()).toList();
        }
    }
}
