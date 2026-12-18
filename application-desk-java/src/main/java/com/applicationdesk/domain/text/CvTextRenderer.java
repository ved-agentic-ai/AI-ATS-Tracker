package com.applicationdesk.domain.text;

import com.applicationdesk.domain.model.Contact;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Flattens a CV or letter to plain text. The output is what ATS scoring reads and what prompts show the model,
 * so it must stay identical to the browser app's {@code DESK.cvToText} / {@code letterText}; the parity tests
 * compare both implementations on the same fixture.
 */
public final class CvTextRenderer {
    private CvTextRenderer() {
    }

    public static String cvToText(Cv cv) {
        if (cv == null) {
            return "";
        }
        StringBuilder t = new StringBuilder();
        List<String> head = new ArrayList<>(List.of(cv.name(), cv.title()));
        cv.contacts().stream().map(Contact::value).forEach(head::add);
        t.append(String.join(" ", head)).append('\n').append(Markdown.strip(cv.summary())).append('\n');
        cv.experience().forEach(e -> t.append(String.join(" ", e.role(), e.company(), e.location(), e.blurb())).append('\n')
                .append(e.bullets().stream().map(Markdown::strip).collect(Collectors.joining("\n"))).append('\n'));
        if (cv.liveProjects() != null) {
            t.append(cv.liveProjects().intro()).append(' ').append(cv.liveProjects().tech()).append('\n');
        }
        cv.projects().forEach(p -> t.append(p.name()).append(' ').append(p.tech()).append('\n')
                .append(p.bullets().stream().map(Markdown::strip).collect(Collectors.joining("\n"))).append('\n'));
        cv.skills().forEach(s -> t.append(s.category()).append(": ").append(s.items()).append('\n'));
        cv.certifications().forEach(c -> t.append(c.name()).append('\n'));
        cv.education().forEach(e -> t.append(e.degree()).append(' ').append(e.school()).append('\n'));
        cv.languages().forEach(l -> t.append(l.name()).append(" (").append(l.level()).append(")\n"));
        return t.toString();
    }

    /** Text of a letter used for its ATS score: subject line, salutation and paragraphs. */
    public static String letterToText(CoverLetter l) {
        if (l == null) {
            return "";
        }
        List<String> parts = new ArrayList<>(List.of(l.re(), l.salutation()));
        parts.addAll(l.paragraphs());
        return parts.stream().map(Markdown::strip).collect(Collectors.joining("\n"));
    }
}
