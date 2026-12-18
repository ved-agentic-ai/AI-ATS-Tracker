package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "project_note")
public class ProjectNoteEntity {
    @Id
    String id;
    @Column(name = "owner_id", nullable = false)
    String ownerId;
    String title;
    @Column(columnDefinition = "text")
    String summary;
    @Column(name = "content_json", columnDefinition = "text")
    String contentJson;
    @Column(name = "use_in_retrieval", nullable = false)
    boolean useInRetrieval;
    @Column(name = "sort_order", nullable = false)
    int sortOrder;
    @Column(name = "added_at", nullable = false)
    Instant addedAt;
}
