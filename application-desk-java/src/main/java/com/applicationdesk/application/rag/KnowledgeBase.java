package com.applicationdesk.application.rag;

import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.prompt.PromptRegistry;
import java.util.List;
import java.util.Map;

/**
 * Appends retrieved evidence to a prompt (port of {@code withKB}). Where RAG is used and with which k is listed in
 * {@code specs/RAG.md}; the budget is 10,000 characters so evidence never crowds out the posting or the CV.
 */
public final class KnowledgeBase {

    public static final int PROMPT_BUDGET = 10_000;
    private final PromptRegistry prompts;
    private final Retriever retriever;

    public KnowledgeBase(PromptRegistry prompts, Retriever retriever) {
        this.prompts = prompts;
        this.retriever = retriever;
    }

    /** @return the prompt unchanged when nothing relevant is found (no empty evidence block) */
    public String augment(String prompt, String query, int k, List<Chunk> evidence) {
        List<Chunk> hits = retriever.retrieve(query, evidence, k, PROMPT_BUDGET);
        if (hits.isEmpty()) {
            return prompt;
        }
        return prompt + prompts.render(PromptIds.KB_EVIDENCE, Map.of("chunks", ChunkFormatter.format(hits)));
    }

    public Retriever retriever() {
        return retriever;
    }
}
