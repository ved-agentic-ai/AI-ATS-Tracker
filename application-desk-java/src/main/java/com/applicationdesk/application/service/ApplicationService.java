package com.applicationdesk.application.service;

import com.applicationdesk.application.port.in.NotFoundException;
import com.applicationdesk.application.port.in.ManageApplicationsUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.domain.ats.AtsEngine;
import com.applicationdesk.domain.ats.AtsResult;
import com.applicationdesk.domain.cv.TruthChecker;
import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.text.CvTextRenderer;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

/** Reading, editing, scoring and deleting applications. No model calls here: everything is deterministic. */
public class ApplicationService implements ManageApplicationsUseCase {

    private final JobApplicationRepository applications;
    private final CandidateProfileRepository profiles;
    private final KnowledgeBaseService knowledge;
    private final AtsEngine ats;
    private final TruthChecker truth;
    private final CurrentUser user;
    private final Clock clock;

    public ApplicationService(JobApplicationRepository applications, CandidateProfileRepository profiles, KnowledgeBaseService knowledge,
                              AtsEngine ats, TruthChecker truth, CurrentUser user, Clock clock) {
        this.applications = applications;
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.ats = ats;
        this.truth = truth;
        this.user = user;
        this.clock = clock;
    }

    @Override
    public List<JobApplication> list() {
        return applications.findAll(user.id());
    }

    @Override
    public JobApplication get(String id) {
        return applications.find(user.id(), id).orElseThrow(() -> new NotFoundException("Application", id));
    }

    @Override
    public JobApplication updateDetails(String id, String company, String role, String location, String hiringManager, String url, String notes) {
        JobApplication j = get(id);
        j.updateDetails(company, role, location, hiringManager, url, notes, clock.instant());
        return applications.save(j);
    }

    @Override
    public JobApplication changeStatus(String id, ApplicationStatus status) {
        JobApplication j = get(id);
        j.changeStatus(status, clock.instant());
        return applications.save(j);
    }

    @Override
    public JobApplication editCv(String id, Cv cv) {
        JobApplication j = get(id);
        j.reviseCv(cv, clock.instant());
        return applications.save(j);
    }

    @Override
    public JobApplication editLetter(String id, CoverLetter letter) {
        JobApplication j = get(id);
        j.reviseLetter(letter, clock.instant());
        return applications.save(j);
    }

    @Override
    public JobApplication undo(String id, DocumentKind kind) {
        JobApplication j = get(id);
        if (!j.undo(kind, clock.instant())) {
            throw new IllegalStateException("Nothing to undo");
        }
        return applications.save(j);
    }

    @Override
    public void delete(String id) {
        if (!applications.delete(user.id(), id)) {
            throw new NotFoundException("Application", id);
        }
    }

    @Override
    public Optional<AtsResult> score(String id, DocumentKind kind) {
        return score(get(id), kind);
    }

    /** CV score = overall score of the CV text; letter score = keyword score of the letter text (F-ATS-01/02). */
    public Optional<AtsResult> score(JobApplication j, DocumentKind kind) {
        String text = kind == DocumentKind.CV ? CvTextRenderer.cvToText(j.cv()) : CvTextRenderer.letterToText(j.letter());
        return ats.analyze(text, j.postingForScoring());
    }

    @Override
    public Optional<Integer> scoreValue(JobApplication j, DocumentKind kind) {
        return score(j, kind).map(a -> kind == DocumentKind.CV ? a.overallScore() : a.keywordScore());
    }

    @Override
    public List<String> truthCheck(String id) {
        JobApplication j = get(id);
        CandidateProfile p = profiles.find(user.id()).orElseGet(() -> CandidateProfile.empty(user.id()));
        return truth.unsupportedClaims(j.cv(), p.cv(), knowledge.evidenceText());
    }
}
