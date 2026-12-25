package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.ChatUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.HistoryChatRepository;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.JobApplication;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * F-CHAT-01 and F-CHAT-02.
 *
 * <p>"Ask your history" is the clearest RAG use case in the app: the question (plus the tail of the recent
 * conversation, so follow-ups like "and what did they answer?" still retrieve the right records) is run against
 * every project chunk and every application's history; the top 14 records within 16,000 characters go into the
 * first turn, together with a compact index of all applications for counting questions ("how many offers?").
 */
public class ChatService implements ChatUseCase {

    static final int HISTORY_K = 14;
    static final int HISTORY_BUDGET = 16_000;

    private final ApplicationService apps;
    private final JobApplicationRepository repo;
    private final CandidateProfileRepository profiles;
    private final HistoryChatRepository historyRepo;
    private final KnowledgeBaseService knowledge;
    private final AiGateway ai;
    private final PromptFactory prompts;
    private final CurrentUser user;
    private final Clock clock;

    public ChatService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles,
                       HistoryChatRepository historyRepo, KnowledgeBaseService knowledge, AiGateway ai, PromptFactory prompts,
                       CurrentUser user, Clock clock) {
        this.apps = apps;
        this.repo = repo;
        this.profiles = profiles;
        this.historyRepo = historyRepo;
        this.knowledge = knowledge;
        this.ai = ai;
        this.prompts = prompts;
        this.user = user;
        this.clock = clock;
    }

    @Override
    public ChatTurn askAboutApplication(String id, String question) {
        String q = requireQuestion(question);
        JobApplication j = apps.get(id);
        j.addChatTurn(new ChatTurn(ChatTurn.Role.USER, q, clock.instant()), clock.instant());
        String notes = profiles.find(user.id()).map(CandidateProfile::notes).orElse("");
        List<Chunk> evidence = knowledge.projectEvidence();
        String ctx = prompts.chatApplicationContext(j, notes, q, evidence);
        String answer = ai.conversation(PromptIds.CHAT_APPLICATION, PromptFactory.chatTurns(ctx, j.chat()));
        // Citations: the same retrieval the prompt used (deterministic), reported back to the user.
        List<String> sources = knowledge.retrieverSearchIn(q, evidence, 6).stream().map(Chunk::title).toList();
        ChatTurn reply = new ChatTurn(ChatTurn.Role.ASSISTANT, answer, clock.instant(), sources);
        j.addChatTurn(reply, clock.instant());
        repo.save(j);
        return reply;
    }

    @Override
    public ChatTurn askHistory(String question) {
        String q = requireQuestion(question);
        List<ChatTurn> turns = new ArrayList<>(historyRepo.load(user.id()));
        turns.add(new ChatTurn(ChatTurn.Role.USER, q, clock.instant()));
        // Last 6 messages including this question (same as the browser app), so follow-ups keep their context.
        String previous = turns.subList(Math.max(0, turns.size() - 6), turns.size()).stream().map(ChatTurn::content).collect(Collectors.joining(" "));
        String query = q + " " + (previous.length() > 400 ? previous.substring(previous.length() - 400) : previous);
        List<Chunk> hits = knowledge.retrieverSearch(query, HISTORY_K, HISTORY_BUDGET);
        String ctx = prompts.chatHistoryContext(clock.instant(), apps.list(), hits);
        String answer = ai.conversation(PromptIds.CHAT_HISTORY, PromptFactory.chatTurns(ctx, turns));
        ChatTurn reply = new ChatTurn(ChatTurn.Role.ASSISTANT, answer, clock.instant(), hits.stream().map(Chunk::title).distinct().limit(8).toList());
        turns.add(reply);
        historyRepo.save(user.id(), turns.subList(Math.max(0, turns.size() - 200), turns.size()));
        return reply;
    }

    @Override
    public List<ChatTurn> history() {
        return historyRepo.load(user.id());
    }

    @Override
    public void clearHistory() {
        historyRepo.save(user.id(), List.of());
    }

    private static String requireQuestion(String q) {
        if (q == null || q.isBlank()) {
            throw new IllegalArgumentException("Ask a question first");
        }
        return q.strip();
    }
}
