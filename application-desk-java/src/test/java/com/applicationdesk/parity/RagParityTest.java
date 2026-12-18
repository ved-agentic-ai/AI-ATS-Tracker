package com.applicationdesk.parity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.applicationdesk.application.rag.Bm25Retriever;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.domain.model.ProjectNote;
import com.applicationdesk.support.TestResources;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Chunking and BM25 ranking must match the browser app, or the same question would cite different evidence. */
class RagParityTest {

    private final JsonNode golden = TestResources.json(TestResources.text("parity/rag-golden.json"));

    private List<Chunk> chunks() {
        ProjectChunker chunker = new ProjectChunker();
        List<Chunk> out = new ArrayList<>();
        for (JsonNode n : golden.get("notes")) {
            Object content = TestResources.MAPPER.convertValue(n.get("data"), Object.class);
            out.addAll(chunker.chunk(new ProjectNote(n.get("id").asText(), "u", n.get("title").asText(), "", content, true, 0, Instant.EPOCH)));
        }
        return out;
    }

    @Test
    @DisplayName("project notes are chunked into the same titles and texts")
    void chunksMatch() {
        List<Chunk> actual = chunks();
        JsonNode expected = golden.get("chunks");
        assertEquals(expected.size(), actual.size(), "chunk count");
        for (int i = 0; i < actual.size(); i++) {
            assertEquals(expected.get(i).get("title").asText(), actual.get(i).title(), "title " + i);
            assertEquals(expected.get(i).get("text").asText(), actual.get(i).text(), "text " + i);
            assertEquals(expected.get(i).get("ref").asText(), actual.get(i).ref(), "ref " + i);
        }
    }

    @Test
    @DisplayName("BM25 returns the same chunks in the same order, within k and the character budget")
    void retrievalMatches() {
        List<Chunk> corpus = chunks();
        Bm25Retriever bm25 = new Bm25Retriever();
        for (JsonNode r : golden.get("retrieval")) {
            List<String> expected = new ArrayList<>();
            r.get("refs").forEach(x -> expected.add(x.asText()));
            List<String> actual = bm25.retrieve(r.get("q").asText(), corpus, r.get("k").asInt(), r.get("budget").asInt())
                    .stream().map(Chunk::title).toList();
            assertEquals(expected, actual, "query: " + r.get("q").asText() + " k=" + r.get("k").asInt());
        }
    }
}
