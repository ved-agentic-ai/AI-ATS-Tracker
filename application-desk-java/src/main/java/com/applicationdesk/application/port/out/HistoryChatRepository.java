package com.applicationdesk.application.port.out;

import com.applicationdesk.domain.model.ChatTurn;
import java.util.List;

/** The "Ask your history" conversation, one per owner. */
public interface HistoryChatRepository {
    List<ChatTurn> load(String ownerId);

    void save(String ownerId, List<ChatTurn> turns);
}
