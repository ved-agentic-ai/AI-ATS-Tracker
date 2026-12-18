package com.applicationdesk.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository (implementation generated at runtime). */
public interface JobApplicationJpa extends JpaRepository<JobApplicationEntity, String> {
    Optional<JobApplicationEntity> findByIdAndOwnerId(String id, String ownerId);

    List<JobApplicationEntity> findByOwnerIdOrderByCreatedAtDesc(String ownerId);
}
