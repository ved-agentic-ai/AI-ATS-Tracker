package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.ats.AtsResult;
import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import java.util.List;
import java.util.Optional;

/** F-ORG-01/02, F-EDIT-01, F-ATS-01/02/04: list, read, edit, score and delete applications. */
public interface ManageApplicationsUseCase {

    List<JobApplication> list();

    JobApplication get(String id);

    JobApplication updateDetails(String id, String company, String role, String location, String hiringManager, String url, String notes);

    JobApplication changeStatus(String id, ApplicationStatus status);

    JobApplication editCv(String id, Cv cv);

    JobApplication editLetter(String id, CoverLetter letter);

    JobApplication undo(String id, DocumentKind kind);

    void delete(String id);

    /** ATS score of the tailored document against the posting (empty when there is no posting text). */
    Optional<AtsResult> score(String id, DocumentKind kind);

    /** The number shown in the score ring: CV = overall score, letter = keyword score. */
    Optional<Integer> scoreValue(JobApplication application, DocumentKind kind);

    /** F-ATS-04: terms and numbers in the tailored CV the evidence does not contain. */
    List<String> truthCheck(String id);
}
