package com.applicationdesk.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateProfileJpa extends JpaRepository<CandidateProfileEntity, String> {
}
