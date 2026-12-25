package com.applicationdesk.application.export;

import static com.applicationdesk.application.export.DocBlock.Type.*;

import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** CV and letter → blocks, port of {@code cvBlocks} / {@code letterBlocks} (same sections, labels and order). */
public final class DocumentBlocks {
    private DocumentBlocks() {
    }

    public static List<DocBlock> cv(Cv cv) {
        List<DocBlock> b = new ArrayList<>();
        b.add(DocBlock.of(NAME, cv.name()));
        if (!cv.title().isEmpty()) {
            b.add(DocBlock.of(SUB, cv.title()));
        }
        String contacts = cv.contacts().stream().filter(c -> !c.value().isEmpty()).map(c -> (c.label().isEmpty() ? "" : c.label() + ": ") + c.value())
                .collect(Collectors.joining("  |  "));
        if (!contacts.isEmpty()) {
            b.add(DocBlock.of(CONTACT, contacts));
        }
        if (!cv.summary().isBlank()) {
            b.add(DocBlock.of(H, "Summary"));
            b.add(DocBlock.of(P, cv.summary()));
        }
        var ex = cv.experience().stream().filter(e -> !e.role().isEmpty() || !e.company().isEmpty()).toList();
        if (!ex.isEmpty()) {
            b.add(DocBlock.of(H, "Work experience"));
            ex.forEach(e -> {
                b.add(new DocBlock(H3, join(", ", e.role(), e.company()), join(", ", e.dates(), e.location())));
                if (!e.blurb().isEmpty()) {
                    b.add(DocBlock.of(META, e.blurb()));
                }
                e.bullets().stream().filter(x -> !x.isBlank()).forEach(x -> b.add(DocBlock.of(LI, x)));
            });
        }
        var lp = cv.liveProjects();
        if (lp != null && (!lp.links().isEmpty() || !lp.intro().isEmpty())) {
            b.add(DocBlock.of(H, lp.title().isEmpty() ? "Live projects" : lp.title()));
            if (!lp.intro().isEmpty()) {
                b.add(DocBlock.of(P, lp.intro()));
            }
            if (!lp.tech().isEmpty()) {
                b.add(DocBlock.of(META, lp.tech()));
            }
            lp.links().forEach(u -> b.add(DocBlock.of(LI, u)));
        }
        var pr = cv.projects().stream().filter(p -> !p.name().isEmpty()).toList();
        if (!pr.isEmpty()) {
            b.add(DocBlock.of(H, "Selected projects"));
            pr.forEach(p -> {
                b.add(DocBlock.of(H3, p.name()));
                if (!p.client().isEmpty()) {
                    b.add(DocBlock.of(META, p.client()));
                }
                if (!p.tech().isEmpty()) {
                    b.add(DocBlock.of(META, "Technologies: " + p.tech()));
                }
                p.bullets().stream().filter(x -> !x.isBlank()).forEach(x -> b.add(DocBlock.of(LI, x)));
            });
        }
        var sk = cv.skills().stream().filter(s -> !s.category().isEmpty() || !s.items().isEmpty()).toList();
        if (!sk.isEmpty()) {
            b.add(DocBlock.of(H, "Technical skills"));
            sk.forEach(s -> b.add(DocBlock.of(P, (s.category().isEmpty() ? "" : "**" + s.category() + ":** ") + s.items())));
        }
        var ce = cv.certifications().stream().filter(c -> !c.name().isEmpty()).toList();
        if (!ce.isEmpty()) {
            b.add(DocBlock.of(H, "Certifications"));
            ce.forEach(c -> {
                String extra = join(", ", c.issuer(), c.date());
                b.add(DocBlock.of(LI, c.name() + (extra.isEmpty() ? "" : " — " + extra)));
            });
        }
        var ed = cv.education().stream().filter(e -> !e.degree().isEmpty() || !e.school().isEmpty()).toList();
        if (!ed.isEmpty()) {
            b.add(DocBlock.of(H, "Education"));
            ed.forEach(e -> b.add(DocBlock.of(P, "**" + e.degree() + "**" + (e.school().isEmpty() ? "" : ", " + e.school()))));
        }
        var la = cv.languages().stream().filter(l -> !l.name().isEmpty()).toList();
        if (!la.isEmpty()) {
            b.add(DocBlock.of(H, "Languages"));
            b.add(DocBlock.of(P, la.stream().map(l -> l.name() + (l.level().isEmpty() ? "" : " (" + l.level() + ")")).collect(Collectors.joining(", "))));
        }
        return b;
    }

    public static List<DocBlock> letter(Cv cv, CoverLetter l) {
        List<DocBlock> b = new ArrayList<>();
        b.add(DocBlock.of(NAME, cv.name()));
        if (!cv.title().isEmpty()) {
            b.add(DocBlock.of(SUB, cv.title()));
        }
        String contacts = cv.contacts().stream().filter(c -> !c.value().isEmpty()).map(c -> c.value()).collect(Collectors.joining("  |  "));
        if (!contacts.isEmpty()) {
            b.add(DocBlock.of(CONTACT, contacts));
        }
        b.add(DocBlock.of(GAP, ""));
        if (!l.date().isEmpty()) {
            b.add(DocBlock.of(P, l.date()));
        }
        if (!l.toLabel().isEmpty()) {
            b.add(DocBlock.of(P, "**" + l.toLabel() + "**"));
        }
        if (!l.toLine().isEmpty()) {
            b.add(DocBlock.of(P, l.toLine()));
        }
        if (!l.re().isEmpty()) {
            b.add(DocBlock.of(GAP, ""));
            b.add(DocBlock.of(P, "**" + l.re() + "**"));
        }
        b.add(DocBlock.of(GAP, ""));
        if (!l.salutation().isEmpty()) {
            b.add(DocBlock.of(P, l.salutation()));
        }
        l.paragraphs().stream().filter(p -> !p.isBlank()).forEach(p -> b.add(DocBlock.of(P, p)));
        b.add(DocBlock.of(P, l.closing()));
        b.add(DocBlock.of(GAP, ""));
        b.add(DocBlock.of(P, cv.name()));
        return b;
    }

    private static String join(String sep, String... parts) {
        return Stream.of(parts).filter(s -> s != null && !s.isEmpty()).collect(Collectors.joining(sep));
    }
}
