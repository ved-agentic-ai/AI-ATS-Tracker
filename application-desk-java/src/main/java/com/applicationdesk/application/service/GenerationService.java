package com.applicationdesk.application.service;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.ai.AiGateway;
import com.applicationdesk.application.port.in.GenerateApplicationUseCase;
import com.applicationdesk.application.port.out.CandidateProfileRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.IdGenerator;
import com.applicationdesk.application.port.out.JobApplicationRepository;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptIds;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.domain.cv.CvMerger;
import com.applicationdesk.domain.cv.LetterFactory;
import com.applicationdesk.domain.fit.FitNormalizer;
import com.applicationdesk.domain.lang.LanguageDetector;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

/**
 * F-GEN-01: generate an application from a posting.
 *
 * <h2>Flow (fan-out / fan-in)</h2>
 * <pre>
 *            ┌─► cv.tailor ──────────► CvMerger (keeps employers, dates)  ─┐
 *  posting ──┼─► letter.write ───────► LetterFactory (company, role, …)   ─┼─► JobApplication ─► repository
 *            ├─► fit.assess ─────────► FitNormalizer      (optional)      ─┤
 *            └─► posting.translate ──► English for ATS    (non-English)   ─┘
 * </pre>
 * The four model calls are independent, so they run in parallel on virtual threads: total time is the slowest call,
 * not the sum. CV and letter are required (failure aborts, nothing is saved); fit and translation are best effort
 * (failure leaves them empty, the user can re-run the fit check later), exactly like the browser app.
 */
public class GenerationService implements GenerateApplicationUseCase {

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final AiGateway ai;
    private final PromptFactory prompts;
    private final CandidateProfileRepository profiles;
    private final JobApplicationRepository applications;
    private final KnowledgeBaseService knowledge;
    private final CvMerger merger;
    private final LetterFactory letters;
    private final FitNormalizer fits;
    private final LanguageDetector language;
    private final JsonAnswers answers;
    private final CurrentUser user;
    private final IdGenerator ids;
    private final Clock clock;
    private final ZoneId zone;
    private final Executor executor;

    public GenerationService(AiGateway ai, PromptFactory prompts, CandidateProfileRepository profiles, JobApplicationRepository applications,
                             KnowledgeBaseService knowledge, CvMerger merger, LetterFactory letters, FitNormalizer fits,
                             LanguageDetector language, com.fasterxml.jackson.databind.ObjectMapper mapper, CurrentUser user,
                             IdGenerator ids, Clock clock, ZoneId zone, Executor executor) {
        this.ai = ai;
        this.prompts = prompts;
        this.profiles = profiles;
        this.applications = applications;
        this.knowledge = knowledge;
        this.merger = merger;
        this.letters = letters;
        this.fits = fits;
        this.language = language;
        this.answers = new JsonAnswers(mapper);
        this.user = user;
        this.ids = ids;
        this.clock = clock;
        this.zone = zone;
        this.executor = executor;
    }

    @Override
    public JobApplication generate(Command cmd) {
        CandidateProfile profile = profiles.find(user.id()).orElseThrow(() ->
                new IllegalStateException("Add your master CV first (Master CV and letter)."));
        String posting = cmd.posting();
        List<Chunk> evidence = knowledge.projectEvidence();
        boolean foreign = !language.looksEnglish(posting);

        // Build all prompts first (cheap, deterministic), then fan out the model calls.
        String cvPrompt = prompts.cvTailor(profile.cv(), posting, "", evidence);
        String letterPrompt = prompts.letterWrite(profile.cv(), profile.notes(), profile.styleExample(), profile.letter(), posting, "", evidence);
        String fitPrompt = prompts.fitAssess(profile.cv(), profile.notes(), posting, evidence);

        CompletableFuture<JsonNode> cv = async(() -> ai.json(PromptIds.CV_TAILOR, cvPrompt));
        CompletableFuture<JsonNode> letter = async(() -> ai.json(PromptIds.LETTER_WRITE, letterPrompt));
        CompletableFuture<FitAssessment> fit = async(() -> fits.normalize(answers.toMap(ai.json(PromptIds.FIT_ASSESS, fitPrompt))))
                .exceptionally(e -> null); // best effort
        CompletableFuture<JsonNode> translation = foreign
                ? async(() -> ai.json(PromptIds.POSTING_TRANSLATE, prompts.translate(posting))).exceptionally(e -> null)
                : CompletableFuture.completedFuture(null);

        try {
            CompletableFuture.allOf(cv, letter, fit, translation).join();
        } catch (CompletionException e) {
            cv.cancel(true);
            letter.cancel(true);
            throw unwrap(e);
        }
        JsonNode rl = letter.join();
        if (rl == null || !rl.path("paragraphs").isArray()) {
            throw new AiException(AiErrorCode.INVALID_JSON, "The cover letter answer had no paragraphs");
        }
        Map<String, Object> letterAnswer = answers.toMap(rl);
        Instant now = clock.instant();
        JsonNode rt = translation.join();
        String lang = rt == null ? "English" : rt.path("language").asText("English");
        String english = rt != null && !"english".equalsIgnoreCase(lang) ? rt.path("english").asText("") : "";

        JobApplication job = JobApplication.builder()
                .id(ids.newId("job"))
                .ownerId(user.id())
                .createdAt(now)
                .company(str(letterAnswer.get("company")))
                .role(str(letterAnswer.get("role")))
                .location(str(letterAnswer.get("location")))
                .hiringManager(str(letterAnswer.get("hiringManager")))
                .url(cmd.url())
                .posting(posting)
                .postingLanguage(lang)
                .postingEnglish(english)
                .cv(merger.merge(profile.cv(), answers.tailoring(cv.join())))
                .letter(letters.fromAnswer(letterAnswer, LONG_DATE.format(now.atZone(zone))))
                .fit(fit.join())
                .build();
        job.recordPromptVersion("cv", prompts.ref(PromptIds.CV_TAILOR));
        job.recordPromptVersion("letter", prompts.ref(PromptIds.LETTER_WRITE));
        job.recordPromptVersion("fit", prompts.ref(PromptIds.FIT_ASSESS));
        job.recordPromptVersion("translate", rt == null ? "" : prompts.ref(PromptIds.POSTING_TRANSLATE));
        return applications.save(job);
    }

    private <T> CompletableFuture<T> async(java.util.function.Supplier<T> s) {
        return CompletableFuture.supplyAsync(s, executor);
    }

    private static RuntimeException unwrap(CompletionException e) {
        return e.getCause() instanceof RuntimeException r ? r : new AiException(AiErrorCode.PROVIDER_ERROR, e.getMessage(), e);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
