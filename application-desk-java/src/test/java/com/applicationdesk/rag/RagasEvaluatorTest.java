package com.applicationdesk.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.adapter.out.embedding.HashingEmbeddingModel;
import com.applicationdesk.adapter.out.embedding.InMemoryEmbeddingCache;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.ai.LooseJsonParser;
import com.applicationdesk.application.evaluation.RagEvaluationService;
import com.applicationdesk.application.evaluation.RagasEvaluator;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.rag.Bm25Retriever;
import com.applicationdesk.application.rag.CachedEmbedder;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.application.rag.RetrievalSettings;
import com.applicationdesk.application.rag.RetrieverFactory;
import com.applicationdesk.support.InMemoryStores;
import com.applicationdesk.support.ScriptedModel;
import com.applicationdesk.support.TestResources;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** RAGAS metric math with a scripted judge: every number below can be checked by hand. */
class RagasEvaluatorTest {

    private final ScriptedModel judge = new ScriptedModel()
            .on("You are a strict fact-checking judge", "{\"claims\":[{\"claim\":\"Robin asked about relocation\",\"supported\":true},"
                    + "{\"claim\":\"The salary is 80k\",\"supported\":false},{\"claim\":\"The client is a bank\",\"supported\":true},{\"claim\":\"It is permanent\",\"supported\":true}]}")
            .on("Read the answer and write", "{\"questions\":[\"What did Robin ask me about relocating?\",\"Did Robin ask about relocation?\"],\"noncommittal\":false}")
            .on("You are a judge for a retrieval system", "{\"verdicts\":[{\"i\":1,\"relevant\":false},{\"i\":2,\"relevant\":true},{\"i\":3,\"relevant\":true}]}")
            .on("Split the reference answer", "{\"statements\":[{\"statement\":\"a\",\"attributed\":true},{\"statement\":\"b\",\"attributed\":false}]}")
            .on("You answer the candidate", "Robin from Panorama asked whether you would relocate to Trondheim.");

    private final CachedEmbedder embedder = new CachedEmbedder(new HashingEmbeddingModel(), new InMemoryEmbeddingCache(1000));
    private final AiGateway ai = new AiGateway(judge, TestResources.prompts(), TestResources.contracts(), new LooseJsonParser(TestResources.MAPPER),
            new InMemoryStores.Traces(), InMemoryStores.USER, Clock.systemUTC());
    private final RagasEvaluator ragas = new RagasEvaluator(ai, TestResources.prompts(), embedder, 2);

    private static Chunk c(String t) {
        return new Chunk(Chunk.Source.APPLICATION, "app", t, t, null);
    }

    @Test
    @DisplayName("faithfulness 3/4, context precision AP=(1/2+2/3)/2, context recall 1/2, relevancy from embeddings")
    void metrics() {
        var s = ragas.score(new RagasEvaluator.Sample("q", "What did Robin ask me about relocating?", List.of(c("x"), c("y"), c("z")),
                "Robin asked about relocation...", "Robin asked about relocating to Trondheim."));
        assertEquals(0.75, s.faithfulness(), 1e-9);
        assertEquals(List.of("The salary is 80k"), s.unsupportedClaims());
        assertEquals((0.5 + 2.0 / 3) / 2, s.contextPrecision(), 1e-9);
        assertEquals(0.5, s.contextRecall(), 1e-9);
        assertTrue(s.answerRelevancy() > 0.6, "generated questions are close to the real one: " + s.answerRelevancy());
    }

    @Test
    @DisplayName("a failed judge gives null (unknown), never a fake score")
    void failures() {
        judge.failWhen("You are a strict fact-checking judge");
        var s = ragas.score(new RagasEvaluator.Sample("q", "q?", List.of(c("x")), "a", "ref"));
        assertNull(s.faithfulness());
        assertNotNull(s.contextRecall());
    }

    @Test
    @DisplayName("end to end on the golden set: retrieval benchmark + RAG answers + RAGAS + gates")
    void endToEnd() {
        var registry = TestResources.prompts();
        var prompts = new PromptFactory(registry, new KnowledgeBase(registry, new Bm25Retriever()), TestResources.MAPPER, ZoneOffset.UTC);
        var service = new RagEvaluationService(() -> getClass().getClassLoader().getResourceAsStream("evaluation/rag-golden.json"), TestResources.MAPPER,
                new RetrieverFactory(embedder, null, null), RetrievalSettings.parse("hybrid", "none", 1, false, 30, 0.05), "local-hashing",
                ai, prompts, ragas, new RagEvaluationService.Gates(0.9, 0.85, 0.85), Clock.systemUTC());
        var report = service.full(3, 3);
        assertEquals(3, report.samples().size());
        assertEquals(0.75, report.ragas().faithfulness(), 1e-9);
        assertEquals(Boolean.FALSE, report.gates().get("faithfulness >= 0.9"), "0.75 must fail the 0.9 gate");
        assertEquals(Boolean.TRUE, report.gates().get("retrieval recall@3 >= 0.85"));
        assertEquals("chat.history@1", report.promptVersions().get("chat.history"));
        assertTrue(report.retrieval().get(1).overall().recall() > report.retrieval().get(0).overall().recall(), "configured hybrid beats the BM25 baseline");
    }
}
