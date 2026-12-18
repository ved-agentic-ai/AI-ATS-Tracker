package com.applicationdesk.adapter.in.web;

import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.model.ScoreEntry;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** API representation of an application, including the current ATS scores and whether Undo is available. */
public record ApplicationView(String id, String company, String role, String location, String hiringManager, String url, String notes,
                              String status, Instant createdAt, Instant updatedAt, String posting, String postingLanguage,
                              String postingEnglish, Cv cv, CoverLetter letter, FitAssessment fit, List<Message> messages,
                              List<ChatTurn> chat, List<ScoreEntry> scoreLog, Map<String, String> promptVersions,
                              Integer cvScore, Integer letterScore, boolean canUndoCv, boolean canUndoLetter, long version) {

    static ApplicationView of(JobApplication j, Integer cvScore, Integer letterScore) {
        return new ApplicationView(j.id(), j.company(), j.role(), j.location(), j.hiringManager(), j.url(), j.notes(), j.status().wire(),
                j.createdAt(), j.updatedAt(), j.posting(), j.postingLanguage(), j.postingEnglish(), j.cv(), j.letter(), j.fit(),
                j.messages(), j.chat(), j.scoreLog(), j.promptVersions(), cvScore, letterScore, j.previousCv() != null,
                j.previousLetter() != null, j.version());
    }

    /** Compact row for lists (no documents, no posting). */
    public record Summary(String id, String company, String role, String location, String status, Instant createdAt, Integer cvScore,
                          String fitVerdict, int messages) {
    }
}
