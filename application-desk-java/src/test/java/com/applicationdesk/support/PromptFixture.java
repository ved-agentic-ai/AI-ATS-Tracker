package com.applicationdesk.support;

import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.Contact;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.Experience;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.LanguageSkill;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.model.ProjectEntry;
import com.applicationdesk.domain.model.ProjectNote;
import com.applicationdesk.domain.model.SkillGroup;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The exact fixture of {@code ApplicationDesk/tests/unit/prompt-harness.mjs}, rebuilt in Java, so prompts rendered
 * here can be compared byte for byte with {@code golden/js/prompts.v1.json} recorded from the browser app.
 */
public final class PromptFixture {
    private PromptFixture() {
    }

    public static final Instant NOW = Instant.parse("2026-01-15T09:00:00Z");
    public static final String POSTING = "Acme is hiring a Lead Java Developer in Oslo. Java, Spring Boot, Kafka, AWS, SQL. Lead a small team. Mainframe integration is a plus.";

    public static Cv cv() {
        return new Cv("Alex Example", "Senior Java Developer", List.of(new Contact("Email", "alex@example.com")),
                "Backend engineer with **Java 21**, **Spring Boot**, **Kafka** and **AWS**.",
                List.of(new Experience("Senior Java Developer", "Example Consulting AB", "2018 – Present", "Stockholm", "IT services",
                        List.of("**Data Streaming:** Tuned **Apache Kafka** consumers, **40%** faster.", "**APIs:** Built Spring Boot REST services."))),
                null, List.of(new ProjectEntry("Payments pipeline", "", "", List.of("Kafka delta pipeline, **35,000** events a day."))),
                List.of(new SkillGroup("Programming", "Java, SQL"), new SkillGroup("Cloud", "AWS")),
                List.of(), List.of(), List.of(new LanguageSkill("English", "Fluent")));
    }

    public static CandidateProfile profile() {
        return new CandidateProfile(InMemoryStores.USER.id(), cv(), CoverLetter.empty(),
                "Based in Stockholm. Notice period three months.", "**GenAI in practice.** I use AI daily.");
    }

    public static ProjectNote project() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", "Screening Gateway API");
        data.put("oneLiner", "Spring Boot facade with a 3-second mainframe budget.");
        data.put("keywords", List.of("Java", "Kafka", "mainframe"));
        data.put("toConfirm", List.of("start month"));
        return new ProjectNote("pf-gw", InMemoryStores.USER.id(), "Screening Gateway API", "", data, true, 0, NOW);
    }

    public static JobApplication job() {
        return JobApplication.builder().id("job-1").ownerId(InMemoryStores.USER.id()).company("Acme").role("Lead Java Developer")
                .location("Oslo").status(ApplicationStatus.APPLIED).createdAt(NOW).posting(POSTING).cv(cv())
                .letter(new CoverLetter("15 January 2026", "Hiring Team", "Acme", "Re: Application for Lead Java Developer", "Dear Hiring Team,",
                        List.of("I build Java services.", "**Streaming.** Kafka at **35,000** events a day."), "Sincerely,"))
                .fit(new FitAssessment(FitAssessment.Verdict.GOOD, 72, "Good Java match.", List.of(),
                        List.of(new FitAssessment.FitPoint("Java", "")),
                        List.of(new FitAssessment.Gap("People management", "medium", "Mentoring", "I mentor two juniors."),
                                new FitAssessment.Gap("Norwegian", "low", "", "")), List.of(), List.of()))
                .messages(List.of(new Message(Message.Party.THEM, "Robin", NOW, "Is relocation to Oslo possible?"),
                        new Message(Message.Party.ME, "", NOW.plusMillis(1000), "Yes, I am open to relocating.")))
                .chat(List.of(new ChatTurn(ChatTurn.Role.USER, "What will they ask?", NOW), new ChatTurn(ChatTurn.Role.ASSISTANT, "Kafka design.", NOW)))
                .build();
    }
}
