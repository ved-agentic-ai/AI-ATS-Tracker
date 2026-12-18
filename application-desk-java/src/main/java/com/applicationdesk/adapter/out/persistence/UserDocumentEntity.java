package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** Row of {@code user_document}: primary key (owner, document id), so every lookup is owner-scoped by construction. */
@Entity
@Table(name = "user_document")
@IdClass(UserDocumentEntity.Key.class)
public class UserDocumentEntity {
    @Id
    @Column(name = "owner_id")
    String ownerId;
    @Id
    @Column(name = "doc_id")
    String docId;
    @Column(columnDefinition = "text", nullable = false)
    String json;
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    /** Composite key (JPA needs equals / hashCode on it). */
    public static class Key implements Serializable {
        String ownerId;
        String docId;

        public Key() {
        }

        public Key(String ownerId, String docId) {
            this.ownerId = ownerId;
            this.docId = docId;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(ownerId, k.ownerId) && Objects.equals(docId, k.docId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(ownerId, docId);
        }
    }
}
