package com.applicationdesk.application.evaluation;

import com.applicationdesk.application.rag.ApplicationChunker;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.model.ProjectNote;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The labelled evaluation set ({@code classpath:evaluation/rag-golden.json}): a fictional candidate's project notes
 * and application history, and questions with graded relevant documents and a reference answer.
 * Relevance is judged at document level ({@link Chunk#ref()}), the unit a user would cite.
 */
public record RagGoldenSet(String name, int version, List<ProjectNote> projects, List<JobApplication> applications, List<Question> questions) {

    /** @param relevant document ref → grade (2 primary, 1 useful) */
    public record Question(String id, String type, String question, Map<String, Integer> relevant, String reference) {
    }

    /** Every chunk retrieval can search (projects + application history), like "Ask your history". */
    public List<Chunk> corpus() {
        List<Chunk> out = new ArrayList<>();
        ProjectChunker pc = new ProjectChunker();
        projects.forEach(p -> out.addAll(pc.chunk(p)));
        ApplicationChunker ac = new ApplicationChunker(ZoneOffset.UTC);
        applications.forEach(a -> out.addAll(ac.chunk(a)));
        return out;
    }

    public static RagGoldenSet load(InputStream in, ObjectMapper mapper) throws IOException {
        JsonNode root = mapper.readTree(in);
        List<ProjectNote> projects = new ArrayList<>();
        int order = 0;
        for (JsonNode p : root.path("projects")) {
            Object content = mapper.convertValue(p.get("content"), Object.class);
            projects.add(new ProjectNote(p.get("id").asText(), "eval", p.get("title").asText(), "", content, true, order++, Instant.EPOCH));
        }
        List<JobApplication> apps = new ArrayList<>();
        for (JsonNode a : root.path("applications")) {
            List<Message> messages = new ArrayList<>();
            for (JsonNode m : a.path("messages")) {
                messages.add(new Message(Message.Party.valueOf(m.get("from").asText()), m.path("name").asText(""),
                        Instant.parse(m.get("at").asText()), m.get("text").asText()));
            }
            apps.add(JobApplication.builder().id(a.get("id").asText()).ownerId("eval").company(a.get("company").asText())
                    .role(a.get("role").asText()).location(a.path("location").asText("")).status(ApplicationStatus.fromWire(a.path("status").asText()))
                    .createdAt(Instant.parse(a.get("createdAt").asText())).posting(a.get("posting").asText()).messages(messages).build());
        }
        List<Question> questions = new ArrayList<>();
        for (JsonNode q : root.path("questions")) {
            Map<String, Integer> rel = new LinkedHashMap<>();
            q.path("relevant").fields().forEachRemaining(e -> rel.put(e.getKey(), e.getValue().asInt()));
            questions.add(new Question(q.get("id").asText(), q.path("type").asText("general"), q.get("question").asText(), rel, q.path("reference").asText("")));
        }
        return new RagGoldenSet(root.path("name").asText(), root.path("version").asInt(1), projects, apps, questions);
    }
}
