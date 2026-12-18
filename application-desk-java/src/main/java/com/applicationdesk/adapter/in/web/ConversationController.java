package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.port.in.ChatUseCase;
import com.applicationdesk.application.port.in.RecruiterRepliesUseCase;
import com.applicationdesk.application.port.in.ManageApplicationsUseCase;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.DocumentKind;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Recruiter replies (F-REP-01), per-application chat (F-CHAT-01) and "Ask your history" (F-CHAT-02). */
@RestController
@Tag(name = "Conversations")
public class ConversationController {

    private final RecruiterRepliesUseCase replies;
    private final ChatUseCase chat;
    private final ManageApplicationsUseCase apps;

    public ConversationController(RecruiterRepliesUseCase replies, ChatUseCase chat, ManageApplicationsUseCase apps) {
        this.replies = replies;
        this.chat = chat;
        this.apps = apps;
    }

    @PostMapping("/api/applications/{id}/messages/incoming")
    @Operation(summary = "Add a message received from the recruiter")
    public ApplicationView incoming(@PathVariable String id, @Valid @RequestBody Requests.IncomingMessage b) {
        return view(replies.addIncoming(id, b.text(), b.name()));
    }

    @PostMapping("/api/applications/{id}/messages/suggestion")
    @Operation(summary = "Suggest the next reply, or refine a draft")
    public Map<String, String> suggest(@PathVariable String id, @Valid @RequestBody Requests.SuggestReply b) {
        return Map.of("reply", replies.suggestReply(id, b.instruction(), b.draft()));
    }

    @PostMapping("/api/applications/{id}/messages/sent")
    @Operation(summary = "Record a reply as sent")
    public ApplicationView sent(@PathVariable String id, @Valid @RequestBody Requests.SentMessage b) {
        return view(replies.markSent(id, b.text()));
    }

    @PostMapping("/api/applications/{id}/chat")
    @Operation(summary = "Ask about one application")
    public ChatTurn ask(@PathVariable String id, @Valid @RequestBody Requests.Question b) {
        return chat.askAboutApplication(id, b.question());
    }

    @GetMapping("/api/history/chat")
    public List<ChatTurn> history() {
        return chat.history();
    }

    @PostMapping("/api/history/chat")
    @Operation(summary = "Ask anything about past applications, replies, chats and projects (RAG)")
    public ChatTurn askHistory(@Valid @RequestBody Requests.Question b) {
        return chat.askHistory(b.question());
    }

    @DeleteMapping("/api/history/chat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        chat.clearHistory();
    }

    private ApplicationView view(com.applicationdesk.domain.model.JobApplication j) {
        return ApplicationView.of(j, apps.scoreValue(j, DocumentKind.CV).orElse(null), apps.scoreValue(j, DocumentKind.LETTER).orElse(null));
    }
}
