package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.JobApplication;

/** F-REP-01. */
public interface RecruiterRepliesUseCase {
    JobApplication addIncoming(String applicationId, String text, String senderName);

    /** Suggest the next message, or refine {@code draft} when given; {@code instruction} is optional. */
    String suggestReply(String applicationId, String instruction, String draft);

    JobApplication markSent(String applicationId, String text);
}
