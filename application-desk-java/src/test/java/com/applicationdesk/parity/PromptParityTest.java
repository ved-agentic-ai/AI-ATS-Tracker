package com.applicationdesk.parity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.applicationdesk.application.port.out.LanguageModel;
import com.applicationdesk.application.prompt.PromptFactory;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.rag.ApplicationChunker;
import com.applicationdesk.application.rag.Bm25Retriever;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.application.rag.ProjectChunker;
import com.applicationdesk.domain.ats.AtsEngine;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.text.CvTextRenderer;
import com.applicationdesk.support.PromptFixture;
import com.applicationdesk.support.TestResources;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The strongest guarantee that the Java service behaves like the browser app: for the same inputs, every prompt it
 * sends is <b>byte-identical</b> to the prompt the browser app sends (recorded in
 * {@code ApplicationDesk/tests/unit/golden/prompts.v1.json}). This covers template rendering, value preparation,
 * truncation, CV text, ATS keywords (improve prompt) and BM25 evidence (every RAG prompt) in one go.
 */
class PromptParityTest {

    private final PromptRegistry registry = TestResources.prompts();
    private final KnowledgeBase kb = new KnowledgeBase(registry, new Bm25Retriever());
    private final PromptFactory factory = new PromptFactory(registry, kb, TestResources.MAPPER, ZoneOffset.UTC);
    private final JsonNode golden = TestResources.json(TestResources.text("golden/js/prompts.v1.json"));
    private final CandidateProfile profile = PromptFixture.profile();
    private final JobApplication job = PromptFixture.job();
    private final List<Chunk> evidence = new ProjectChunker().chunk(PromptFixture.project());

    private void same(String id, String actual) {
        assertEquals(golden.get(id).asText(), actual, "prompt " + id + " differs from the browser app");
    }

    @Test
    @DisplayName("cv.tailor (with and without an extra instruction)")
    void cvTailor() {
        same("cv.tailor", factory.cvTailor(profile.cv(), PromptFixture.POSTING, "", evidence));
        same("cv.tailor+extra", factory.cvTailor(job.cv(), PromptFixture.POSTING, "Emphasise Kafka", evidence));
    }

    @Test
    @DisplayName("letter.write and letter revision")
    void letters() {
        same("letter.write", factory.letterWrite(profile.cv(), profile.notes(), profile.styleExample(), profile.letter(), PromptFixture.POSTING, "", evidence));
        same("letter.revise", factory.letterRevise(job, profile, "shorter", evidence));
    }

    @Test
    @DisplayName("fit.assess and fit.gap-answer")
    void fit() {
        same("fit.assess", factory.fitAssess(job.cv(), profile.notes(), PromptFixture.POSTING, evidence));
        same("fit.gap-answer", factory.gapAnswer(job, 0, evidence));
    }

    @Test
    @DisplayName("reply.draft: first reply and refined draft")
    void replies() {
        same("reply.draft", factory.replyDraft(job, profile.notes(), "", "", evidence));
        same("reply.refine", factory.replyDraft(job, profile.notes(), "Ask about salary", "Hi Robin, yes.", evidence));
    }

    @Test
    @DisplayName("posting.translate and cv.import")
    void translateAndImport() {
        same("posting.translate", factory.translate("Vi söker en utvecklare."));
        String shape;
        try {
            var f = com.applicationdesk.application.service.ProfileService.class.getDeclaredField("CV_SHAPE");
            f.setAccessible(true);
            shape = (String) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        same("cv.import", factory.cvImport(shape, "Alex Example\nSenior Java Developer\nExperience: Example Consulting"));
    }

    @Test
    @DisplayName("improve.suggest for CV and letter (uses ATS missing keywords)")
    void improve() {
        AtsEngine ats = new AtsEngine();
        var cvMissing = ats.analyze(CvTextRenderer.cvToText(job.cv()), job.postingForScoring()).orElseThrow().allMissing();
        same("improve.suggest.cv", factory.improveSuggest(job, DocumentKind.CV, cvMissing, evidence));
        var letterMissing = ats.analyze(CvTextRenderer.letterToText(job.letter()), job.postingForScoring()).orElseThrow().allMissing();
        same("improve.suggest.letter", factory.improveSuggest(job, DocumentKind.LETTER, letterMissing, evidence));
    }

    @Test
    @DisplayName("chat.application turns")
    void chatApplication() throws Exception {
        // The JS harness captures this prompt after its "Suggest an answer" step stored the fake answer "ok" on gap 0.
        job.answerGap(0, "ok", PromptFixture.NOW);
        String ctx = factory.chatApplicationContext(job, profile.notes(), "How should I prepare?", evidence);
        assertEquals(TestResources.json(golden.get("chat.application").asText()), turnsJson(PromptFactory.chatTurns(ctx, job.chat())));
    }

    @Test
    @DisplayName("chat.history turns (RAG over projects and application history)")
    void chatHistory() throws Exception {
        job.answerGap(0, "ok", PromptFixture.NOW); // same harness state as above
        List<Chunk> corpus = new ArrayList<>(evidence);
        corpus.addAll(new ApplicationChunker(ZoneOffset.UTC).chunk(job));
        List<ChatTurn> previous = List.of(new ChatTurn(ChatTurn.Role.USER, "Earlier question about Kafka", PromptFixture.NOW));
        var hits = new Bm25Retriever().retrieve("Which companies asked about relocation? Earlier question about Kafka", corpus, 14, 16_000);
        String ctx = factory.chatHistoryContext(PromptFixture.NOW, List.of(job), hits);
        assertEquals(TestResources.json(golden.get("chat.history").asText()), turnsJson(PromptFactory.chatTurns(ctx, previous)));
    }

    private static JsonNode turnsJson(List<LanguageModel.Turn> turns) throws Exception {
        return TestResources.MAPPER.valueToTree(turns);
    }
}
