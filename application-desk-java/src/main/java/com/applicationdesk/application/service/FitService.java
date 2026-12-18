package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.FitCheckUseCase;
import com.applicationdesk.application.port.in.ManageApplicationsUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.domain.fit.FitNormalizer;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.JobApplication;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;

/** F-FIT-01/02: re-run the fit check against the tailored CV; suggest and save gap answers. */
public class FitService implements FitCheckUseCase {

    private final ManageApplicationsUseCase apps;
    private final JobApplicationRepository repo;
    private final CandidateProfileRepository profiles;
    private final KnowledgeBaseService knowledge;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final FitNormalizer normalizer;
    private final JsonAnswers answers;
    private final CurrentUser user;
    private final Clock clock;

    public FitService(ManageApplicationsUseCase apps, JobApplicationRepository repo, CandidateProfileRepository profiles,
                      KnowledgeBaseService knowledge, AiGateway ai, PromptFactory prompts, FitNormalizer normalizer,
                      ObjectMapper mapper, CurrentUser user, Clock clock) {
        this.apps = apps;
        this.repo = repo;
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.ai = ai;
        this.prompts = prompts;
        this.normalizer = normalizer;
        this.answers = new JsonAnswers(mapper);
        this.user = user;
        this.clock = clock;
    }

    @Override
    public JobApplication reassess(String id) {
        JobApplication j = apps.get(id);
        String notes = profiles.find(user.id()).map(CandidateProfile::notes).orElse("");
        var answer = ai.json(PromptIds.FIT_ASSESS, prompts.fitAssess(j.cv(), notes, j.posting(), knowledge.projectEvidence()));
        j.assessFit(normalizer.normalize(answers.toMap(answer)), clock.instant()); // keeps existing gap answers
        j.recordPromptVersion("fit", prompts.ref(PromptIds.FIT_ASSESS));
        return repo.save(j);
    }

    @Override
    public JobApplication suggestGapAnswer(String id, int gapIndex) {
        JobApplication j = apps.get(id);
        if (j.fit() == null || gapIndex < 0 || gapIndex >= j.fit().gaps().size()) {
            throw new IllegalArgumentException("No gap at index " + gapIndex);
        }
        String text = ai.text(PromptIds.FIT_GAP_ANSWER, prompts.gapAnswer(j, gapIndex, knowledge.projectEvidence()));
        j.answerGap(gapIndex, text, clock.instant());
        return repo.save(j);
    }

    @Override
    public JobApplication answerGap(String id, int gapIndex, String answer) {
        JobApplication j = apps.get(id);
        j.answerGap(gapIndex, answer, clock.instant());
        return repo.save(j);
    }
}
