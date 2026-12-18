package com.applicationdesk.config;

import com.applicationdesk.adapter.out.embedding.HashingEmbeddingModel;
import com.applicationdesk.adapter.out.embedding.InMemoryEmbeddingCache;
import com.applicationdesk.adapter.out.embedding.OpenAiCompatibleEmbeddingModel;
import com.applicationdesk.adapter.out.persistence.ChunkEmbeddingJpa;
import com.applicationdesk.adapter.out.persistence.JpaEmbeddingCache;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.evaluation.RagEvaluationService;
import com.applicationdesk.application.evaluation.RagasEvaluator;
import com.applicationdesk.application.port.out.EmbeddingCache;
import com.applicationdesk.application.port.out.EmbeddingModel;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.rag.CachedEmbedder;
import com.applicationdesk.application.rag.LlmQueryRewriter;
import com.applicationdesk.application.rag.LlmReranker;
import com.applicationdesk.application.rag.RetrievalSettings;
import com.applicationdesk.application.rag.Retriever;
import com.applicationdesk.application.rag.RetrieverFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Retrieval wiring (Phase 2): embedding model + cache, the retrieval pipeline assembled from {@code app.rag.*},
 * and the RAG evaluation services. The resulting {@link Retriever} replaces Phase 1's plain BM25 for every caller.
 */
@Configuration
public class RagConfig {

    private static final Logger log = LoggerFactory.getLogger(RagConfig.class);

    @Bean
    EmbeddingModel embeddingModel(AppProperties props) {
        AppProperties.Embedding e = props.rag().embedding();
        if ("openai-compatible".equalsIgnoreCase(e.provider()) || "openai".equalsIgnoreCase(e.provider())) {
            String base = e.baseUrl() == null || e.baseUrl().isBlank() ? "https://api.openai.com/v1" : e.baseUrl().replaceAll("/+$", "");
            String key = e.apiKey() != null && !e.apiKey().isBlank() ? e.apiKey() : System.getenv("OPENAI_API_KEY");
            JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
            f.setReadTimeout(Duration.ofSeconds(60));
            String model = e.model() == null || e.model().isBlank() ? "text-embedding-3-small" : e.model();
            return new OpenAiCompatibleEmbeddingModel(RestClient.builder().baseUrl(base).requestFactory(f).build(), key, model, e.dimensions());
        }
        return new HashingEmbeddingModel(e.dimensions());
    }

    /** Local hashing vectors are cheaper to recompute than to store; remote vectors are persisted. */
    @Bean
    EmbeddingCache embeddingCache(EmbeddingModel model, ChunkEmbeddingJpa jpa) {
        return model instanceof HashingEmbeddingModel ? new InMemoryEmbeddingCache(50_000) : new JpaEmbeddingCache(jpa);
    }

    @Bean
    CachedEmbedder cachedEmbedder(EmbeddingModel model, EmbeddingCache cache) {
        return new CachedEmbedder(model, cache);
    }

    @Bean
    RetrievalSettings retrievalSettings(AppProperties props) {
        AppProperties.Rag r = props.rag();
        return RetrievalSettings.parse(r.mode(), r.reranker(), r.mmrLambda(), r.multiQuery(), r.candidates(), r.minSimilarity());
    }

    @Bean
    RetrieverFactory retrieverFactory(CachedEmbedder embedder, AiGateway ai, PromptRegistry prompts) {
        return new RetrieverFactory(embedder, new LlmReranker(ai, prompts), new LlmQueryRewriter(ai, prompts, 3));
    }

    @Bean
    Retriever retriever(RetrieverFactory factory, RetrievalSettings settings, EmbeddingModel model) {
        log.info("Retrieval pipeline: {} (embeddings: {})", settings.describe(), model.id());
        return factory.build(settings);
    }

    @Bean
    RagasEvaluator ragasEvaluator(AiGateway ai, PromptRegistry prompts, CachedEmbedder embedder) {
        return new RagasEvaluator(ai, prompts, embedder, 3);
    }

    @Bean
    RagEvaluationService ragEvaluationService(ObjectMapper mapper, RetrieverFactory factory, RetrievalSettings settings, EmbeddingModel model,
                                              AiGateway ai, PromptFactory prompts, RagasEvaluator ragas, AppProperties props, Clock clock) {
        AppProperties.Evaluation g = props.rag().evaluation();
        return new RagEvaluationService(() -> RagConfig.class.getClassLoader().getResourceAsStream("evaluation/rag-golden.json"), mapper, factory,
                settings, model.id(), ai, prompts, ragas, new RagEvaluationService.Gates(g.faithfulnessGate(), g.contextRecallGate(), g.retrievalRecallGate()),
                clock);
    }
}
