package com.applicationdesk.application.prompt;

import static com.applicationdesk.application.prompt.PromptIds.*;

import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.application.rag.ChunkFormatter;
import com.applicationdesk.application.rag.KnowledgeBase;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.FitAssessment;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.text.CvTextRenderer;
import com.applicationdesk.domain.text.Markdown;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Builds every prompt the service sends: gathers the values, renders the versioned template, and appends retrieved
 * evidence where the contract says so (port of the browser app's prompt builders).
 *
 * <p>This is the only class that knows <i>which values</i> go into <i>which template</i> and <i>where RAG is used
 * with which k</i> (see {@code specs/RAG.md}, "Where RAG is used"). Keeping that in one place means a prompt change is
 * one template edit plus, at most, one method here; the services stay about the use case.
 *
 * <p>Truncation limits are part of each prompt's contract ({@code specs/AI_CONTRACTS.md} §3).
 * The output is byte-identical to the browser app for the same inputs ({@code PromptParityTest}).
 */
public final class PromptFactory {

    private static final DateTimeFormatter JS_DATE = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final PromptRegistry prompts;
    private final KnowledgeBase kb;
    private final ObjectMapper json;
    private final ZoneId zone;

    public PromptFactory(PromptRegistry prompts, KnowledgeBase kb, ObjectMapper json, ZoneId zone) {
        this.prompts = prompts;
        this.kb = kb;
        this.json = json;
        this.zone = zone;
    }

    /** Truth rules + short language rule: part of every generation prompt (NFR-TRUTH-01). */
    public String truth() {
        return prompts.body(RULES_TRUTH) + prompts.body(RULES_LANGUAGE_SHORT);
    }

    // ------------------------------------------------------------------ documents

    /** cv.tailor: the model sees a compact, index-addressed view of the CV so it can only rewrite by index. */
    public String cvTailor(Cv base, String posting, String extra, List<Chunk> evidence) {
        Map<String, Object> compact = new LinkedHashMap<>();
        compact.put("title", base.title());
        compact.put("summary", base.summary());
        compact.put("experience", IntStream.range(0, base.experience().size()).mapToObj(i -> {
            var e = base.experience().get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("i", i);
            m.put("role", e.role());
            m.put("company", e.company());
            m.put("bullets", e.bullets());
            return m;
        }).toList());
        compact.put("projects", IntStream.range(0, base.projects().size()).mapToObj(i -> {
            var p = base.projects().get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("i", i);
            m.put("name", p.name());
            m.put("bullets", p.bullets());
            return m;
        }).toList());
        compact.put("skillCategories", base.skills().stream().map(s -> s.category()).toList());
        String prompt = prompts.render(CV_TAILOR, vars("truth", truth(), "extra", nz(extra), "posting", cut(posting, 30_000),
                "master_cv", toJson(compact)));
        return kb.augment(prompt, posting + " " + nz(extra), 8, evidence);
    }

    /**
     * letter.write. {@code styleExample} is the candidate's example letter; when empty the master letter is used,
     * which carries the candidate's voice. For revisions the current letter is passed as the example.
     */
    public String letterWrite(Cv cv, String notes, String styleExample, CoverLetter fallbackLetter, String posting, String extra,
                              List<Chunk> evidence) {
        String example = !nz(styleExample).isEmpty() ? styleExample
                : Markdown.strip(String.join("\n\n", fallbackLetter == null ? List.of() : fallbackLetter.paragraphs()));
        String prompt = prompts.render(LETTER_WRITE, vars("truth", truth(), "extra", nz(extra), "notes", noneIfBlank(notes),
                "example", cut(example, 6000), "posting", cut(posting, 30_000), "cv", CvTextRenderer.cvToText(cv)));
        return kb.augment(prompt, posting + " " + nz(extra), 7, evidence);
    }

    /** Revision of an existing letter: the current letter becomes the voice example (same as the browser app). */
    public String letterRevise(JobApplication j, CandidateProfile profile, String instruction, List<Chunk> evidence) {
        return letterWrite(j.cv(), profile.notes(), String.join("\n\n", j.letter().paragraphs()), null, j.posting(),
                "Revise the current letter (shown as the example) with this change: " + instruction, evidence);
    }

    // ------------------------------------------------------------------ fit

    public String fitAssess(Cv cv, String notes, String posting, List<Chunk> evidence) {
        String prompt = prompts.render(FIT_ASSESS, vars("truth", truth(), "language_note", prompts.body(RULES_LANGUAGE_NOTE),
                "notes", noneIfBlank(notes), "posting", cut(posting, 25_000), "cv", CvTextRenderer.cvToText(cv)));
        return kb.augment(prompt, posting, 8, evidence);
    }

    public String gapAnswer(JobApplication j, int gapIndex, List<Chunk> evidence) {
        FitAssessment.Gap g = j.fit().gaps().get(gapIndex);
        String prompt = prompts.render(FIT_GAP_ANSWER, vars("truth", truth(), "gap", g.point(),
                "draft", g.answer().isEmpty() ? "(none)" : g.answer(), "posting", cut(j.posting(), 12_000), "cv", CvTextRenderer.cvToText(j.cv())));
        return kb.augment(prompt, g.point() + " " + cut(j.posting(), 400), 6, evidence);
    }

    // ------------------------------------------------------------------ replies, translation, improvement, import

    public String replyDraft(JobApplication j, String notes, String instruction, String draft, List<Chunk> evidence) {
        String thread = j.messages().stream()
                .map(m -> (m.from() == Message.Party.ME ? "ME" : "THEM") + " (" + jsDate(m.at()) + "):\n" + m.text())
                .collect(Collectors.joining("\n\n---\n\n"));
        Message last = null;
        for (Message m : j.messages()) {
            if (m.from() != Message.Party.ME) {
                last = m;
            }
        }
        String gapAnswers = j.fit() == null ? "" : j.fit().gaps().stream().filter(g -> !g.answer().isEmpty())
                .map(g -> g.point() + " → " + g.answer()).collect(Collectors.joining(" | "));
        String prompt = prompts.render(REPLY_DRAFT, vars("truth", truth(), "draft", nz(draft), "instruction", nz(instruction),
                "notes", noneIfBlank(notes), "gap_answers", gapAnswers.isEmpty() ? "(none)" : gapAnswers,
                "role", j.role(), "company", j.company(), "status", j.status().wire(),
                "thread", thread.isEmpty() ? "(no messages yet; write a first message)" : thread,
                "posting", cut(j.posting(), 12_000), "cv", CvTextRenderer.cvToText(j.cv())));
        return kb.augment(prompt, (last == null ? "" : last.text()) + " " + nz(instruction) + " " + cut(j.posting(), 300), 6, evidence);
    }

    public String translate(String posting) {
        return prompts.render(POSTING_TRANSLATE, vars("posting", cut(posting, 30_000)));
    }

    public String improveSuggest(JobApplication j, DocumentKind kind, List<String> missing, List<Chunk> evidence) {
        boolean letter = kind == DocumentKind.LETTER;
        String doc = letter ? CvTextRenderer.letterToText(j.letter()) : CvTextRenderer.cvToText(j.cv());
        String prompt = prompts.render(IMPROVE_SUGGEST, vars("kind_name", kind.displayName(), "truth", truth(), "is_letter", letter,
                "missing", missing.isEmpty() ? "none" : String.join(", ", missing), "posting", cut(j.posting(), 20_000),
                "doc_label", letter ? "Cover letter" : "CV", "doc", doc, "cv", letter ? CvTextRenderer.cvToText(j.cv()) : ""));
        return kb.augment(prompt, j.posting() + " " + String.join(" ", missing), 10, evidence);
    }

    public String cvImport(String shapeJson, String cvText) {
        return prompts.render(CV_IMPORT, vars("shape", shapeJson, "text", cut(cvText, 60_000)));
    }

    // ------------------------------------------------------------------ chats

    /** First turn of the per-application chat (F-CHAT-01). */
    public String chatApplicationContext(JobApplication j, String notes, String question, List<Chunk> evidence) {
        FitAssessment f = j.fit();
        String prompt = prompts.render(CHAT_APPLICATION, vars("truth", truth(), "notes", noneIfBlank(notes),
                "role", j.role(), "company", j.company(), "location", j.location(), "status", j.status().wire(),
                "posting", cut(j.posting(), 15_000), "cv", CvTextRenderer.cvToText(j.cv()),
                "letter", Markdown.strip(String.join("\n\n", j.letter().paragraphs())),
                "has_fit", f != null, "fit_summary", f == null ? "" : f.summary(),
                "fit_gaps", f == null ? "" : f.gaps().stream().map(g -> g.point() + (g.answer().isEmpty() ? "" : " (my answer: " + g.answer() + ")"))
                        .collect(Collectors.joining("; ")),
                "replies", j.messages().isEmpty() ? "" : j.messages().stream()
                        .map(m -> (m.from() == Message.Party.ME ? "ME: " : "THEM: ") + m.text()).collect(Collectors.joining("\n---\n"))));
        return kb.augment(prompt, question, 6, evidence);
    }

    /** First turn of "Ask your history" (F-CHAT-02): an index of all applications plus the retrieved records. */
    public String chatHistoryContext(Instant today, List<JobApplication> all, List<Chunk> hits) {
        String index = all.stream().sorted((a, b) -> b.createdAt().compareTo(a.createdAt()))
                .map(j -> "- " + j.createdAt().toString().substring(0, 10) + ": " + or(j.role(), "?") + " at " + or(j.company(), "?")
                        + " (" + j.location() + ") — status " + j.status().wire() + ", " + j.messages().size() + " messages, fit "
                        + (j.fit() == null ? "not checked" : j.fit().verdict().wire() + " " + j.fit().score()))
                .collect(Collectors.joining("\n"));
        String records = ChunkFormatter.format(hits);
        return prompts.render(CHAT_HISTORY, vars("today", LONG_DATE.format(today.atZone(zone)), "index", index.isEmpty() ? "(none)" : index,
                "records", records.isEmpty() ? "(nothing matched)" : records));
    }

    /** Chat turns: context, a short acknowledgement, then the last 24 messages (bounded prompt size). */
    public static List<com.applicationdesk.application.port.out.LanguageModel.Turn> chatTurns(String context, List<ChatTurn> history) {
        List<com.applicationdesk.application.port.out.LanguageModel.Turn> out = new ArrayList<>();
        out.add(com.applicationdesk.application.port.out.LanguageModel.Turn.user(context));
        out.add(com.applicationdesk.application.port.out.LanguageModel.Turn.assistant("Understood. Ask me anything."));
        history.subList(Math.max(0, history.size() - 24), history.size()).forEach(t ->
                out.add(new com.applicationdesk.application.port.out.LanguageModel.Turn(t.role() == ChatTurn.Role.USER ? "user" : "assistant", t.content())));
        return out;
    }

    public String ref(String promptId) {
        return prompts.ref(promptId);
    }

    // ------------------------------------------------------------------ helpers

    private String jsDate(Instant at) {
        return JS_DATE.format(at.atZone(zone));
    }

    private String toJson(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise prompt value", e);
        }
    }

    private static Map<String, Object> vars(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    static String cut(String s, int max) {
        String t = nz(s);
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String noneIfBlank(String s) {
        return s == null || s.isEmpty() ? "(none)" : s;
    }

    private static String or(String s, String d) {
        return s == null || s.isEmpty() ? d : s;
    }
}
