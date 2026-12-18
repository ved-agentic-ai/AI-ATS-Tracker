package com.applicationdesk.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.adapter.out.embedding.HashingEmbeddingModel;
import com.applicationdesk.adapter.out.embedding.InMemoryEmbeddingCache;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.ai.LooseJsonParser;
import com.applicationdesk.application.port.out.EmbeddingModel;
import com.applicationdesk.application.rag.Bm25Retriever;
import com.applicationdesk.application.rag.CachedEmbedder;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.DenseRetriever;
import com.applicationdesk.application.rag.LexicalReranker;
import com.applicationdesk.application.rag.LlmReranker;
import com.applicationdesk.application.rag.MmrRetriever;
import com.applicationdesk.application.rag.RankFusion;
import com.applicationdesk.application.rag.RetrievalSettings;
import com.applicationdesk.application.rag.RetrieverFactory;
import com.applicationdesk.support.InMemoryStores;
import com.applicationdesk.support.ScriptedModel;
import com.applicationdesk.support.TestResources;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AdvancedRetrievalTest {

    private static Chunk c(String ref, String title, String text) {
        return new Chunk(Chunk.Source.PROJECT, ref, title, text, null);
    }

    private final List<Chunk> corpus = List.of(
            c("pay", "Payments pipeline — overview", "Event streaming with Apache Kafka consumers, 35,000 events a day."),
            c("pay", "Payments pipeline — metrics", "Kafka consumer lag reduced by 70 percent."),
            c("k8s", "Platform migration — overview", "Moved 14 microservices to Kubernetes with Helm and Docker."),
            c("ml", "Invoice model — overview", "Python scikit-learn classifier for invoices."));

    @Test
    @DisplayName("hashing embeddings: inflected Finnish matches the stem (BM25 cannot)")
    void subwordMatching() {
        var embedder = new CachedEmbedder(new HashingEmbeddingModel(), new InMemoryEmbeddingCache(100));
        double kafka = CachedEmbedder.cosine(embedder.embed("Kafkasta"), embedder.embed("Apache Kafka consumers"));
        double other = CachedEmbedder.cosine(embedder.embed("Kafkasta"), embedder.embed("Python scikit-learn classifier"));
        assertTrue(kafka > other, kafka + " vs " + other);
        assertTrue(new Bm25Retriever().retrieve("Kafkasta", corpus, 3, 10_000).isEmpty(), "BM25 needs the exact word");
        assertEquals("pay", new DenseRetriever(embedder, 0.05).retrieve("Kafkasta", corpus, 3, 10_000).get(0).ref());
    }

    @Test
    @DisplayName("embeddings are cached by content: the same text is embedded once")
    void cache() {
        AtomicInteger calls = new AtomicInteger();
        EmbeddingModel counting = new EmbeddingModel() {
            final HashingEmbeddingModel m = new HashingEmbeddingModel();
            public List<float[]> embed(List<String> t) {
                calls.addAndGet(t.size());
                return m.embed(t);
            }
            public int dimensions() { return m.dimensions(); }
            public String id() { return m.id(); }
        };
        var embedder = new CachedEmbedder(counting, new InMemoryEmbeddingCache(100));
        embedder.embed(List.of("a b", "c d", "a b"));
        embedder.embed(List.of("a b", "c d"));
        assertEquals(2, calls.get());
    }

    @Test
    @DisplayName("RRF rewards documents ranked well by both retrievers")
    void rrf() {
        Chunk a = corpus.get(0), b = corpus.get(2), d = corpus.get(3);
        assertEquals(List.of(b, a, d), RankFusion.rrf(List.of(List.of(a, b), List.of(b, d))));
    }

    @Test
    @DisplayName("MMR moves a near-duplicate below a different relevant chunk")
    void mmr() {
        var embedder = new CachedEmbedder(new HashingEmbeddingModel(), new InMemoryEmbeddingCache(100));
        List<Chunk> dupes = List.of(c("pay", "Kafka", "Kafka consumer lag reduced by 70 percent."),
                c("pay2", "Kafka", "Kafka consumer lag reduced by 70 percent quickly."), c("k8s", "Kafka on Kubernetes", "Kafka brokers on Kubernetes."));
        var mmr = new MmrRetriever((q, cs, k, b) -> dupes, embedder, 0.5, 10);
        List<String> refs = mmr.retrieve("Kafka lag", dupes, 3, 10_000).stream().map(Chunk::ref).toList();
        assertEquals("pay", refs.get(0));
        assertEquals("k8s", refs.get(1), refs.toString());
    }

    @Test
    @DisplayName("lexical reranker prefers the chunk that covers the whole query")
    void lexicalRerank() {
        List<Chunk> out = new LexicalReranker().rerank("Kafka consumer lag reduced", List.of(corpus.get(0), corpus.get(1)));
        assertEquals("Payments pipeline — metrics", out.get(0).title());
    }

    @Test
    @DisplayName("LLM reranker: orders by judge scores, drops 0, survives malformed or failed answers")
    void llmRerank() {
        var model = new ScriptedModel().on("You rank evidence", "{\"scores\":[{\"i\":1,\"score\":1},{\"i\":2,\"score\":3},{\"i\":3,\"score\":0},{\"i\":9,\"score\":3}]}");
        var ai = new AiGateway(model, TestResources.prompts(), TestResources.contracts(), new LooseJsonParser(TestResources.MAPPER),
                new InMemoryStores.Traces(), InMemoryStores.USER, Clock.systemUTC());
        var rr = new LlmReranker(ai, TestResources.prompts());
        List<Chunk> out = rr.rerank("lag", corpus.subList(0, 3));
        assertEquals(List.of(corpus.get(1), corpus.get(0)), out);
        model.failWhen("You rank evidence");
        assertEquals(corpus.subList(0, 3), rr.rerank("lag", corpus.subList(0, 3)), "fallback keeps the incoming order");
    }

    @Test
    @DisplayName("factory builds every pipeline and refuses missing dependencies")
    void factory() {
        var embedder = new CachedEmbedder(new HashingEmbeddingModel(), new InMemoryEmbeddingCache(100));
        var f = new RetrieverFactory(embedder, null, null);
        for (String mode : List.of("bm25", "dense", "hybrid")) {
            for (String rr : List.of("none", "lexical")) {
                var s = RetrievalSettings.parse(mode, rr, 0.7, false, 30, 0.05);
                assertFalse(f.build(s).retrieve("Kafka lag", corpus, 2, 10_000).isEmpty(), s.describe());
            }
        }
        assertThrows(IllegalStateException.class, () -> f.build(RetrievalSettings.parse("hybrid", "llm", 1, false, 30, 0.05)));
        assertEquals("hybrid(bm25+dense, rrf) → rerank:lexical → mmr(0.70)", RetrievalSettings.parse("hybrid", "lexical", 0.7, false, 30, 0.05).describe());
    }
}
