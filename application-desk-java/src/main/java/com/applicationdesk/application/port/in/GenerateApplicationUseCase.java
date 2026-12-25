package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.JobApplication;

/** F-GEN-01: posting in, tailored CV + cover letter + fit check (+ translation) out, saved as a new application. */
public interface GenerateApplicationUseCase {

    record Command(String posting, String url) {
        public Command {
            if (posting == null || posting.isBlank()) {
                throw new IllegalArgumentException("Paste the job posting first.");
            }
            posting = posting.strip();
            url = url == null ? "" : url.strip();
        }
    }

    JobApplication generate(Command command);
}
