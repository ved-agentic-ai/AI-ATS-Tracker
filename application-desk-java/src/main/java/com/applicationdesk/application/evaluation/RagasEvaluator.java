package com.applicationdesk.application.evaluation;

import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.rag.CachedEmbedder;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.ChunkFormatter;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * RAGAS-style metrics for one (question, retrieved contexts, answer, reference) sample, computed with an LLM judge
 * through {@link AiGateway} (so judge prompts are versioned, contract-checked and traced like every other prompt).
 *
 * <table>
 *   <caption>Metrics</caption>
 *   <tr><th>Metric</th><th>Computation</th></tr>
 *   <tr><td>faithfulness</td><td>judge splits the answer into claims and checks each against the contexts;
 *       supported / total</td></tr>
 *   <tr><td>answer relevancy</td><td>judge writes n questions the answer responds to; mean cosine similarity of
 *       their embeddings with the real question; 0 if the answer is noncommittal</td></tr>
 *   <tr><td>context precision</td><td>judge marks each retrieved chunk useful or not for the reference; average
 *       precision over the ranks of useful chunks (rewards useful chunks ranked first)</td></tr>
 *   <tr><td>context recall</td><td>judge splits the reference into statements; share attributable to the
 *       contexts</td></tr>
 * </table>
 * A metric is {@code null} when it cannot be computed (no claims, judge failure); aggregates skip nulls.
 * With the local hashing embeddings, answer-relevancy values run lower than with a neural embedding model; compare
 * runs only with the same embedding model.
 */
public final class RagasEvaluator {

    public record Sample(String id, String question, List<Chunk> contexts, String answer, String reference) {
    }

    public record Scores(String id, Double faithfulness, Double answerRelevancy, Double contextPrecision, Double contextRecall,
                         List<String> unsupportedClaims) {
    }

    private final AiGateway ai;
    private final PromptRegistry prompts;
    private final CachedEmbedder embedder;
    private final int generatedQuestions;

    public RagasEvaluator(AiGateway ai, PromptRegistry prompts, CachedEmbedder embedder, int generatedQuestions) {
        this.ai = ai;
        this.prompts = prompts;
        this.embedder = embedder;
        this.generatedQuestions = Math.max(1, generatedQuestions);
    }

    public Scores score(Sample s) {
        String context = ChunkFormatter.format(s.contexts());
        List<String> unsupported = new ArrayList<>();
        Double faith = faithfulness(s.answer(), context, unsupported);
        return new Scores(s.id(), faith, answerRelevancy(s.question(), s.answer()), contextPrecision(s), contextRecall(s.reference(), context),
                unsupported);
    }

    Double faithfulness(String answer, String context, List<String> unsupportedOut) {
        JsonNode r = judge(PromptIds.EVAL_FAITHFULNESS, Map.of("answer", answer, "context", context.isEmpty() ? "(no context retrieved)" : context));
        if (r == null || r.path("claims").isEmpty()) {
            return null;
        }
        int total = 0, supported = 0;
        for (JsonNode c : r.path("claims")) {
            total++;
            if (c.path("supported").asBoolean(false)) {
                supported++;
            } else {
                unsupportedOut.add(c.path("claim").asText(""));
            }
        }
        return (double) supported / total;
    }

    Double answerRelevancy(String question, String answer) {
        JsonNode r = judge(PromptIds.EVAL_ANSWER_QUESTIONS, Map.of("answer", answer, "n", generatedQuestions));
        if (r == null) {
            return null;
        }
        if (r.path("noncommittal").asBoolean(false)) {
            return 0.0;
        }
        List<String> qs = new ArrayList<>();
        r.path("questions").forEach(q -> qs.add(q.asText("")));
        qs.removeIf(String::isBlank);
        if (qs.isEmpty()) {
            return null;
        }
        float[] target = embedder.embed(question);
        return embedder.embed(qs).stream().mapToDouble(v -> CachedEmbedder.cosine(v, target)).average().orElse(0);
    }

    Double contextPrecision(Sample s) {
        if (s.contexts().isEmpty()) {
            return 0.0;
        }
        String passages = IntStream.range(0, s.contexts().size())
                .mapToObj(i -> "[" + (i + 1) + "] " + s.contexts().get(i).title() + "\n" + s.contexts().get(i).text()).collect(Collectors.joining("\n\n"));
        JsonNode r = judge(PromptIds.EVAL_CONTEXT_RELEVANCE, Map.of("question", s.question(), "reference", s.reference(), "passages", passages));
        if (r == null) {
            return null;
        }
        boolean[] rel = new boolean[s.contexts().size()];
        for (JsonNode v : r.path("verdicts")) {
            int i = v.path("i").asInt(0) - 1;
            if (i >= 0 && i < rel.length) {
                rel[i] = v.path("relevant").asBoolean(false);
            }
        }
        return averagePrecision(rel);
    }

    /** AP = Σ_k precision@k · rel_k / (number of relevant items). */
    static double averagePrecision(boolean[] rel) {
        int hits = 0;
        double sum = 0;
        for (int k = 0; k < rel.length; k++) {
            if (rel[k]) {
                hits++;
                sum += (double) hits / (k + 1);
            }
        }
        return hits == 0 ? 0 : sum / hits;
    }

    Double contextRecall(String reference, String context) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        JsonNode r = judge(PromptIds.EVAL_CONTEXT_RECALL, Map.of("reference", reference, "context", context.isEmpty() ? "(no context retrieved)" : context));
        if (r == null || r.path("statements").isEmpty()) {
            return null;
        }
        int total = 0, attributed = 0;
        for (JsonNode st : r.path("statements")) {
            total++;
            if (st.path("attributed").asBoolean(false)) {
                attributed++;
            }
        }
        return (double) attributed / total;
    }

    private JsonNode judge(String promptId, Map<String, ?> vars) {
        try {
            return ai.json(promptId, prompts.render(promptId, vars));
        } catch (AiException e) {
            return null; // a failed judgement is "unknown", never a fake 0 or 1
        }
    }
}
