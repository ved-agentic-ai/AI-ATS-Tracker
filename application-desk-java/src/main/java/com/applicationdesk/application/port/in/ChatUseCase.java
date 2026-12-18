package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.ChatTurn;
import java.util.List;

/** F-CHAT-01 (per application) and F-CHAT-02 (whole history, RAG). */
public interface ChatUseCase {
    ChatTurn askAboutApplication(String applicationId, String question);

    ChatTurn askHistory(String question);

    List<ChatTurn> history();

    void clearHistory();
}
