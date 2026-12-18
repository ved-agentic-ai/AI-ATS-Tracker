package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "ai_call_trace")
public class AiCallTraceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "owner_id", nullable = false)
    String ownerId;
    @Column(name = "prompt_id", nullable = false)
    String promptId;
    @Column(name = "prompt_version")
    int promptVersion;
    String model;
    @Column(name = "started_at", nullable = false)
    Instant startedAt;
    @Column(name = "duration_ms")
    long durationMs;
    @Column(name = "prompt_chars")
    int promptChars;
    @Column(name = "answer_chars")
    int answerChars;
    boolean ok;
    @Column(name = "error_code")
    String errorCode;
    @Column(name = "issues_json", columnDefinition = "text")
    String issuesJson;
}
