package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;

/** F-MASTER-01..03. */
public interface ProfileUseCase {
    CandidateProfile get();

    CandidateProfile update(Cv cv, CoverLetter letter, String notes, String styleExample);

    /** F-MASTER-02: converts raw CV text to the CV shape with the model; the caller reviews before saving. */
    Cv importCv(String cvText);
}
