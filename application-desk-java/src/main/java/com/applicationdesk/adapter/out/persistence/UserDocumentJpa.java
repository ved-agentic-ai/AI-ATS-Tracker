package com.applicationdesk.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserDocumentJpa extends JpaRepository<UserDocumentEntity, UserDocumentEntity.Key> {
    List<UserDocumentEntity> findByOwnerIdOrderByDocIdAsc(String ownerId);

    long countByOwnerId(String ownerId);
}
