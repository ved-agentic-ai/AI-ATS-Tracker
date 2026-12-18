package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.ImproveDocumentUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.domain.ats.AtsResult;
import com.applicationdesk.domain.cv.CvMerger;
import com.applicationdesk.domain.cv.LetterFactory;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.ScoreEntry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.List;

/**
 * F-ATS-03 / F-EDIT-02: improve a tailored document and measure the effect.
 *
 * <p>Every change follows the same template: score before → model rewrite (through the same contracts as
 * generation, so the truth guardrails still apply) → keep the old version for Undo → score after → log
 * {@code before → after}. Because scoring is deterministic and local, the delta is a fair measurement.
 */
public class ImproveService implements ImproveDocumentUseCase {

    static final String AUTO_CV = "Raise the ATS score for this posting: work in the posting’s exact keywords wherever the CV or project notes truly support them, put the most relevant bullets and projects first, and keep the summary aligned to the role.";
    static final String AUTO_LETTER = "Raise the cover letter’s ATS keyword match for this posting: weave the posting’s exact key terms into the sentences wherever the CV or project notes truly support them, keep the same structure, voice and length.";

    private final ApplicationService apps;
    private final JobApplicationRepository repo;
    private final CandidateProfileRepository profiles;
    private final KnowledgeBaseService knowledge;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final CvMerger merger;
    private final LetterFactory letters;
    private final JsonAnswers answers;
    private final CurrentUser user;
    private final Clock clock;

    public ImproveService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles,
                          KnowledgeBaseService knowledge, AiGateway ai, PromptFactory prompts, CvMerger merger, LetterFactory letters,
                          ObjectMapper mapper, CurrentUser user, Clock clock) {
        this.apps = apps;
        this.repo = repo;
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.ai = ai;
        this.prompts = prompts;
        this.merger = merger;
        this.letters = letters;
        this.answers = new JsonAnswers(mapper);
        this.user = user;
        this.clock = clock;
    }

    @Override
    public Suggestions suggest(String id, DocumentKind kind) {
        JobApplication j = apps.get(id);
        AtsResult a = apps.score(j, kind).orElseThrow(() -> new IllegalStateException("Add the posting text to score this document"));
        JsonNode r = ai.json(PromptIds.IMPROVE_SUGGEST, prompts.improveSuggest(j, kind, a.allMissing(), knowledge.projectEvidence()));
        List<Suggestion> list = r.path("suggestions").isArray()
                ? java.util.stream.StreamSupport.stream(r.path("suggestions").spliterator(), false)
                    .map(s -> new Suggestion(s.path("title").asText(""), s.path("detail").asText(""), s.path("evidence").asText(""))).toList()
                : List.of();
        return new Suggestions(list, JsonAnswers.strings(r.get("canAdd")), JsonAnswers.strings(r.get("cannotAdd")));
    }

    @Override
    public ScoreEntry improveAutomatically(String id, DocumentKind kind) {
        return revise(id, kind, kind == DocumentKind.CV ? AUTO_CV : AUTO_LETTER, "Improve score automatically");
    }

    @Override
    public ScoreEntry revise(String id, DocumentKind kind, String instruction) {
        if (instruction == null || instruction.isBlank()) {
            throw new IllegalArgumentException("Say what to change");
        }
        return revise(id, kind, instruction.strip(), "Revise: " + instruction.strip());
    }

    private ScoreEntry revise(String id, DocumentKind kind, String instruction, String label) {
        JobApplication j = apps.get(id);
        int before = apps.scoreValue(j, kind).orElse(0);
        var evidence = knowledge.projectEvidence();
        if (kind == DocumentKind.CV) {
            JsonNode res = ai.json(PromptIds.CV_TAILOR, prompts.cvTailor(j.cv(), j.posting(), instruction, evidence));
            j.applyAiRevision(kind, merger.merge(j.cv(), answers.tailoring(res)), null, clock.instant());
        } else {
            CandidateProfile p = profiles.find(user.id()).orElseGet(() -> CandidateProfile.empty(user.id()));
            JsonNode res = ai.json(PromptIds.LETTER_WRITE, prompts.letterRevise(j, p, instruction, evidence));
            if (!res.path("paragraphs").isArray()) {
                throw new AiException(AiErrorCode.INVALID_JSON, "The revised letter had no paragraphs");
            }
            CoverLetter nl = letters.fromAnswer(answers.toMap(res), j.letter().date());
            j.applyAiRevision(kind, null, nl, clock.instant());
        }
        int after = apps.scoreValue(j, kind).orElse(0);
        ScoreEntry entry = new ScoreEntry(kind, before, after, label, clock.instant());
        j.recordScore(entry, clock.instant());
        repo.save(j);
        return entry;
    }
}
