package com.applicationdesk.application.port.out;

import com.applicationdesk.domain.model.ProjectNote;
import java.util.List;
import java.util.Optional;

public interface ProjectNoteRepository {
    /** In display order. */
    List<ProjectNote> findAll(String ownerId);

    Optional<ProjectNote> find(String ownerId, String id);

    ProjectNote save(ProjectNote note);

    boolean delete(String ownerId, String id);
}
