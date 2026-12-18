package com.applicationdesk.adapter.out.persistence;

import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.model.ScoreEntry;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link JobApplicationRepository} on JPA with optimistic locking: the domain object carries the version it was
 * loaded with; saving a stale copy raises {@link ConcurrentModificationException} instead of overwriting newer work
 * (two browser tabs, or a retry racing a user edit).
 */
@Component
class JobApplicationPersistenceAdapter implements JobApplicationRepository {

    private static final TypeReference<List<Message>> MESSAGES = new TypeReference<>() { };
    private static final TypeReference<List<ChatTurn>> CHAT = new TypeReference<>() { };
    private static final TypeReference<List<ScoreEntry>> SCORES = new TypeReference<>() { };
    private static final TypeReference<Map<String, String>> PROMPTS = new TypeReference<>() { };

    private final JobApplicationJpa jpa;
    private final JsonCodec json;

    JobApplicationPersistenceAdapter(JobApplicationJpa jpa, JsonCodec json) {
        this.jpa = jpa;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JobApplication> find(String ownerId, String id) {
        return jpa.findByIdAndOwnerId(id, ownerId).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobApplication> findAll(String ownerId) {
        return jpa.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public JobApplication save(JobApplication j) {
        JobApplicationEntity e = jpa.findById(j.id()).orElse(null);
        if (e == null) {
            e = new JobApplicationEntity();
            e.id = j.id();
            e.ownerId = j.ownerId();
            e.createdAt = j.createdAt();
        } else if (!e.ownerId.equals(j.ownerId()) || e.version == null || e.version != j.version()) {
            throw new ConcurrentModificationException(j.id());
        }
        e.company = j.company();
        e.role = j.role();
        e.location = j.location();
        e.hiringManager = j.hiringManager();
        e.url = j.url();
        e.notes = j.notes();
        e.status = j.status().wire();
        e.posting = j.posting();
        e.postingLanguage = j.postingLanguage();
        e.postingEnglish = j.postingEnglish();
        e.cvJson = json.write(j.cv());
        e.letterJson = json.write(j.letter());
        e.fitJson = json.write(j.fit());
        e.previousCvJson = json.write(j.previousCv());
        e.previousLetterJson = json.write(j.previousLetter());
        e.messagesJson = json.write(j.messages());
        e.chatJson = json.write(j.chat());
        e.scoreLogJson = json.write(j.scoreLog());
        e.promptVersionsJson = json.write(j.promptVersions());
        e.updatedAt = j.updatedAt();
        JobApplicationEntity saved = jpa.saveAndFlush(e);
        j.markPersisted(saved.version);
        return j;
    }

    @Override
    @Transactional
    public boolean delete(String ownerId, String id) {
        return jpa.findByIdAndOwnerId(id, ownerId).map(e -> {
            jpa.delete(e);
            return true;
        }).orElse(false);
    }

    private JobApplication toDomain(JobApplicationEntity e) {
        return JobApplication.builder()
                .id(e.id).ownerId(e.ownerId).createdAt(e.createdAt).updatedAt(e.updatedAt)
                .company(e.company).role(e.role).location(e.location).hiringManager(e.hiringManager).url(e.url).notes(e.notes)
                .status(ApplicationStatus.fromWire(e.status)).posting(e.posting)
                .postingLanguage(e.postingLanguage).postingEnglish(e.postingEnglish)
                .cv(json.read(e.cvJson, Cv.class)).letter(json.read(e.letterJson, CoverLetter.class)).fit(json.read(e.fitJson, FitAssessment.class))
                .previousCv(json.read(e.previousCvJson, Cv.class)).previousLetter(json.read(e.previousLetterJson, CoverLetter.class))
                .messages(json.read(e.messagesJson, MESSAGES, List.of())).chat(json.read(e.chatJson, CHAT, List.of()))
                .scoreLog(json.read(e.scoreLogJson, SCORES, List.of())).promptVersions(json.read(e.promptVersionsJson, PROMPTS, Map.of()))
                .version(e.version == null ? 0 : e.version)
                .build();
    }
}
