package com.applicationdesk.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectNoteJpa extends JpaRepository<ProjectNoteEntity, String> {
    List<ProjectNoteEntity> findByOwnerIdOrderBySortOrderAscAddedAtAsc(String ownerId);

    Optional<ProjectNoteEntity> findByIdAndOwnerId(String id, String ownerId);
}
