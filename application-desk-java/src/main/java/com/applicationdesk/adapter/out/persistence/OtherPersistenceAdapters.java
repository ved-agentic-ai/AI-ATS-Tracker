package com.applicationdesk.adapter.out.persistence;

import com.applicationdesk.application.ai.AiCallTrace;
import com.applicationdesk.application.port.out.AiTraceRepository;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.HistoryChatRepository;
import com.applicationdesk.application.port.out.ProjectNoteRepository;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.ProjectNote;
import com.fasterxml.jackson.core.type.TypeReference;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class CandidateProfilePersistenceAdapter implements CandidateProfileRepository {
    private final CandidateProfileJpa jpa;
    private final JsonCodec json;

    CandidateProfilePersistenceAdapter(CandidateProfileJpa jpa, JsonCodec json) {
        this.jpa = jpa;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CandidateProfile> find(String ownerId) {
        return jpa.findById(ownerId).map(e -> new CandidateProfile(e.ownerId, json.read(e.cvJson, Cv.class),
                json.read(e.letterJson, CoverLetter.class), e.notes, e.styleExample));
    }

    @Override
    @Transactional
    public CandidateProfile save(CandidateProfile p) {
        CandidateProfileEntity e = jpa.findById(p.ownerId()).orElseGet(CandidateProfileEntity::new);
        e.ownerId = p.ownerId();
        e.cvJson = json.write(p.cv());
        e.letterJson = json.write(p.letter());
        e.notes = p.notes();
        e.styleExample = p.styleExample();
        e.updatedAt = Instant.now();
        jpa.save(e);
        return p;
    }
}

@Component
class ProjectNotePersistenceAdapter implements ProjectNoteRepository {
    private final ProjectNoteJpa jpa;
    private final JsonCodec json;

    ProjectNotePersistenceAdapter(ProjectNoteJpa jpa, JsonCodec json) {
        this.jpa = jpa;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectNote> findAll(String ownerId) {
        return jpa.findByOwnerIdOrderBySortOrderAscAddedAtAsc(ownerId).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectNote> find(String ownerId, String id) {
        return jpa.findByIdAndOwnerId(id, ownerId).map(this::toDomain);
    }

    @Override
    @Transactional
    public ProjectNote save(ProjectNote n) {
        ProjectNoteEntity e = jpa.findById(n.id()).orElseGet(ProjectNoteEntity::new);
        if (e.ownerId != null && !e.ownerId.equals(n.ownerId())) {
            throw new IllegalStateException("Project id already used by another owner");
        }
        e.id = n.id();
        e.ownerId = n.ownerId();
        e.title = n.title();
        e.summary = n.summary();
        e.contentJson = json.write(n.content());
        e.useInRetrieval = n.useInRetrieval();
        e.sortOrder = n.sortOrder();
        e.addedAt = n.addedAt();
        jpa.save(e);
        return n;
    }

    @Override
    @Transactional
    public boolean delete(String ownerId, String id) {
        return jpa.findByIdAndOwnerId(id, ownerId).map(e -> {
            jpa.delete(e);
            return true;
        }).orElse(false);
    }

    private ProjectNote toDomain(ProjectNoteEntity e) {
        return new ProjectNote(e.id, e.ownerId, e.title, e.summary, json.read(e.contentJson, Object.class), e.useInRetrieval, e.sortOrder, e.addedAt);
    }
}

@Component
class HistoryChatPersistenceAdapter implements HistoryChatRepository {
    private static final TypeReference<List<ChatTurn>> TURNS = new TypeReference<>() { };
    private final HistoryChatJpa jpa;
    private final JsonCodec json;

    HistoryChatPersistenceAdapter(HistoryChatJpa jpa, JsonCodec json) {
        this.jpa = jpa;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatTurn> load(String ownerId) {
        return jpa.findById(ownerId).map(e -> json.read(e.turnsJson, TURNS, List.of())).orElse(List.of());
    }

    @Override
    @Transactional
    public void save(String ownerId, List<ChatTurn> turns) {
        HistoryChatEntity e = jpa.findById(ownerId).orElseGet(HistoryChatEntity::new);
        e.ownerId = ownerId;
        e.turnsJson = json.write(turns);
        jpa.save(e);
    }
}

/**
 * Stores AI call traces and publishes them as metrics: timer {@code appdesk.ai.calls} tagged by prompt, version,
 * outcome and error code, plus counter {@code appdesk.ai.contract.issues}. On AWS these reach CloudWatch through
 * the CloudWatch agent / ADOT collector scraping {@code /actuator/prometheus}.
 */
@Component
class AiTracePersistenceAdapter implements AiTraceRepository {
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() { };
    private final AiCallTraceJpa jpa;
    private final JsonCodec json;
    private final MeterRegistry meters;

    AiTracePersistenceAdapter(AiCallTraceJpa jpa, JsonCodec json, MeterRegistry meters) {
        this.jpa = jpa;
        this.json = json;
        this.meters = meters;
    }

    @Override
    @Transactional
    public void record(AiCallTrace t) {
        Timer.builder("appdesk.ai.calls").tag("prompt", t.promptId()).tag("version", String.valueOf(t.promptVersion()))
                .tag("outcome", t.ok() ? "ok" : "error").tag("error", t.errorCode() == null ? "none" : t.errorCode())
                .register(meters).record(Duration.ofMillis(t.durationMs()));
        if (!t.issues().isEmpty()) {
            meters.counter("appdesk.ai.contract.issues", "prompt", t.promptId()).increment(t.issues().size());
        }
        AiCallTraceEntity e = new AiCallTraceEntity();
        e.ownerId = t.ownerId();
        e.promptId = t.promptId();
        e.promptVersion = t.promptVersion();
        e.model = t.model();
        e.startedAt = t.startedAt();
        e.durationMs = t.durationMs();
        e.promptChars = t.promptChars();
        e.answerChars = t.answerChars();
        e.ok = t.ok();
        e.errorCode = t.errorCode();
        e.issuesJson = json.write(t.issues());
        jpa.save(e);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AiCallTrace> recent(String ownerId, int limit) {
        return jpa.findByOwnerIdOrderByStartedAtDesc(ownerId, PageRequest.of(0, Math.max(1, Math.min(limit, 200)))).stream()
                .map(e -> new AiCallTrace(e.ownerId, e.promptId, e.promptVersion, e.model, e.startedAt, e.durationMs, e.promptChars,
                        e.answerChars, e.ok, e.errorCode, json.read(e.issuesJson, STRINGS, List.of())))
                .toList();
    }
}
