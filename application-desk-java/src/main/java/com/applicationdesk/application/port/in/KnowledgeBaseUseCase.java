package com.applicationdesk.application.port.in;

import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.domain.model.ProjectNote;
import java.util.List;

/** F-WORK-01: the candidate's own project notes, used as retrieval evidence. */
public interface KnowledgeBaseUseCase {
    List<ProjectNote> list();

    /**
     * Import JSON (an object, an array, or {@code {"projects":[...]}}) or plain text. Returns the created notes.
     */
    List<ProjectNote> importNotes(String content, String titleForText);

    ProjectNote setUseInRetrieval(String id, boolean use);

    void delete(String id);

    /** Preview what retrieval returns for a query (debugging / transparency). */
    List<Chunk> search(String query, int k);
}
