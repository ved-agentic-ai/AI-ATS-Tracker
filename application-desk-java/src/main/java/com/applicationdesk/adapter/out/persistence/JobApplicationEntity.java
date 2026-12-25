package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/** Row of {@code job_application}. Field access only; mapping logic lives in {@link JobApplicationPersistenceAdapter}. */
@Entity
@Table(name = "job_application")
public class JobApplicationEntity {
    @Id
    String id;
    @Column(name = "owner_id", nullable = false)
    String ownerId;
    String company;
    String role;
    String location;
    @Column(name = "hiring_manager")
    String hiringManager;
    String url;
    @Column(columnDefinition = "text")
    String notes;
    @Column(nullable = false)
    String status;
    @Column(columnDefinition = "text", nullable = false)
    String posting;
    @Column(name = "posting_language")
    String postingLanguage;
    @Column(name = "posting_english", columnDefinition = "text")
    String postingEnglish;
    @Column(name = "cv_json", columnDefinition = "text")
    String cvJson;
    @Column(name = "letter_json", columnDefinition = "text")
    String letterJson;
    @Column(name = "fit_json", columnDefinition = "text")
    String fitJson;
    @Column(name = "previous_cv_json", columnDefinition = "text")
    String previousCvJson;
    @Column(name = "previous_letter_json", columnDefinition = "text")
    String previousLetterJson;
    @Column(name = "messages_json", columnDefinition = "text")
    String messagesJson;
    @Column(name = "chat_json", columnDefinition = "text")
    String chatJson;
    @Column(name = "score_log_json", columnDefinition = "text")
    String scoreLogJson;
    @Column(name = "prompt_versions_json", columnDefinition = "text")
    String promptVersionsJson;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;
    @Version
    Long version; // null until first insert, so Spring Data knows the entity is new
}
