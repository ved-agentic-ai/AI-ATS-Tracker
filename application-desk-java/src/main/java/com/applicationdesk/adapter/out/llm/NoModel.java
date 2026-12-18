package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;

/** Null Object used while no provider is connected: every call fails with a clear "connect a model" message. */
final class NoModel implements LanguageModel {
    @Override
    public String complete(Request request) {
        throw new AiException(AiErrorCode.NO_AI, null);
    }

    @Override
    public String describe() {
        return "Not connected";
    }
}
