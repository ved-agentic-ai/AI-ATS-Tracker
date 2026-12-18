package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "candidate_profile")
public class CandidateProfileEntity {
    @Id
    @Column(name = "owner_id")
    String ownerId;
    @Column(name = "cv_json", columnDefinition = "text")
    String cvJson;
    @Column(name = "letter_json", columnDefinition = "text")
    String letterJson;
    @Column(columnDefinition = "text")
    String notes;
    @Column(name = "style_example", columnDefinition = "text")
    String styleExample;
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;
}
