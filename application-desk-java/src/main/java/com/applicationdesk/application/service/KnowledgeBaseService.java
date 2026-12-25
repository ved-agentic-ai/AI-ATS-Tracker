package com.applicationdesk.application.service;

import com.applicationdesk.application.port.in.NotFoundException;
import com.applicationdesk.application.port.in.KnowledgeBaseUseCase;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.IdGenerator;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.port.out.ProjectNoteRepository;
import com.applicationdesk.application.rag.ApplicationChunker;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.domain.model.ProjectNote;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The candidate's knowledge base and the evidence corpora RAG searches:
 * <ul>
 *   <li>{@link #projectEvidence()}: chunks of project notes that are switched on, used by generation prompts;</li>
 *   <li>{@link #historyCorpus()}: project chunks plus every application's history, used by "Ask your history".</li>
 * </ul>
 */
public class KnowledgeBaseService implements KnowledgeBaseUseCase {

    private static final TypeReference<Object> ANY = new TypeReference<>() {
    };
    private final ProjectNoteRepository notes;
    private final JobApplicationRepository applications;
    private final ProjectChunker projectChunker;
    private final ApplicationChunker applicationChunker;
    private final KnowledgeBase kb;
    private final CurrentUser user;
    private final IdGenerator ids;
    private final ObjectMapper mapper;
    private final Clock clock;

    public KnowledgeBaseService(ProjectNoteRepository notes, JobApplicationRepository applications, ProjectChunker projectChunker,
                                ApplicationChunker applicationChunker, KnowledgeBase kb, CurrentUser user, IdGenerator ids,
                                ObjectMapper mapper, Clock clock) {
        this.notes = notes;
        this.applications = applications;
        this.projectChunker = projectChunker;
        this.applicationChunker = applicationChunker;
        this.kb = kb;
        this.user = user;
        this.ids = ids;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public List<ProjectNote> list() {
        return notes.findAll(user.id());
    }

    @Override
    public List<ProjectNote> importNotes(String content, String titleForText) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Nothing to import");
        }
        List<Object> items = parseItems(content.strip());
        int order = notes.findAll(user.id()).size();
        List<ProjectNote> created = new ArrayList<>();
        for (Object item : items) {
            String title = titleOf(item, titleForText);
            String id = idOf(item);
            created.add(notes.save(new ProjectNote(id, user.id(), title, summaryOf(item), item, true, order++, clock.instant())));
        }
        return created;
    }

    @Override
    public ProjectNote setUseInRetrieval(String id, boolean use) {
        ProjectNote n = notes.find(user.id(), id).orElseThrow(() -> new NotFoundException("Project", id));
        return notes.save(n.withUse(use));
    }

    @Override
    public void delete(String id) {
        if (!notes.delete(user.id(), id)) {
            throw new NotFoundException("Project", id);
        }
    }

    @Override
    public List<Chunk> search(String query, int k) {
        return kb.retriever().retrieve(query, historyCorpus(), Math.max(1, Math.min(k, 20)), 16_000);
    }

    /** Retrieval over the whole history corpus with an explicit k and budget (used by the history chat). */
    public List<Chunk> retrieverSearch(String query, int k, int budget) {
        return kb.retriever().retrieve(query, historyCorpus(), k, budget);
    }

    /** Retrieval over a given evidence list with the prompt budget (citations for chat answers). */
    public List<Chunk> retrieverSearchIn(String query, List<Chunk> evidence, int k) {
        return kb.retriever().retrieve(query, evidence, k, KnowledgeBase.PROMPT_BUDGET);
    }

    /** Evidence for generation prompts: switched-on project notes only. */
    public List<Chunk> projectEvidence() {
        return notes.findAll(user.id()).stream().filter(ProjectNote::useInRetrieval).flatMap(n -> projectChunker.chunk(n).stream()).toList();
    }

    /** Everything "Ask your history" can search. */
    public List<Chunk> historyCorpus() {
        return Stream.concat(projectEvidence().stream(),
                applications.findAll(user.id()).stream().flatMap(j -> applicationChunker.chunk(j).stream())).toList();
    }

    /** All evidence text, for the truth check. */
    public String evidenceText() {
        return String.join("\n", projectEvidence().stream().map(Chunk::text).toList());
    }

    // JSON → list of project items; anything that is not JSON is one plain-text note.
    private List<Object> parseItems(String content) {
        if (content.startsWith("{") || content.startsWith("[")) {
            try {
                Object parsed = mapper.readValue(content, ANY);
                if (parsed instanceof Map<?, ?> m && m.get("projects") instanceof List<?> l) {
                    return new ArrayList<>(l);
                }
                if (parsed instanceof List<?> l) {
                    return new ArrayList<>(l);
                }
                return List.of(parsed);
            } catch (Exception notJson) {
                // fall through: treat as text
            }
        }
        return List.of(content);
    }

    private String titleOf(Object item, String fallback) {
        if (item instanceof Map<?, ?> m) {
            for (String k : List.of("title", "name", "project")) {
                if (m.get(k) instanceof String s && !s.isBlank()) {
                    return s;
                }
            }
        }
        return fallback == null || fallback.isBlank() ? "Notes" : fallback;
    }

    private String summaryOf(Object item) {
        if (item instanceof Map<?, ?> m) {
            for (String k : List.of("oneLiner", "summary", "description")) {
                if (m.get(k) instanceof String s) {
                    return s;
                }
            }
            return "";
        }
        String s = String.valueOf(item);
        return s.length() > 160 ? s.substring(0, 160) + "…" : s;
    }

    private String idOf(Object item) {
        if (item instanceof Map<?, ?> m && m.get("id") != null) {
            String clean = String.valueOf(m.get("id")).replaceAll("[^A-Za-z0-9_-]", "-");
            if (!clean.isBlank()) {
                return "pf-" + clean;
            }
        }
        return ids.newId("pf");
    }
}
