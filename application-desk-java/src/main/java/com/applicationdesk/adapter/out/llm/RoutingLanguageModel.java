package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The {@link LanguageModel} the application sees. Delegates to whichever provider is connected right now
 * (Strategy pattern with a runtime switch: Settings can change provider without a restart) and retries
 * transient failures (rate limits, timeouts, 5xx, network) with exponential backoff: 0.8 s, 1.6 s, then give up.
 * Permanent failures (bad key, bad model, malformed answer) are not retried.
 */
public class RoutingLanguageModel implements LanguageModel {

    private final AtomicReference<LanguageModel> active = new AtomicReference<>(new NoModel());
    private final AtomicReference<ProviderType> type = new AtomicReference<>(null);
    private final Retry retry;

    public RoutingLanguageModel() {
        this.retry = Retry.of("language-model", RetryConfig.custom()
                .maxAttempts(3)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(800, 2.0))
                .retryOnException(e -> e instanceof AiException a && a.code().transientFailure())
                .build());
    }

    @Override
    public String complete(Request request) {
        LanguageModel target = active.get();
        return Retry.decorateSupplier(retry, () -> target.complete(request)).get();
    }

    @Override
    public String describe() {
        return active.get().describe();
    }

    /** Switch provider atomically; calls already in flight finish on the old one. */
    public void use(ProviderType t, LanguageModel model) {
        active.set(model);
        type.set(t);
    }

    public void disconnect() {
        active.set(new NoModel());
        type.set(null);
    }

    public ProviderType activeType() {
        return type.get();
    }

    public boolean connected() {
        return type.get() != null;
    }
}
