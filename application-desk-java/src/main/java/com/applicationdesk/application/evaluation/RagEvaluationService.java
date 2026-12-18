package com.applicationdesk.application.evaluation;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.Retriever;
import com.applicationdesk.application.rag.RetrievalSettings;
import com.applicationdesk.application.rag.RetrieverFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Runs the RAG evaluation end to end on the golden set:
 * <ol>
 *   <li><b>Retrieval benchmark</b> (no model): BM25 baseline vs. the configured pipeline: hit rate, recall, precision,
 *       MRR, nDCG at k.</li>
 *   <li><b>Generation with RAG</b>: for each question, retrieve with the configured pipeline and answer with the real
 *       "Ask your history" prompt ({@code chat.history}), i.e. the production RAG path.</li>
 *   <li><b>RAGAS</b>: faithfulness, answer relevancy, context precision, context recall per sample, then means and
 *       pass/fail against the quality gates.</li>
 * </ol>
 */
public final class RagEvaluationService {

    public record Gates(double faithfulness, double contextRecall, double retrievalRecall) {
    }

    public record RagasSummary(Double faithfulness, Double answerRelevancy, Double contextPrecision, Double contextRecall, int samples) {
    }

    public record Report(Instant at, String model, String pipeline, String embeddingModel, List<RetrievalEvaluator.Report> retrieval,
                         RagasSummary ragas, List<RagasEvaluator.Scores> samples, Map<String, Boolean> gates, Map<String, String> promptVersions) {
    }

    private final Supplier<InputStream> goldenSet;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    private final RetrieverFactory factory;
    private final RetrievalSettings settings;
    private final String embeddingModelId;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final RagasEvaluator ragas;
    private final Gates gates;
    private final Clock clock;

    public RagEvaluationService(Supplier<InputStream> goldenSet, com.fasterxml.jackson.databind.ObjectMapper mapper, RetrieverFactory factory,
                                RetrievalSettings settings, String embeddingModelId, AiGateway ai, PromptFactory prompts, RagasEvaluator ragas,
                                Gates gates, Clock clock) {
        this.goldenSet = goldenSet;
        this.mapper = mapper;
        this.factory = factory;
        this.settings = settings;
        this.embeddingModelId = embeddingModelId;
        this.ai = ai;
        this.prompts = prompts;
        this.ragas = ragas;
        this.gates = gates;
        this.clock = clock;
    }

    public RagGoldenSet load() {
        try (InputStream in = Objects.requireNonNull(goldenSet.get(), "golden set missing")) {
            return RagGoldenSet.load(in, mapper);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Retrieval only: deterministic, free, fast. */
    public List<RetrievalEvaluator.Report> retrieval(int k) {
        RagGoldenSet set = load();
        RetrievalEvaluator ev = new RetrievalEvaluator();
        List<RetrievalEvaluator.Report> out = new ArrayList<>();
        out.add(ev.evaluate("bm25 (baseline)", factory.build(RetrievalSettings.parse("bm25", "none", 1, false, settings.candidates(), settings.minSimilarity())), set, k));
        out.add(ev.evaluate(settings.describe() + " (configured)", factory.build(settings), set, k));
        return out;
    }

    /** Full evaluation; {@code limit} bounds the number of questions sent to the model (cost control). */
    public Report full(int k, int limit) {
        RagGoldenSet set = load();
        List<RetrievalEvaluator.Report> retrieval = retrieval(k);
        Retriever retriever = factory.build(settings);
        List<Chunk> corpus = set.corpus();
        List<RagasEvaluator.Scores> scores = new ArrayList<>();
        Instant today = clock.instant();
        for (RagGoldenSet.Question q : set.questions().stream().limit(Math.max(1, limit)).toList()) {
            List<Chunk> hits = retriever.retrieve(q.question(), corpus, 14, 16_000);
            String ctx = prompts.chatHistoryContext(today, set.applications(), hits);
            String answer = ai.conversation(PromptIds.CHAT_HISTORY, PromptFactory.chatTurns(ctx,
                    List.of(new com.applicationdesk.domain.model.ChatTurn(com.applicationdesk.domain.model.ChatTurn.Role.USER, q.question(), today))));
            scores.add(ragas.score(new RagasEvaluator.Sample(q.id(), q.question(), hits.subList(0, Math.min(6, hits.size())), answer, q.reference())));
        }
        RagasSummary summary = new RagasSummary(mean(scores, RagasEvaluator.Scores::faithfulness), mean(scores, RagasEvaluator.Scores::answerRelevancy),
                mean(scores, RagasEvaluator.Scores::contextPrecision), mean(scores, RagasEvaluator.Scores::contextRecall), scores.size());
        Map<String, Boolean> pass = new LinkedHashMap<>();
        pass.put("faithfulness >= " + gates.faithfulness(), summary.faithfulness() != null && summary.faithfulness() >= gates.faithfulness());
        pass.put("context recall >= " + gates.contextRecall(), summary.contextRecall() != null && summary.contextRecall() >= gates.contextRecall());
        pass.put("retrieval recall@" + k + " >= " + gates.retrievalRecall(), retrieval.get(1).overall().recall() >= gates.retrievalRecall());
        Map<String, String> versions = new LinkedHashMap<>();
        for (String id : List.of(PromptIds.CHAT_HISTORY, PromptIds.EVAL_FAITHFULNESS, PromptIds.EVAL_ANSWER_QUESTIONS, PromptIds.EVAL_CONTEXT_RELEVANCE,
                PromptIds.EVAL_CONTEXT_RECALL)) {
            versions.put(id, prompts.ref(id));
        }
        return new Report(today, ai.modelName(), settings.describe(), embeddingModelId, retrieval, summary, scores, pass, versions);
    }

    private static Double mean(List<RagasEvaluator.Scores> s, java.util.function.Function<RagasEvaluator.Scores, Double> f) {
        var vals = s.stream().map(f).filter(Objects::nonNull).mapToDouble(Double::doubleValue).toArray();
        return vals.length == 0 ? null : java.util.Arrays.stream(vals).average().orElse(0);
    }
}
