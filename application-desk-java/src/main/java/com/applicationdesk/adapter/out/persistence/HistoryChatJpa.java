package com.applicationdesk.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryChatJpa extends JpaRepository<HistoryChatEntity, String> {
}
