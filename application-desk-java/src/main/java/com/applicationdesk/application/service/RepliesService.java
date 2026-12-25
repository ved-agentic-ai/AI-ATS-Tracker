package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.RecruiterRepliesUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import java.time.Clock;

/** F-REP-01: the recruiter conversation of an application. */
public class RepliesService implements RecruiterRepliesUseCase {

    private final ApplicationService apps;
    private final JobApplicationRepository repo;
    private final CandidateProfileRepository profiles;
    private final KnowledgeBaseService knowledge;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final CurrentUser user;
    private final Clock clock;

    public RepliesService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles,
                          KnowledgeBaseService knowledge, AiGateway ai, PromptFactory prompts, CurrentUser user, Clock clock) {
        this.apps = apps;
        this.repo = repo;
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.ai = ai;
        this.prompts = prompts;
        this.user = user;
        this.clock = clock;
    }

    @Override
    public JobApplication addIncoming(String id, String text, String senderName) {
        requireText(text);
        JobApplication j = apps.get(id);
        j.addMessage(new Message(Message.Party.THEM, senderName, clock.instant(), text.strip()), clock.instant());
        return repo.save(j);
    }

    @Override
    public String suggestReply(String id, String instruction, String draft) {
        JobApplication j = apps.get(id);
        String notes = profiles.find(user.id()).map(CandidateProfile::notes).orElse("");
        return ai.text(PromptIds.REPLY_DRAFT, prompts.replyDraft(j, notes, instruction, draft, knowledge.projectEvidence()));
    }

    @Override
    public JobApplication markSent(String id, String text) {
        requireText(text);
        JobApplication j = apps.get(id);
        j.addMessage(new Message(Message.Party.ME, "", clock.instant(), text.strip()), clock.instant());
        return repo.save(j);
    }

    private static void requireText(String t) {
        if (t == null || t.isBlank()) {
            throw new IllegalArgumentException("The message is empty");
        }
    }
}
