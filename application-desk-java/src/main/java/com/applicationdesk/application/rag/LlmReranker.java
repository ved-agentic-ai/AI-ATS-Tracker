package com.applicationdesk.application.rag;

import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * LLM-as-reranker (listwise scoring): the model grades every candidate 0..3 for the query in one call
 * (prompt {@code rag.rerank}). Highest precision of the rerankers, at the cost of one model call per retrieval.
 * <p>Robustness: passages are truncated, scores outside 0..3 are clamped, missing scores keep the original rank,
 * passages scored 0 are dropped, and any model failure falls back to the incoming order (retrieval never fails
 * because the reranker did).
 */
public final class LlmReranker implements Reranker {

    static final int MAX_PASSAGE_CHARS = 700;
    private final AiGateway ai;
    private final PromptRegistry prompts;

    public LlmReranker(AiGateway ai, PromptRegistry prompts) {
        this.ai = ai;
        this.prompts = prompts;
    }

    @Override
    public List<Chunk> rerank(String query, List<Chunk> candidates) {
        String passages = IntStream.range(0, candidates.size())
                .mapToObj(i -> "[" + (i + 1) + "] " + candidates.get(i).title() + "\n" + cut(candidates.get(i).text()))
                .collect(Collectors.joining("\n\n"));
        JsonNode r;
        try {
            r = ai.json(PromptIds.RAG_RERANK, prompts.render(PromptIds.RAG_RERANK, Map.of("query", query, "passages", passages)));
        } catch (AiException e) {
            return candidates;
        }
        double[] score = new double[candidates.size()];
        java.util.Arrays.fill(score, -1); // "not scored": keeps its place below scored passages of equal rank
        for (JsonNode s : r.path("scores")) {
            int i = s.path("i").asInt(0) - 1;
            if (i >= 0 && i < score.length) {
                score[i] = Math.max(0, Math.min(3, s.path("score").asDouble(0)));
            }
        }
        record Scored(Chunk c, double s, int rank) {
        }
        List<Scored> list = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            if (score[i] != 0) {
                list.add(new Scored(candidates.get(i), score[i] < 0 ? 1.5 : score[i], i));
            }
        }
        list.sort(Comparator.comparingDouble(Scored::s).reversed().thenComparingInt(Scored::rank));
        return list.stream().map(Scored::c).toList();
    }

    private static String cut(String s) {
        return s.length() > MAX_PASSAGE_CHARS ? s.substring(0, MAX_PASSAGE_CHARS) + "…" : s;
    }

    @Override
    public String name() {
        return "llm";
    }
}
