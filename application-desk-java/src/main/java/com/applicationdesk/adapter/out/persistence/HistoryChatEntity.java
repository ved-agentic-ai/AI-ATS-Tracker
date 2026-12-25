package com.applicationdesk.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "history_chat")
public class HistoryChatEntity {
    @Id
    @Column(name = "owner_id")
    String ownerId;
    @Column(name = "turns_json", columnDefinition = "text")
    String turnsJson;
}
