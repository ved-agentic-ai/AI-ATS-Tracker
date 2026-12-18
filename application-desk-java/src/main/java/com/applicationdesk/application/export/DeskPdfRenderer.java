package com.applicationdesk.application.export;

import com.applicationdesk.domain.model.Certification;
import com.applicationdesk.domain.model.Contact;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.Education;
import com.applicationdesk.domain.model.Experience;
import com.applicationdesk.domain.model.LanguageSkill;
import com.applicationdesk.domain.model.ProjectEntry;
import com.applicationdesk.domain.model.SkillGroup;
import java.util.ArrayList;
import java.util.List;

/**
 * The Application Desk CV and cover-letter design (UI_SPEC §4), ported line by line from the browser renderer
 * {@code ApplicationDesk/src/export/desk-pdf.js}: same page geometry, colours, font sizes, spacing and page-break
 * rules, and the same Helvetica metrics, so a PDF from the service looks like a PDF from the browser app.
 *
 * <p>Layout vocabulary (as in the JS code): {@code y} is the top of the next line; {@link #baseline} converts a line
 * top to a text baseline; {@link #need} starts a new page when the next block would cross {@link #BOTTOM}.
 */
public final class DeskPdfRenderer {

    static final int[] NAVY = {46, 58, 79}, TEAL = {74, 155, 156}, INK = {31, 31, 31}, GRAY = {122, 122, 122}, LIGHT = {207, 220, 221};
    static final double PW = PdfDocument.WIDTH, L = 51, R = 555.3, TOP = 42, BOTTOM = 790;

    private PdfDocument doc;
    private double y;

    // ------------------------------------------------------------------ public API

    /**
     * Renders in the standard font first; if any text needed characters that font lacks and the Unicode font files are
     * available, renders again with Liberation Sans embedded (F-EXP-UNICODE, as the browser renderer does).
     */
    private byte[] twoPass(java.util.function.Supplier<byte[]> render) {
        byte[] out = render.get();
        UnicodeFonts fonts = doc.sawUnicode() ? UnicodeFonts.get() : null;
        if (fonts == null) {
            return out;
        }
        PdfDocument.UNICODE.set(fonts);
        try {
            return render.get();
        } finally {
            PdfDocument.UNICODE.remove();
        }
    }

    public byte[] renderCv(Cv cv) {
        return twoPass(() -> renderCvOnce(cv));
    }

    public byte[] renderLetter(Cv cv, CoverLetter lt) {
        return twoPass(() -> renderLetterOnce(cv, lt));
    }

    private byte[] renderCvOnce(Cv cv) {
        start(cv.name() + " CV");
        double hb = header(cv);
        y = hb + 23.1;
        if (!cv.summary().isBlank()) {
            rich(cv.summary(), L, 9.4, 13, R - L, INK);
        }
        y += 7.7;
        line(0, y, PW, NAVY, 1.3);
        y -= 1.8;

        List<Experience> exp = cv.experience().stream().filter(e -> !e.role().isEmpty() || !e.company().isEmpty()).toList();
        if (!exp.isEmpty()) {
            section("Work experience", 30);
            for (int i = 0; i < exp.size(); i++) {
                Experience e = exp.get(i);
                if (i > 0) {
                    y += 7.8;
                    if (y + 80 > BOTTOM) {
                        newPage();
                    }
                    line(L, y, R, LIGHT, 0.8);
                    doc.fillCircle((L + R) / 2, y, 1.8, TEAL);
                    y += 12.9;
                } else if (y + 80 > BOTTOM) {
                    newPage();
                }
                doc.fillRect(0, y - 0.9, 14, 27, TEAL);
                text(e.role(), L, y, 11.5, PdfFont.BOLD, NAVY);
                y += 14.8;
                if (!e.company().isEmpty()) {
                    text(e.company(), L, y, 10.5, PdfFont.REGULAR, INK);
                    y += 13.5;
                }
                if (!e.dates().isEmpty() || !e.location().isEmpty()) {
                    text(e.dates(), L, y, 8.6, PdfFont.ITALIC, TEAL);
                    if (!e.location().isEmpty()) {
                        textRight(e.location(), R, y, 8.6, PdfFont.ITALIC, TEAL);
                    }
                    y += 11.5;
                }
                if (!e.blurb().isEmpty()) {
                    plain(e.blurb(), L, 8.2, PdfFont.ITALIC, GRAY, 10.5, R - L);
                    y -= 8.2;
                    y += 13.1;
                } else {
                    y += 1.6;
                }
                bullets(e.bullets());
            }
        }

        var lp = cv.liveProjects();
        if (lp != null && (!lp.links().isEmpty() || !lp.intro().isEmpty())) {
            section(lp.title().isEmpty() ? "AI projects (live)" : lp.title(), 30);
            if (!lp.intro().isEmpty()) {
                plain(lp.intro(), L, 9.2, PdfFont.REGULAR, INK, 12.2, R - L);
                y += 3;
            }
            if (!lp.tech().isEmpty()) {
                plain(lp.tech(), L, 8.4, PdfFont.ITALIC, GRAY, 11, R - L);
                y += 5.2;
            }
            List<String> links = lp.links().stream().filter(s -> !s.isBlank()).toList();
            for (int i = 0; i < links.size(); i++) {
                String u = links.get(i);
                if (i > 0) {
                    y += 3.8;
                }
                need(12);
                text("•", 52, y - 0.6, 10, PdfFont.REGULAR, TEAL);
                text(u, 63, y, 9.2, PdfFont.REGULAR, TEAL);
                double w = PdfDocument.width(u, PdfFont.REGULAR, 9.2);
                line(63, y + 8.5, 63 + w, TEAL, 0.5);
                doc.link(63, y, w, 9.2, u.matches("^https?://.*") ? u : "https://" + u);
                y += 9.2;
            }
        }

        List<ProjectEntry> pr = cv.projects().stream().filter(p -> !p.name().isEmpty()).toList();
        if (!pr.isEmpty()) {
            section("Selected projects", 30);
            for (int i = 0; i < pr.size(); i++) {
                ProjectEntry p = pr.get(i);
                if (i > 0) {
                    y += 10.1;
                }
                if (y + 70 > BOTTOM) {
                    newPage();
                }
                doc.fillRect(0, y - 0.3, 14, 22, TEAL);
                List<String> nl = wrap(p.name(), 11, PdfFont.BOLD, R - L);
                for (int k = 0; k < nl.size(); k++) {
                    if (k > 0) {
                        y += 13;
                    }
                    text(nl.get(k), L, y, 11, PdfFont.BOLD, NAVY);
                }
                y += 13.5;
                if (!p.client().isEmpty()) {
                    text(p.client(), L, y, 8.6, PdfFont.ITALIC, TEAL);
                    y += 10.9;
                }
                if (!p.tech().isEmpty()) {
                    plain(p.tech(), L, 8.2, PdfFont.ITALIC, GRAY, 10.5, R - L);
                    y += 4.9;
                } else {
                    y += 2;
                }
                bullets(p.bullets());
            }
        }

        List<SkillGroup> sk = cv.skills().stream().filter(s -> !s.category().isEmpty() || !s.items().isEmpty()).toList();
        if (!sk.isEmpty()) {
            double tableH = sk.stream().mapToDouble(s -> Math.max(wrap(s.items(), 9, PdfFont.REGULAR, R - 183).size(), 1) * 12 + 9).sum();
            section("Technical skills", Math.min(tableH, 300));
            for (int i = 0; i < sk.size(); i++) {
                SkillGroup s = sk.get(i);
                List<String> vl = wrap(s.items(), 9, PdfFont.REGULAR, R - 183);
                List<String> ll = wrap(s.category(), 9, PdfFont.BOLD, 183 - L - 8);
                int rows = Math.max(vl.size(), ll.size());
                if (i > 0) {
                    y += 2.6;
                    need(rows * 12 + 6);
                    if (y > TOP + 1) {
                        line(L, y, R, LIGHT, 0.5);
                        y += 6.4;
                    }
                }
                for (int k = 0; k < ll.size(); k++) {
                    text(ll.get(k), L, y + k * 12, 9, PdfFont.BOLD, NAVY);
                }
                for (int k = 0; k < vl.size(); k++) {
                    text(vl.get(k), 183, y + k * 12, 9, PdfFont.REGULAR, INK);
                }
                y += (rows - 1) * 12 + 9;
            }
        }

        List<Certification> ce = cv.certifications().stream().filter(c -> !c.name().isEmpty()).toList();
        if (!ce.isEmpty()) {
            section("Certifications", 30);
            double colW = 240;
            double[] xs = {L, 303};
            for (int i = 0; i < ce.size(); i += 2) {
                List<Certification> pair = ce.subList(i, Math.min(i + 2, ce.size()));
                List<List<String>> lines = pair.stream().map(c -> wrap(c.name(), 9.3, PdfFont.REGULAR, colW)).toList();
                int nameRows = lines.stream().mapToInt(List::size).max().orElse(1);
                if (i > 0) {
                    y += 8.7;
                }
                need(nameRows * 12 + 20);
                for (int k = 0; k < pair.size(); k++) {
                    Certification c = pair.get(k);
                    double x = xs[k];
                    for (int j = 0; j < lines.get(k).size(); j++) {
                        text(lines.get(k).get(j), x, y + j * 12, 9.3, PdfFont.REGULAR, INK);
                    }
                    double iy = y + (lines.get(k).size() - 1) * 12 + 12.1;
                    double cx = x;
                    if (!c.issuer().isEmpty()) {
                        text(c.issuer(), cx, iy, 8.2, PdfFont.ITALIC, GRAY);
                        cx += PdfDocument.width(c.issuer(), PdfFont.ITALIC, 8.2);
                    }
                    if (!c.date().isEmpty()) {
                        if (!c.issuer().isEmpty()) {
                            String sep = "  \u00B7  ";
                            text(sep, cx, iy, 8.2, PdfFont.ITALIC, TEAL);
                            cx += PdfDocument.width(sep, PdfFont.ITALIC, 8.2);
                        }
                        text(c.date(), cx, iy, 8.2, PdfFont.ITALIC, TEAL);
                    }
                }
                y += (nameRows - 1) * 12 + 12.1 + 8.2;
            }
        }

        List<Education> ed = cv.education().stream().filter(e -> !e.degree().isEmpty() || !e.school().isEmpty()).toList();
        if (!ed.isEmpty()) {
            section("Education", 30);
            for (int i = 0; i < ed.size(); i++) {
                Education e = ed.get(i);
                if (i > 0) {
                    y += 8;
                }
                need(26);
                plain(e.degree(), L, 10, PdfFont.REGULAR, INK, 12.5, R - L);
                if (!e.school().isEmpty()) {
                    y += 4.2;
                    plain(e.school(), L, 8.4, PdfFont.ITALIC, GRAY, 11, R - L);
                }
            }
        }

        List<LanguageSkill> la = cv.languages().stream().filter(l -> !l.name().isEmpty()).toList();
        if (!la.isEmpty()) {
            section("Languages", 30);
            double[] xs = {L, 219, 387};
            for (int i = 0; i < la.size(); i += 3) {
                if (i > 0) {
                    y += 10;
                }
                need(26);
                List<LanguageSkill> row = la.subList(i, Math.min(i + 3, la.size()));
                for (int k = 0; k < row.size(); k++) {
                    text(row.get(k).name(), xs[k], y, 9.8, PdfFont.REGULAR, INK);
                    if (!row.get(k).level().isEmpty()) {
                        text(row.get(k).level(), xs[k], y + 14.3, 8.2, PdfFont.ITALIC, GRAY);
                    }
                }
                y += 14.3 + 8.2;
            }
        }
        footer();
        return doc.toBytes();
    }

    private byte[] renderLetterOnce(Cv cv, CoverLetter lt) {
        start(cv.name() + " cover letter");
        header(cv);
        line(0, 125, PW, NAVY, 1.3);
        y = 144.7;
        if (!lt.date().isEmpty()) {
            text(lt.date(), L, y, 9.2, PdfFont.ITALIC, TEAL);
            y += 20.5;
        }
        if (!lt.toLabel().isEmpty()) {
            text(lt.toLabel(), L, y, 9.8, PdfFont.BOLD, INK);
            y += 13.5;
        }
        if (!lt.toLine().isEmpty()) {
            plain(lt.toLine(), L, 9.8, PdfFont.REGULAR, INK, 13.5, R - L);
            y += 11.8;
        } else {
            y += 8;
        }
        if (!lt.re().isEmpty()) {
            plain(lt.re(), L, 11.2, PdfFont.BOLD, NAVY, 14, R - L);
            double ly = y + 2.5;
            line(L, ly, R, LIGHT, 0.6);
            line(L, ly, 113, TEAL, 2.4);
            y = ly + 14;
        }
        if (!lt.salutation().isEmpty()) {
            text(lt.salutation(), L, y, 9.9, PdfFont.REGULAR, INK);
            y += 20;
        }
        List<String> paras = lt.paragraphs().stream().filter(p -> !p.isBlank()).toList();
        for (int i = 0; i < paras.size(); i++) {
            if (i > 0) {
                y += 21 - 9.9;
            }
            rich(paras.get(i), L, 9.9, 14, R - L, INK);
        }
        y += 25.1 - 9.9;
        if (y + 70 > BOTTOM) {
            newPage();
        }
        text(lt.closing(), L, y, 9.9, PdfFont.REGULAR, INK);
        y += 34.4;
        text(cv.name(), L, y, 17, PdfFont.REGULAR, NAVY);
        y += 20;
        text(cv.title(), L, y, 9.4, PdfFont.REGULAR, TEAL);
        footer();
        return doc.toBytes();
    }

    // ------------------------------------------------------------------ building blocks (same names as desk-pdf.js)

    private void start(String title) {
        doc = new PdfDocument(title);
        y = TOP;
    }

    private double header(Cv cv) {
        doc.fillRect(0, 42, 17, 38, NAVY);
        text(cv.name().isEmpty() ? "Your name" : cv.name(), L, 42.2, 25, PdfFont.REGULAR, NAVY);
        text(cv.title(), L, 70.1, 12.5, PdfFont.REGULAR, TEAL);
        double t = 41;
        for (Contact c : cv.contacts()) {
            if (c.value().isEmpty()) {
                continue;
            }
            String lab = c.label() + ": ";
            text(lab, 423, t, 8.8, PdfFont.BOLD, TEAL);
            text(c.value(), 423 + PdfDocument.width(lab, PdfFont.BOLD, 8.8), t, 8.8, PdfFont.REGULAR, INK);
            t += 13;
        }
        return Math.max(82.6, t - 13 + 8.8);
    }

    private void section(String title, double minAfter) {
        need(45 + minAfter);
        if (y > TOP + 1) {
            y += 18.5;
        } else {
            y = 52.7;
        }
        text(title.toUpperCase(java.util.Locale.ROOT), L, y, 13, PdfFont.BOLD, NAVY);
        double ly = y + 15.3;
        line(L, ly, R, LIGHT, 0.6);
        line(L, ly, 113, TEAL, 2.4);
        y = ly + 10.9;
    }

    private void bullets(List<String> list) {
        List<String> items = list.stream().filter(b -> !b.isBlank()).toList();
        for (int i = 0; i < items.size(); i++) {
            RichLines lines = richLines(items.get(i), 9.2, R - 63);
            if (i > 0) {
                y += 1.9 + 12.4 - 9.2;
            }
            if (y + Math.min(lines.lines.size(), 2) * 12.4 > BOTTOM) {
                newPage();
            }
            text("•", 52, y - 0.6, 10, PdfFont.REGULAR, TEAL);
            for (int k = 0; k < lines.lines.size(); k++) {
                if (k > 0) {
                    y += 12.4;
                }
                if (y + 9.2 > BOTTOM) {
                    newPage();
                }
                drawRichLine(lines.lines.get(k), 63, y, 9.2, INK, lines.space);
            }
            y += 9.2;
        }
    }

    private void footer() {
        int n = doc.pageCount();
        for (int i = 1; i <= n; i++) {
            doc.setPage(i);
            textRight("Page " + i + " of " + n, R, 813.1, 8.5, PdfFont.ITALIC, GRAY);
        }
    }

    private void newPage() {
        doc.addPage();
        y = TOP;
    }

    private void need(double h) {
        if (y + h > BOTTOM) {
            newPage();
        }
    }

    static double baseline(double top, double size) {
        return top + size * 0.79;
    }

    private void text(String s, double x, double top, double size, PdfFont f, int[] color) {
        doc.text(s, x, baseline(top, size), f, size, color);
    }

    private void textRight(String s, double right, double top, double size, PdfFont f, int[] color) {
        text(s, right - PdfDocument.width(s, f, size), top, size, f, color);
    }

    private void line(double x1, double yy, double x2, int[] color, double w) {
        doc.line(x1, yy, x2, yy, color, w);
    }

    private static List<String> wrap(String s, double size, PdfFont f, double maxW) {
        return TextWrap.split(s, f, size, maxW);
    }

    private void plain(String s, double x, double size, PdfFont f, int[] color, double step, double maxW) {
        List<String> lines = wrap(s, size, f, maxW);
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                y += step;
            }
            if (y + size > BOTTOM) {
                newPage();
            }
            text(lines.get(i), x, y, size, f, color);
        }
        y += size;
    }

    // Rich text: **bold** runs, greedy wrapping by measured width.
    private record Seg(String text, boolean bold, double width) {
    }

    private record Word(List<Seg> segs, double width) {
    }

    private record RichLines(List<List<Word>> lines, double space) {
    }

    private static RichLines richLines(String md, double size, double maxW) {
        List<Word> words = new ArrayList<>();
        List<Seg> cur = null;
        double curW = 0;
        boolean pendingSpace = false;
        String[] parts = (md == null ? "" : md).split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            boolean bold = i % 2 == 1;
            for (String tok : parts[i].split("((?<= )(?! ))|((?<! )(?= ))")) { // split into words and runs of spaces
                if (tok.isEmpty()) {
                    continue;
                }
                if (tok.isBlank()) {
                    pendingSpace = true;
                    cur = null;
                    continue;
                }
                if (cur == null || pendingSpace) {
                    if (cur != null) {
                        words.set(words.size() - 1, new Word(cur, curW));
                    }
                    cur = new ArrayList<>();
                    curW = 0;
                    words.add(new Word(cur, 0));
                }
                double w = PdfDocument.width(tok, bold ? PdfFont.BOLD : PdfFont.REGULAR, size);
                cur.add(new Seg(tok, bold, w));
                curW += w;
                words.set(words.size() - 1, new Word(cur, curW));
                pendingSpace = false;
            }
        }
        double sp = PdfDocument.width(" ", PdfFont.REGULAR, size);
        List<List<Word>> lines = new ArrayList<>();
        List<Word> line = new ArrayList<>();
        double lw = 0;
        for (Word wd : words) {
            double add = line.isEmpty() ? wd.width() : sp + wd.width();
            if (!line.isEmpty() && lw + add > maxW) {
                lines.add(line);
                line = new ArrayList<>(List.of(wd));
                lw = wd.width();
            } else {
                line.add(wd);
                lw += add;
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return new RichLines(lines, sp);
    }

    private void drawRichLine(List<Word> line, double x, double top, double size, int[] color, double sp) {
        double cx = x;
        for (int i = 0; i < line.size(); i++) {
            if (i > 0) {
                cx += sp;
            }
            for (Seg s : line.get(i).segs()) {
                doc.text(s.text(), cx, baseline(top, size), s.bold() ? PdfFont.BOLD : PdfFont.REGULAR, size, color);
                cx += s.width();
            }
        }
    }

    private void rich(String md, double x, double size, double step, double maxW, int[] color) {
        RichLines lines = richLines(md, size, maxW);
        for (int i = 0; i < lines.lines.size(); i++) {
            if (i > 0) {
                y += step;
            }
            if (y + size > BOTTOM) {
                newPage();
            }
            drawRichLine(lines.lines.get(i), x, y, size, color, lines.space);
        }
        y += size;
    }
}
