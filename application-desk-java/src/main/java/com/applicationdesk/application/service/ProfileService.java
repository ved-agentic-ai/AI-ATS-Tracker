package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.ProfileUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Master CV, master letter and candidate notes (F-MASTER-01..03). */
public class ProfileService implements ProfileUseCase {

    /** The CV shape shown to the model in {@code cv.import}, with hints (same text as the browser app). */
    static final String CV_SHAPE = "{\"name\":\"\",\"title\":\"\",\"contacts\":[{\"label\":\"Email\",\"value\":\"\"}],\"summary\":\"\","
            + "\"experience\":[{\"role\":\"\",\"company\":\"\",\"dates\":\"\",\"location\":\"\",\"blurb\":\"one-line company description if present\",\"bullets\":[\"**Label:** text\"]}],"
            + "\"liveProjects\":{\"title\":\"\",\"intro\":\"\",\"tech\":\"\",\"links\":[\"\"]},\"projects\":[{\"name\":\"\",\"client\":\"\",\"tech\":\"\",\"bullets\":[\"\"]}],"
            + "\"skills\":[{\"category\":\"\",\"items\":\"comma-separated\"}],\"certifications\":[{\"name\":\"\",\"issuer\":\"\",\"date\":\"\"}],"
            + "\"education\":[{\"degree\":\"\",\"school\":\"\"}],\"languages\":[{\"name\":\"\",\"level\":\"\"}]}";

    private final CandidateProfileRepository profiles;
    private final CurrentUser user;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final ObjectMapper mapper;

    public ProfileService(CandidateProfileRepository profiles, CurrentUser user, AiGateway ai, PromptFactory prompts, ObjectMapper mapper) {
        this.profiles = profiles;
        this.user = user;
        this.ai = ai;
        this.prompts = prompts;
        this.mapper = mapper;
    }

    @Override
    public CandidateProfile get() {
        return profiles.find(user.id()).orElseGet(() -> CandidateProfile.empty(user.id()));
    }

    @Override
    public CandidateProfile update(Cv cv, CoverLetter letter, String notes, String styleExample) {
        CandidateProfile current = get();
        return profiles.save(new CandidateProfile(user.id(), cv == null ? current.cv() : cv, letter == null ? current.letter() : letter,
                notes == null ? current.notes() : notes, styleExample == null ? current.styleExample() : styleExample));
    }

    @Override
    public Cv importCv(String cvText) {
        if (cvText == null || cvText.strip().length() < 30) {
            throw new IllegalArgumentException("The CV text is too short to import");
        }
        try {
            var answer = ai.json(PromptIds.CV_IMPORT, prompts.cvImport(CV_SHAPE, cvText));
            return mapper.treeToValue(answer, Cv.class);
        } catch (JsonProcessingException e) {
            throw new com.applicationdesk.application.ai.AiException(com.applicationdesk.application.ai.AiErrorCode.INVALID_JSON, "CV import answer did not match the CV shape", e);
        }
    }
}
