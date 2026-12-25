package com.applicationdesk.application.rag;

import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.prompt.PromptRegistry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Multi-query rewriting with the model (prompt {@code rag.multi-query}): synonyms, expanded abbreviations and
 * English translations of the query. Results are cached per query (bounded), and failures return no rewrites.
 */
public final class LlmQueryRewriter implements QueryRewriter {

    private final AiGateway ai;
    private final PromptRegistry prompts;
    private final int n;
    private final Map<String, List<String>> cache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<String>> e) {
            return size() > 500;
        }
    };

    public LlmQueryRewriter(AiGateway ai, PromptRegistry prompts, int n) {
        this.ai = ai;
        this.prompts = prompts;
        this.n = Math.max(1, Math.min(n, 5));
    }

    @Override
    public List<String> rewrite(String query) {
        String key = query.strip().toLowerCase(Locale.ROOT);
        synchronized (cache) {
            List<String> hit = cache.get(key);
            if (hit != null) {
                return hit;
            }
        }
        List<String> out = new ArrayList<>();
        try {
            var r = ai.json(PromptIds.RAG_MULTI_QUERY, prompts.render(PromptIds.RAG_MULTI_QUERY, Map.of("query", query, "n", n)));
            r.path("queries").forEach(q -> {
                String s = q.asText("").strip();
                if (!s.isEmpty() && !s.equalsIgnoreCase(query.strip()) && out.size() < n) {
                    out.add(s);
                }
            });
        } catch (AiException e) {
            return List.of();
        }
        synchronized (cache) {
            cache.put(key, List.copyOf(out));
        }
        return out;
    }
}
