package com.applicationdesk.config;

import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.ai.LooseJsonParser;
import com.applicationdesk.application.ai.OutputContractValidator;
import com.applicationdesk.application.port.out.AiTraceRepository;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.HistoryChatRepository;
import com.applicationdesk.application.port.out.IdGenerator;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.port.out.LanguageModel;
import com.applicationdesk.application.port.out.ProjectNoteRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.prompt.PromptTemplate;
import com.applicationdesk.application.prompt.PromptTemplateParser;
import com.applicationdesk.application.rag.ApplicationChunker;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.application.rag.Retriever;
import com.applicationdesk.application.export.DocumentExporter;
import com.applicationdesk.application.service.ApplicationService;
import com.applicationdesk.application.service.ExportService;
import com.applicationdesk.application.service.ChatService;
import com.applicationdesk.application.service.FitService;
import com.applicationdesk.application.service.GenerationService;
import com.applicationdesk.application.service.ImproveService;
import com.applicationdesk.application.service.KnowledgeBaseService;
import com.applicationdesk.application.service.ProfileService;
import com.applicationdesk.application.service.RepliesService;
import com.applicationdesk.domain.ats.AtsEngine;
import com.applicationdesk.domain.cv.CvMerger;
import com.applicationdesk.domain.cv.LetterFactory;
import com.applicationdesk.domain.cv.TruthChecker;
import com.applicationdesk.domain.fit.FitNormalizer;
import com.applicationdesk.domain.lang.LanguageDetector;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.applicationdesk.application.port.out.UserDocumentRepository;
import com.applicationdesk.application.service.RelayCompletionService;
import com.applicationdesk.application.service.UserDocumentService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Composition root: the only place that knows concrete classes. Domain and application classes carry no Spring
 * annotations (so they stay framework-free and unit-testable); they become beans here.
 */
@Configuration
public class CoreConfig {

    // ---------------------------------------------------------------- infrastructure values
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    ZoneId zone(AppProperties props) {
        return ZoneId.of(props.timeZone());
    }

    /** Virtual threads: model calls are I/O-bound, so one cheap thread per call is the simplest scalable choice. */
    @Bean(destroyMethod = "close")
    ExecutorService aiExecutor() {
        // The wrapper copies the caller's security context (the Cognito user) onto each worker thread, so
        // CurrentUser and owner-scoped repositories keep working inside fan-out generation.
        return new org.springframework.security.concurrent.DelegatingSecurityContextExecutorService(
                Executors.newVirtualThreadPerTaskExecutor());
    }

    @Bean
    IdGenerator idGenerator() {
        SecureRandom random = new SecureRandom();
        return prefix -> prefix + "-" + Long.toString(System.currentTimeMillis(), 36) + Long.toString(Math.abs(random.nextLong()) % 1_000_000L, 36);
    }

    // ---------------------------------------------------------------- domain (pure rules)
    @Bean AtsEngine atsEngine() { return new AtsEngine(); }
    @Bean CvMerger cvMerger() { return new CvMerger(); }
    @Bean LetterFactory letterFactory() { return new LetterFactory(); }
    @Bean TruthChecker truthChecker() { return new TruthChecker(); }
    @Bean FitNormalizer fitNormalizer() { return new FitNormalizer(); }
    @Bean LanguageDetector languageDetector() { return new LanguageDetector(); }

    // ---------------------------------------------------------------- prompts, contracts, RAG
    /** Loads the shared, versioned templates ({@code classpath:prompts/*.md}, copied from ApplicationDesk/prompts). */
    @Bean
    PromptRegistry promptRegistry() throws IOException {
        PromptTemplateParser parser = new PromptTemplateParser();
        List<PromptTemplate> all = new ArrayList<>();
        for (Resource r : new PathMatchingResourcePatternResolver().getResources("classpath:prompts/*.md")) {
            all.add(parser.parse(r.getFilename(), r.getContentAsString(StandardCharsets.UTF_8)));
        }
        if (all.isEmpty()) {
            throw new IllegalStateException("No prompt templates on the classpath (expected prompts/*.md)");
        }
        return new PromptRegistry(all);
    }

    @Bean
    OutputContractValidator outputContractValidator(ObjectMapper mapper) throws IOException {
        Map<String, JsonNode> schemas = new HashMap<>();
        for (Resource r : new PathMatchingResourcePatternResolver().getResources("classpath:schemas/ai/*.schema.json")) {
            try (var in = r.getInputStream()) {
                JsonNode n = mapper.readTree(in);
                schemas.put(n.get("$id").asText(), n);
            } catch (IOException e) {
                throw new UncheckedIOException("Bad schema " + r.getFilename(), e);
            }
        }
        return new OutputContractValidator(schemas);
    }

    @Bean KnowledgeBase knowledgeBase(PromptRegistry p, Retriever r) { return new KnowledgeBase(p, r); }
    @Bean ProjectChunker projectChunker() { return new ProjectChunker(); }
    @Bean ApplicationChunker applicationChunker(ZoneId zone) { return new ApplicationChunker(zone); }

    @Bean
    PromptFactory promptFactory(PromptRegistry p, KnowledgeBase kb, ObjectMapper mapper, ZoneId zone) {
        return new PromptFactory(p, kb, mapper, zone);
    }

    @Bean
    LooseJsonParser looseJsonParser(ObjectMapper mapper) {
        return new LooseJsonParser(mapper);
    }

    @Bean
    AiGateway aiGateway(LanguageModel model, PromptRegistry p, OutputContractValidator v, LooseJsonParser parser, AiTraceRepository traces,
                        CurrentUser user, Clock clock) {
        return new AiGateway(model, p, v, parser, traces, user, clock);
    }

    // ---------------------------------------------------------------- use cases
    @Bean
    KnowledgeBaseService knowledgeBaseService(ProjectNoteRepository notes, JobApplicationRepository apps, ProjectChunker pc, ApplicationChunker ac,
                                              KnowledgeBase kb, CurrentUser user, IdGenerator ids, ObjectMapper mapper, Clock clock) {
        return new KnowledgeBaseService(notes, apps, pc, ac, kb, user, ids, mapper, clock);
    }

    @Bean
    ProfileService profileService(CandidateProfileRepository profiles, CurrentUser user, AiGateway ai, PromptFactory prompts, ObjectMapper mapper) {
        return new ProfileService(profiles, user, ai, prompts, mapper);
    }

    @Bean
    ApplicationService applicationService(JobApplicationRepository apps, CandidateProfileRepository profiles, KnowledgeBaseService kb,
                                          AtsEngine ats, TruthChecker truth, CurrentUser user, Clock clock) {
        return new ApplicationService(apps, profiles, kb, ats, truth, user, clock);
    }

    @Bean
    GenerationService generationService(AiGateway ai, PromptFactory prompts, CandidateProfileRepository profiles, JobApplicationRepository apps,
                                        KnowledgeBaseService kb, CvMerger merger, LetterFactory letters, FitNormalizer fits, LanguageDetector lang,
                                        ObjectMapper mapper, CurrentUser user, IdGenerator ids, Clock clock, ZoneId zone, ExecutorService aiExecutor) {
        return new GenerationService(ai, prompts, profiles, apps, kb, merger, letters, fits, lang, mapper, user, ids, clock, zone, aiExecutor);
    }

    @Bean
    FitService fitService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles, KnowledgeBaseService kb,
                          AiGateway ai, PromptFactory prompts, FitNormalizer n, ObjectMapper mapper, CurrentUser user, Clock clock) {
        return new FitService(apps, repo, profiles, kb, ai, prompts, n, mapper, user, clock);
    }

    @Bean
    ImproveService improveService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles, KnowledgeBaseService kb,
                                  AiGateway ai, PromptFactory prompts, CvMerger merger, LetterFactory letters, ObjectMapper mapper, CurrentUser user,
                                  Clock clock) {
        return new ImproveService(apps, repo, profiles, kb, ai, prompts, merger, letters, mapper, user, clock);
    }

    @Bean
    RepliesService repliesService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles, KnowledgeBaseService kb,
                                  AiGateway ai, PromptFactory prompts, CurrentUser user, Clock clock) {
        return new RepliesService(apps, repo, profiles, kb, ai, prompts, user, clock);
    }

    @Bean
    DocumentExporter documentExporter() {
        return new DocumentExporter();
    }

    @Bean
    ExportService exportService(ApplicationService apps, ProfileService profile, DocumentExporter exporter) {
        return new ExportService(apps, profile, exporter);
    }

    @Bean
    ChatService chatService(ApplicationService apps, JobApplicationRepository repo, CandidateProfileRepository profiles, HistoryChatRepository history,
                            KnowledgeBaseService kb, AiGateway ai, PromptFactory prompts, CurrentUser user, Clock clock) {
        return new ChatService(apps, repo, profiles, history, kb, ai, prompts, user, clock);
    }

    // ---------------------------------------------------------------- Phase 3: browser app served by the service
    @Bean
    UserDocumentService userDocumentService(UserDocumentRepository repo, CurrentUser user, ObjectMapper mapper, Clock clock) {
        return new UserDocumentService(repo, user, mapper, clock);
    }

    @Bean
    RelayCompletionService relayCompletionService(AiGateway ai) {
        return new RelayCompletionService(ai);
    }
}
