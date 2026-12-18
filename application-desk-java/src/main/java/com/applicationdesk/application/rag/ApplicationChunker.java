package com.applicationdesk.application.rag;

import com.applicationdesk.domain.model.ChatTurn;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.Message;
import com.applicationdesk.domain.text.Markdown;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Turns one application into searchable history (port of {@code jobChunks}): the posting, status and notes, the
 * fit check with the candidate's gap answers, the cover letter, every recruiter message, and each question/answer
 * pair of the chat. Used by "Ask your history" (F-CHAT-02), so it can answer "what did I tell Robin about relocation?".
 */
public final class ApplicationChunker {

    static final int POSTING_CHARS = 2500;
    // Same format as JavaScript's Date.toDateString(), e.g. "Thu Jan 15 2026".
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);
    private final ZoneId zone;

    public ApplicationChunker(ZoneId zone) {
        this.zone = zone;
    }

    public List<Chunk> chunk(JobApplication j) {
        String head = (j.role().isEmpty() ? "Role" : j.role()) + " at " + (j.company().isEmpty() ? "company" : j.company());
        List<Chunk> out = new ArrayList<>();
        String posting = j.posting();
        push(out, j, head, "job posting", posting.length() > POSTING_CHARS ? posting.substring(0, POSTING_CHARS) : posting);
        push(out, j, head, "status", "Status: " + j.status().wire() + ". Created " + date(j.createdAt()) + "."
                + (j.notes().isEmpty() ? "" : " Notes: " + j.notes()));
        if (j.fit() != null) {
            var f = j.fit();
            push(out, j, head, "fit check", String.join("\n", f.summary(),
                    "Fits: " + f.fits().stream().map(x -> x.point()).collect(Collectors.joining("; ")),
                    "Gaps: " + f.gaps().stream().map(g -> g.point() + (g.answer().isEmpty() ? "" : " (my answer: " + g.answer() + ")"))
                            .collect(Collectors.joining("; "))));
        }
        push(out, j, head, "cover letter", Markdown.strip(String.join("\n\n", j.letter().paragraphs())));
        for (Message m : j.messages()) {
            push(out, j, head, (m.from() == Message.Party.ME ? "my message" : "their message") + " " + date(m.at()), m.text());
        }
        List<ChatTurn> ch = j.chat();
        for (int i = 0; i < ch.size(); i += 2) {
            String pair = ch.subList(i, Math.min(i + 2, ch.size())).stream()
                    .map(t -> (t.role() == ChatTurn.Role.USER ? "Me: " : "Claude: ") + t.content()).collect(Collectors.joining("\n"));
            push(out, j, head, "chat " + date(ch.get(i).at()), pair);
        }
        return out;
    }

    String date(Instant at) {
        return DATE.format((at == null ? Instant.EPOCH : at).atZone(zone));
    }

    private static void push(List<Chunk> out, JobApplication j, String head, String part, String text) {
        String t = text == null ? "" : text.strip();
        if (!t.isEmpty()) {
            out.add(new Chunk(Chunk.Source.APPLICATION, j.id(), head + " — " + part, t, j.createdAt()));
        }
    }
}
