package com.applicationdesk.adapter.out.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiCallTraceJpa extends JpaRepository<AiCallTraceEntity, Long> {
    List<AiCallTraceEntity> findByOwnerIdOrderByStartedAtDesc(String ownerId, Pageable page);
}
