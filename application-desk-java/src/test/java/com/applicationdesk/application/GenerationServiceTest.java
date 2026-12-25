package com.applicationdesk.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.ai.LooseJsonParser;
import com.applicationdesk.application.port.in.GenerateApplicationUseCase.Command;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.rag.ApplicationChunker;
import com.applicationdesk.application.rag.Bm25Retriever;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.application.service.ApplicationService;
import com.applicationdesk.application.service.ChatService;
import com.applicationdesk.application.service.GenerationService;
import com.applicationdesk.application.service.ImproveService;
import com.applicationdesk.application.service.KnowledgeBaseService;
import com.applicationdesk.domain.ats.AtsEngine;
import com.applicationdesk.domain.cv.CvMerger;
import com.applicationdesk.domain.cv.LetterFactory;
import com.applicationdesk.domain.cv.TruthChecker;
import com.applicationdesk.domain.fit.FitNormalizer;
import com.applicationdesk.domain.lang.LanguageDetector;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.support.InMemoryStores;
import com.applicationdesk.support.PromptFixture;
import com.applicationdesk.support.ScriptedModel;
import com.applicationdesk.support.TestResources;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Use-case tests: real services and domain, in-memory ports, scripted model (no Spring, no network). */
class GenerationServiceTest {

    static final String CV = "{\"title\":\"Lead Java Developer\",\"summary\":\"Lead backend engineer with Java, Kafka and AWS.\",\"experience\":[{\"i\":0,\"bullets\":[\"**Kafka:** Tuned Apache Kafka consumers.\"]}],\"projectOrder\":[0]}";
    static final String LETTER = "{\"company\":\"Acme\",\"role\":\"Lead Java Developer\",\"location\":\"Oslo\",\"paragraphs\":[\"I build Java services.\"]}";
    static final String FIT = "{\"requirements\":[{\"requirement\":\"Java\",\"type\":\"must\",\"status\":\"met\"}],\"verdict\":\"good\",\"score\":74,\"summary\":\"ok\",\"fits\":[],\"gaps\":[{\"point\":\"Norwegian\"}]}";

    private ScriptedModel model;
    private InMemoryStores.Applications apps;
    private InMemoryStores.Traces traces;
    private GenerationService generation;
    private ImproveService improve;
    private ChatService chat;
    private ApplicationService appService;

    @BeforeEach
    void setUp() {
        model = new ScriptedModel().on("tailor a candidate", CV).on("Write a cover letter", LETTER).on("Assess honestly", FIT)
                .on("Identify the language", "{\"language\":\"Swedish\",\"english\":\"We are looking for a Java developer.\"}")
                .on("You answer the candidate", "You applied to Acme (Oslo) on 15 January 2026.");
        var profiles = new InMemoryStores.Profiles();
        profiles.save(PromptFixture.profile());
        apps = new InMemoryStores.Applications();
        var notes = new InMemoryStores.Notes();
        notes.save(PromptFixture.project());
        traces = new InMemoryStores.Traces();
        var registry = TestResources.prompts();
        var kb = new KnowledgeBase(registry, new Bm25Retriever());
        var prompts = new PromptFactory(registry, kb, TestResources.MAPPER, ZoneOffset.UTC);
        var ai = new AiGateway(model, registry, TestResources.contracts(), new LooseJsonParser(TestResources.MAPPER), traces, InMemoryStores.USER, Clock.systemUTC());
        var knowledge = new KnowledgeBaseService(notes, apps, new ProjectChunker(), new ApplicationChunker(ZoneOffset.UTC), kb,
                InMemoryStores.USER, InMemoryStores.sequentialIds(), TestResources.MAPPER, Clock.systemUTC());
        generation = new GenerationService(ai, prompts, profiles, apps, knowledge, new CvMerger(), new LetterFactory(), new FitNormalizer(),
                new LanguageDetector(), TestResources.MAPPER, InMemoryStores.USER, InMemoryStores.sequentialIds(), Clock.systemUTC(), ZoneOffset.UTC,
                Executors.newVirtualThreadPerTaskExecutor());
        appService = new ApplicationService(apps, profiles, knowledge, new AtsEngine(), new TruthChecker(), InMemoryStores.USER, Clock.systemUTC());
        improve = new ImproveService(appService, apps, profiles, knowledge, ai, prompts, new CvMerger(), new LetterFactory(), TestResources.MAPPER,
                InMemoryStores.USER, Clock.systemUTC());
        chat = new ChatService(appService, apps, profiles, new InMemoryStores.History(), knowledge, ai, prompts, InMemoryStores.USER, Clock.systemUTC());
    }

    @Test
    @DisplayName("F-GEN-01: CV, letter and fit in parallel; employers kept; prompt versions recorded; RAG evidence sent")
    void generates() {
        JobApplication j = generation.generate(new Command(PromptFixture.POSTING, "https://example.com/job"));
        assertEquals("Acme", j.company());
        assertEquals("Lead Java Developer", j.cv().title());
        assertEquals("Example Consulting AB", j.cv().experience().get(0).company(), "employer comes from the master, never from the model");
        assertEquals(74, j.fit().score());
        assertEquals("cv.tailor@1", j.promptVersions().get("cv"));
        assertEquals(3, model.requests.size(), "English posting: no translation call");
        assertTrue(model.firstTurns().stream().filter(p -> p.contains("tailor a candidate")).findFirst().orElseThrow()
                .contains("Screening Gateway API"), "project evidence retrieved into the CV prompt");
        assertEquals(1, apps.saves);
        assertEquals(3, traces.all.size());
    }

    @Test
    @DisplayName("F-LANG-01: a Swedish posting is translated in the same fan-out and scored in English")
    void translatesForeignPostings() {
        JobApplication j = generation.generate(new Command("Vi söker en Senior Javautvecklare till vårt team i Stockholm. Du kommer att arbeta med Java och Spring Boot i en molnbaserad miljö.", ""));
        assertEquals("Swedish", j.postingLanguage());
        assertEquals("We are looking for a Java developer.", j.postingForScoring());
        assertEquals(4, model.requests.size());
    }

    @Test
    @DisplayName("fit failure is tolerated; letter failure aborts and saves nothing")
    void failures() {
        model.failWhen("Assess honestly");
        assertNull(generation.generate(new Command(PromptFixture.POSTING, "")).fit());
        model.failWhen("Write a cover letter");
        int saves = apps.saves;
        assertEquals(AiErrorCode.RATE_LIMITED, assertThrows(AiException.class, () -> generation.generate(new Command(PromptFixture.POSTING, ""))).code());
        assertEquals(saves, apps.saves);
    }

    @Test
    @DisplayName("F-ATS-03: automatic improvement logs before → after and can be undone")
    void improveAndUndo() {
        JobApplication j = generation.generate(new Command(PromptFixture.POSTING, ""));
        var entry = improve.improveAutomatically(j.id(), DocumentKind.CV);
        assertEquals("Improve score automatically", entry.label());
        assertEquals(1, appService.get(j.id()).scoreLog().size());
        assertTrue(model.firstTurns().get(model.firstTurns().size() - 1).contains("Raise the ATS score for this posting"));
        appService.undo(j.id(), DocumentKind.CV);
    }

    @Test
    @DisplayName("F-CHAT-02: history chat retrieves past applications and answers")
    void historyChat() {
        generation.generate(new Command(PromptFixture.POSTING, ""));
        var reply = chat.askHistory("When did I apply to Acme in Oslo?");
        assertTrue(reply.content().contains("Acme"));
        assertTrue(reply.sources().contains("Lead Java Developer at Acme — job posting"), "answers cite their evidence: " + reply.sources());
        String ctx = model.firstTurns().get(model.firstTurns().size() - 1);
        assertTrue(ctx.contains("Lead Java Developer at Acme — job posting"), "application history retrieved");
        assertEquals(2, chat.history().size());
    }
}
