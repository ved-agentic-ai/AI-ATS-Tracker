package com.applicationdesk.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregate root: one job application (a {@code job-*} document in the browser app).
 *
 * <p>Why a mutable class and not a record: an application has a lifecycle (generated, edited, improved,
 * replied to, chatted about). All changes go through intention-revealing methods ({@link #reviseCv},
 * {@link #addMessage}, {@link #recordScore} ...) so invariants live in one place:
 * <ul>
 *   <li>the posting is never empty;</li>
 *   <li>the score log keeps at most {@value #MAX_SCORE_LOG} entries and the chat at most {@value #MAX_CHAT};</li>
 *   <li>re-running the fit check keeps the candidate's answers for gaps with the same text (F-FIT-02);</li>
 *   <li>every change bumps {@code updatedAt} (optimistic locking happens in the persistence adapter).</li>
 * </ul>
 * Collections are exposed read-only.
 */
public final class JobApplication {

    static final int MAX_SCORE_LOG = 30;
    static final int MAX_CHAT = 200;

    private final String id;
    private final String ownerId;
    private final Instant createdAt;
    private Instant updatedAt;
    private String company;
    private String role;
    private String location;
    private String hiringManager;
    private String url;
    private String notes;
    private ApplicationStatus status;
    private final String posting;
    private String postingLanguage;
    private String postingEnglish;
    private Cv cv;
    private CoverLetter letter;
    private FitAssessment fit;
    private Cv previousCv;            // Memento for "Undo" after an AI revision (null = nothing to undo)
    private CoverLetter previousLetter;
    private final List<Message> messages = new ArrayList<>();
    private final List<ChatTurn> chat = new ArrayList<>();
    private final List<ScoreEntry> scoreLog = new ArrayList<>();
    private final Map<String, String> promptVersions = new LinkedHashMap<>();
    private long version;

    private JobApplication(Builder b) {
        this.id = requireText(b.id, "id");
        this.ownerId = requireText(b.ownerId, "ownerId");
        this.posting = requireText(b.posting, "posting");
        this.createdAt = Objects.requireNonNull(b.createdAt, "createdAt");
        this.updatedAt = b.updatedAt == null ? b.createdAt : b.updatedAt;
        this.company = text(b.company);
        this.role = text(b.role);
        this.location = text(b.location);
        this.hiringManager = text(b.hiringManager);
        this.url = text(b.url);
        this.notes = text(b.notes);
        this.status = b.status == null ? ApplicationStatus.SAVED : b.status;
        this.postingLanguage = text(b.postingLanguage);
        this.postingEnglish = text(b.postingEnglish);
        this.cv = b.cv == null ? Cv.empty() : b.cv;
        this.letter = b.letter == null ? CoverLetter.empty() : b.letter;
        this.fit = b.fit;
        this.previousCv = b.previousCv;
        this.previousLetter = b.previousLetter;
        this.messages.addAll(b.messages);
        this.chat.addAll(b.chat);
        this.scoreLog.addAll(b.scoreLog);
        this.promptVersions.putAll(b.promptVersions);
        this.version = b.version;
    }

    public static Builder builder() {
        return new Builder();
    }

    // ------------------------------------------------------------------ behaviour

    /** Replace the tailored CV (after generation, an edit, an AI revision or an improvement). */
    public void reviseCv(Cv newCv, Instant now) {
        this.cv = Objects.requireNonNull(newCv, "cv");
        touch(now);
    }

    public void reviseLetter(CoverLetter newLetter, Instant now) {
        this.letter = Objects.requireNonNull(newLetter, "letter");
        touch(now);
    }

    /**
     * Replace a document with an AI-produced version and keep the old one for {@link #undo} (Memento pattern).
     * Only AI changes are undoable; manual edits are saved as they are typed.
     */
    public void applyAiRevision(DocumentKind kind, Cv newCv, CoverLetter newLetter, Instant now) {
        if (kind == DocumentKind.CV) {
            previousCv = cv;
            reviseCv(Objects.requireNonNull(newCv, "cv"), now);
        } else {
            previousLetter = letter;
            reviseLetter(Objects.requireNonNull(newLetter, "letter"), now);
        }
    }

    /** Restore the version before the last AI revision. @return false when there is nothing to undo */
    public boolean undo(DocumentKind kind, Instant now) {
        if (kind == DocumentKind.CV && previousCv != null) {
            cv = previousCv;
            previousCv = null;
        } else if (kind == DocumentKind.LETTER && previousLetter != null) {
            letter = previousLetter;
            previousLetter = null;
        } else {
            return false;
        }
        touch(now);
        return true;
    }

    /**
     * Store a new fit assessment. Answers the candidate already wrote are carried over to gaps whose
     * {@code point} text is identical, so re-running the check never throws away their work.
     */
    public void assessFit(FitAssessment newFit, Instant now) {
        Objects.requireNonNull(newFit, "fit");
        if (this.fit != null) {
            Map<String, String> answers = new LinkedHashMap<>();
            this.fit.gaps().stream().filter(g -> !g.answer().isBlank()).forEach(g -> answers.put(g.point(), g.answer()));
            List<FitAssessment.Gap> merged = newFit.gaps().stream()
                    .map(g -> answers.containsKey(g.point()) && g.answer().isBlank() ? g.withAnswer(answers.get(g.point())) : g)
                    .toList();
            newFit = new FitAssessment(newFit.verdict(), newFit.score(), newFit.summary(), newFit.requirements(),
                    newFit.fits(), merged, newFit.questions(), newFit.dealbreakers());
        }
        this.fit = newFit;
        touch(now);
    }

    public void answerGap(int gapIndex, String answer, Instant now) {
        if (fit == null) {
            throw new IllegalStateException("Run the fit check before answering gaps");
        }
        this.fit = fit.withGapAnswer(gapIndex, answer == null ? "" : answer.trim());
        touch(now);
    }

    public void addMessage(Message m, Instant now) {
        messages.add(Objects.requireNonNull(m));
        touch(now);
    }

    public void addChatTurn(ChatTurn t, Instant now) {
        chat.add(Objects.requireNonNull(t));
        while (chat.size() > MAX_CHAT) {
            chat.remove(0);
        }
        touch(now);
    }

    public void clearChat(Instant now) {
        chat.clear();
        touch(now);
    }

    /** Record a before -> after score change; the log is capped so the document stays small. */
    public void recordScore(ScoreEntry e, Instant now) {
        scoreLog.add(Objects.requireNonNull(e));
        while (scoreLog.size() > MAX_SCORE_LOG) {
            scoreLog.remove(0);
        }
        touch(now);
    }

    public void changeStatus(ApplicationStatus s, Instant now) {
        this.status = Objects.requireNonNull(s);
        touch(now);
    }

    public void updateDetails(String company, String role, String location, String hiringManager, String url,
                              String notes, Instant now) {
        this.company = text(company);
        this.role = text(role);
        this.location = text(location);
        this.hiringManager = text(hiringManager);
        this.url = text(url);
        this.notes = text(notes);
        touch(now);
    }

    public void setTranslation(String language, String english, Instant now) {
        this.postingLanguage = text(language);
        this.postingEnglish = text(english);
        touch(now);
    }

    /** Remember which prompt version produced which part (traceability, NFR-OBS-01). */
    public void recordPromptVersion(String part, String promptRef) {
        promptVersions.put(part, promptRef);
    }

    /** The text ATS scoring should use: the English translation for foreign postings (F-LANG-01). */
    public String postingForScoring() {
        boolean foreign = !postingLanguage.isBlank() && !"english".equalsIgnoreCase(postingLanguage); // same rule as postingForATS()
        return foreign && !postingEnglish.isBlank() ? postingEnglish : posting;
    }

    /** Persistence adapters call this after a successful optimistic-lock update. */
    public void markPersisted(long newVersion) {
        this.version = newVersion;
    }

    private void touch(Instant now) {
        this.updatedAt = now == null ? Instant.now() : now;
    }

    // ------------------------------------------------------------------ accessors

    public String id() { return id; }
    public String ownerId() { return ownerId; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
    public String company() { return company; }
    public String role() { return role; }
    public String location() { return location; }
    public String hiringManager() { return hiringManager; }
    public String url() { return url; }
    public String notes() { return notes; }
    public ApplicationStatus status() { return status; }
    public String posting() { return posting; }
    public String postingLanguage() { return postingLanguage; }
    public String postingEnglish() { return postingEnglish; }
    public Cv cv() { return cv; }
    public CoverLetter letter() { return letter; }
    public FitAssessment fit() { return fit; }
    public Cv previousCv() { return previousCv; }
    public CoverLetter previousLetter() { return previousLetter; }
    public List<Message> messages() { return Collections.unmodifiableList(messages); }
    public List<ChatTurn> chat() { return Collections.unmodifiableList(chat); }
    public List<ScoreEntry> scoreLog() { return Collections.unmodifiableList(scoreLog); }
    public Map<String, String> promptVersions() { return Collections.unmodifiableMap(promptVersions); }
    public long version() { return version; }

    private static String text(String s) {
        return s == null ? "" : s.trim();
    }

    private static String requireText(String s, String field) {
        if (s == null || s.isBlank()) {
            throw new IllegalArgumentException(field + " must not be empty");
        }
        return s;
    }

    /** Builder: used by the generation service (new applications) and by persistence (rehydration). */
    public static final class Builder {
        private String id, ownerId, company, role, location, hiringManager, url, notes, posting, postingLanguage, postingEnglish;
        private Instant createdAt, updatedAt;
        private ApplicationStatus status;
        private Cv cv;
        private CoverLetter letter;
        private FitAssessment fit;
        private Cv previousCv;
        private CoverLetter previousLetter;
        private final List<Message> messages = new ArrayList<>();
        private final List<ChatTurn> chat = new ArrayList<>();
        private final List<ScoreEntry> scoreLog = new ArrayList<>();
        private final Map<String, String> promptVersions = new LinkedHashMap<>();
        private long version;

        public Builder id(String v) { id = v; return this; }
        public Builder ownerId(String v) { ownerId = v; return this; }
        public Builder company(String v) { company = v; return this; }
        public Builder role(String v) { role = v; return this; }
        public Builder location(String v) { location = v; return this; }
        public Builder hiringManager(String v) { hiringManager = v; return this; }
        public Builder url(String v) { url = v; return this; }
        public Builder notes(String v) { notes = v; return this; }
        public Builder posting(String v) { posting = v; return this; }
        public Builder postingLanguage(String v) { postingLanguage = v; return this; }
        public Builder postingEnglish(String v) { postingEnglish = v; return this; }
        public Builder createdAt(Instant v) { createdAt = v; return this; }
        public Builder updatedAt(Instant v) { updatedAt = v; return this; }
        public Builder status(ApplicationStatus v) { status = v; return this; }
        public Builder cv(Cv v) { cv = v; return this; }
        public Builder letter(CoverLetter v) { letter = v; return this; }
        public Builder fit(FitAssessment v) { fit = v; return this; }
        public Builder previousCv(Cv v) { previousCv = v; return this; }
        public Builder previousLetter(CoverLetter v) { previousLetter = v; return this; }
        public Builder messages(List<Message> v) { if (v != null) messages.addAll(v); return this; }
        public Builder chat(List<ChatTurn> v) { if (v != null) chat.addAll(v); return this; }
        public Builder scoreLog(List<ScoreEntry> v) { if (v != null) scoreLog.addAll(v); return this; }
        public Builder promptVersions(Map<String, String> v) { if (v != null) promptVersions.putAll(v); return this; }
        public Builder version(long v) { version = v; return this; }

        public JobApplication build() {
            return new JobApplication(this);
        }
    }
}
