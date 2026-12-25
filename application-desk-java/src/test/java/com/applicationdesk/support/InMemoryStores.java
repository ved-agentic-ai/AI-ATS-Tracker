package com.applicationdesk.support;

import com.applicationdesk.application.ai.AiCallTrace;
import com.applicationdesk.application.port.out.AiTraceRepository;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.HistoryChatRepository;
import com.applicationdesk.application.port.out.IdGenerator;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.port.out.ProjectNoteRepository;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.ProjectNote;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** In-memory implementations of the outbound ports for fast service tests (test doubles, not mocks). */
public final class InMemoryStores {
    private InMemoryStores() {
    }

    public static final CurrentUser USER = () -> "u-test";

    public static IdGenerator sequentialIds() {
        AtomicInteger n = new AtomicInteger();
        return prefix -> prefix + "-" + n.incrementAndGet();
    }

    public static class Profiles implements CandidateProfileRepository {
        final Map<String, CandidateProfile> data = new HashMap<>();

        public Optional<CandidateProfile> find(String ownerId) {
            return Optional.ofNullable(data.get(ownerId));
        }

        public CandidateProfile save(CandidateProfile p) {
            data.put(p.ownerId(), p);
            return p;
        }
    }

    public static class Applications implements JobApplicationRepository {
        final Map<String, JobApplication> data = new LinkedHashMap<>();
        public int saves;

        public Optional<JobApplication> find(String ownerId, String id) {
            return Optional.ofNullable(data.get(id)).filter(j -> j.ownerId().equals(ownerId));
        }

        public List<JobApplication> findAll(String ownerId) {
            return data.values().stream().filter(j -> j.ownerId().equals(ownerId))
                    .sorted(Comparator.comparing(JobApplication::createdAt).reversed()).toList();
        }

        public JobApplication save(JobApplication j) {
            saves++;
            j.markPersisted(j.version() + 1);
            data.put(j.id(), j);
            return j;
        }

        public boolean delete(String ownerId, String id) {
            return find(ownerId, id).map(j -> data.remove(id) != null).orElse(false);
        }
    }

    public static class Notes implements ProjectNoteRepository {
        final Map<String, ProjectNote> data = new LinkedHashMap<>();

        public List<ProjectNote> findAll(String ownerId) {
            return data.values().stream().filter(n -> n.ownerId().equals(ownerId)).sorted(Comparator.comparingInt(ProjectNote::sortOrder)).toList();
        }

        public Optional<ProjectNote> find(String ownerId, String id) {
            return Optional.ofNullable(data.get(id)).filter(n -> n.ownerId().equals(ownerId));
        }

        public ProjectNote save(ProjectNote n) {
            data.put(n.id(), n);
            return n;
        }

        public boolean delete(String ownerId, String id) {
            return find(ownerId, id).map(n -> data.remove(id) != null).orElse(false);
        }
    }

    public static class History implements HistoryChatRepository {
        final Map<String, List<ChatTurn>> data = new HashMap<>();

        public List<ChatTurn> load(String ownerId) {
            return data.getOrDefault(ownerId, List.of());
        }

        public void save(String ownerId, List<ChatTurn> turns) {
            data.put(ownerId, new ArrayList<>(turns));
        }
    }

    public static class Traces implements AiTraceRepository {
        public final List<AiCallTrace> all = new ArrayList<>();

        public synchronized void record(AiCallTrace t) {
            all.add(t);
        }

        public List<AiCallTrace> recent(String ownerId, int limit) {
            return all.subList(Math.max(0, all.size() - limit), all.size());
        }
    }
}
