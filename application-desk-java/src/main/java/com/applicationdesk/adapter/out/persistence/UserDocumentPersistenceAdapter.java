package com.applicationdesk.adapter.out.persistence;

import com.applicationdesk.application.port.out.UserDocumentRepository;
import com.applicationdesk.domain.model.UserDocument;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: {@link UserDocumentRepository} on JPA (H2 locally, PostgreSQL on Amazon RDS). */
@Component
class UserDocumentPersistenceAdapter implements UserDocumentRepository {

    private final UserDocumentJpa jpa;

    UserDocumentPersistenceAdapter(UserDocumentJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDocument> findAll(String ownerId) {
        return jpa.findByOwnerIdOrderByDocIdAsc(ownerId).stream().map(e -> new UserDocument(e.docId, e.json, e.updatedAt)).toList();
    }

    @Override
    @Transactional
    public void save(String ownerId, UserDocument d) {
        UserDocumentEntity e = jpa.findById(new UserDocumentEntity.Key(ownerId, d.id())).orElseGet(UserDocumentEntity::new);
        e.ownerId = ownerId;
        e.docId = d.id();
        e.json = d.json();
        e.updatedAt = d.updatedAt();
        jpa.save(e);
    }

    @Override
    @Transactional
    public boolean delete(String ownerId, String id) {
        UserDocumentEntity.Key key = new UserDocumentEntity.Key(ownerId, id);
        if (!jpa.existsById(key)) {
            return false;
        }
        jpa.deleteById(key);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public long count(String ownerId) {
        return jpa.countByOwnerId(ownerId);
    }
}
