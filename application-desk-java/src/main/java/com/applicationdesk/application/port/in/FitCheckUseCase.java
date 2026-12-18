package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.JobApplication;

/** F-FIT-01/02. */
public interface FitCheckUseCase {
    JobApplication reassess(String applicationId);

    /** Ask the model for an honest first-person answer to one gap; saved on the application. */
    JobApplication suggestGapAnswer(String applicationId, int gapIndex);

    JobApplication answerGap(String applicationId, int gapIndex, String answer);
}
