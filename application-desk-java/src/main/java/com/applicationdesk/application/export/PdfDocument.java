package com.applicationdesk.application.export;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;

/**
 * A small, dependency-free PDF 1.4 writer: A4 pages, the four standard Helvetica fonts with WinAnsiEncoding, text,
 * filled rectangles and circles, lines and URI link annotations. That is exactly the vocabulary of the Application
 * Desk design, so the service needs no PDF library (no licence or CVE surface) and output is deterministic.
 *
 * <p>Coordinates follow the browser renderer (jsPDF, unit pt): origin top-left, y grows downwards; this class flips
 * them to PDF's bottom-left origin. Content streams are Flate-compressed.
 */
public final class PdfDocument {

    public static final double WIDTH = 595.28;
    public static final double HEIGHT = 841.89;

    private record Link(double x, double y, double w, double h, String url) {
    }

    private static final class Page {
        final StringBuilder content = new StringBuilder();
        final List<Link> links = new ArrayList<>();
    }

    private final List<Page> pages = new ArrayList<>();
    private Page current;
    private final String title;

    public PdfDocument(String title) {
        this.title = title == null ? "" : title;
        addPage();
    }

    public void addPage() {
        current = new Page();
        pages.add(current);
    }

    public int pageCount() {
        return pages.size();
    }

    /** Make page {@code n} (1-based) current, e.g. to write footers after layout. */
    public void setPage(int n) {
        current = pages.get(n - 1);
    }

    // ------------------------------------------------------------------ drawing

    public void text(String s, double x, double baselineY, PdfFont font, double size, int[] rgb) {
        current.content.append("BT /").append(fontRef(font)).append(' ').append(num(size)).append(" Tf ")
                .append(color(rgb)).append(" rg ").append(num(x)).append(' ').append(num(HEIGHT - baselineY)).append(" Td (")
                .append(escape(WinAnsi.encode(s))).append(") Tj ET\n");
    }

    public void fillRect(double x, double y, double w, double h, int[] rgb) {
        current.content.append(color(rgb)).append(" rg ").append(num(x)).append(' ').append(num(HEIGHT - y - h)).append(' ')
                .append(num(w)).append(' ').append(num(h)).append(" re f\n");
    }

    public void line(double x1, double y1, double x2, double y2, int[] rgb, double width) {
        current.content.append(color(rgb)).append(" RG ").append(num(width)).append(" w ").append(num(x1)).append(' ').append(num(HEIGHT - y1))
                .append(" m ").append(num(x2)).append(' ').append(num(HEIGHT - y2)).append(" l S\n");
    }

    /** Filled circle from four cubic Bézier arcs (kappa = 0.5523). */
    public void fillCircle(double cx, double cy, double r, int[] rgb) {
        double k = 0.5522847498 * r, y = HEIGHT - cy;
        current.content.append(color(rgb)).append(" rg ")
                .append(num(cx + r)).append(' ').append(num(y)).append(" m ")
                .append(num(cx + r)).append(' ').append(num(y + k)).append(' ').append(num(cx + k)).append(' ').append(num(y + r)).append(' ').append(num(cx)).append(' ').append(num(y + r)).append(" c ")
                .append(num(cx - k)).append(' ').append(num(y + r)).append(' ').append(num(cx - r)).append(' ').append(num(y + k)).append(' ').append(num(cx - r)).append(' ').append(num(y)).append(" c ")
                .append(num(cx - r)).append(' ').append(num(y - k)).append(' ').append(num(cx - k)).append(' ').append(num(y - r)).append(' ').append(num(cx)).append(' ').append(num(y - r)).append(" c ")
                .append(num(cx + k)).append(' ').append(num(y - r)).append(' ').append(num(cx + r)).append(' ').append(num(y - k)).append(' ').append(num(cx + r)).append(' ').append(num(y)).append(" c f\n");
    }

    public void link(double x, double top, double w, double h, String url) {
        current.links.add(new Link(x, top, w, h, url));
    }

    /** Width of {@code s} in points (same metrics as the browser renderer). */
    public static double width(String s, PdfFont font, double size) {
        short[] w = HelveticaMetrics.widths(font);
        double total = 0;
        for (byte b : WinAnsi.encode(s)) {
            total += w[b & 0xff];
        }
        return total * size / 1000.0;
    }

    // ------------------------------------------------------------------ serialisation

    public byte[] toBytes() {
        List<String> objects = new ArrayList<>();       // object bodies; index i ↔ object number i+1
        List<byte[]> streams = new ArrayList<>();       // stream payload or null, per object
        int fontBase = 3;                               // 1 catalog, 2 pages, 3..6 fonts, 7 info
        objects.add("<< /Type /Catalog /Pages 2 0 R >>");
        streams.add(null);
        objects.add(null); // pages: filled once page object numbers are known
        streams.add(null);
        for (PdfFont f : PdfFont.values()) {
            objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /" + f.baseFont + " /Encoding /WinAnsiEncoding >>");
            streams.add(null);
        }
        objects.add("<< /Producer (Application Desk) /Title (" + escape(WinAnsi.encode(title)) + ") >>");
        streams.add(null);
        int infoObj = objects.size();
        String fonts = "/Font << /F1 " + fontBase + " 0 R /F2 " + (fontBase + 1) + " 0 R /F3 " + (fontBase + 2) + " 0 R /F4 " + (fontBase + 3) + " 0 R >>";
        List<Integer> pageObjs = new ArrayList<>();
        for (Page p : pages) {
            byte[] raw = p.content.toString().getBytes(StandardCharsets.ISO_8859_1);
            byte[] packed = deflate(raw);
            objects.add("<< /Length " + packed.length + " /Filter /FlateDecode >>");
            streams.add(packed);
            int contentObj = objects.size();
            StringBuilder annots = new StringBuilder();
            for (Link l : p.links) {
                objects.add("<< /Type /Annot /Subtype /Link /Border [0 0 0] /Rect [" + num(l.x) + " " + num(HEIGHT - l.y - l.h) + " " + num(l.x + l.w) + " "
                        + num(HEIGHT - l.y) + "] /A << /S /URI /URI (" + escape(l.url.getBytes(StandardCharsets.ISO_8859_1)) + ") >> >>");
                streams.add(null);
                annots.append(objects.size()).append(" 0 R ");
            }
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + num(WIDTH) + " " + num(HEIGHT) + "] /Resources << " + fonts + " >> /Contents "
                    + contentObj + " 0 R" + (annots.isEmpty() ? "" : " /Annots [" + annots.toString().trim() + "]") + " >>");
            streams.add(null);
            pageObjs.add(objects.size());
        }
        StringBuilder kids = new StringBuilder();
        pageObjs.forEach(n -> kids.append(n).append(" 0 R "));
        objects.set(1, "<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + pageObjs.size() + " >>");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");
        long[] offsets = new long[objects.size()];
        for (int i = 0; i < objects.size(); i++) {
            offsets[i] = out.size();
            write(out, (i + 1) + " 0 obj\n" + objects.get(i) + "\n");
            if (streams.get(i) != null) {
                write(out, "stream\n");
                out.writeBytes(streams.get(i));
                write(out, "\nendstream\n");
            }
            write(out, "endobj\n");
        }
        long xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n");
        for (long off : offsets) {
            x.append(String.format(Locale.ROOT, "%010d 00000 n \n", off));
        }
        x.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R /Info ").append(infoObj).append(" 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        write(out, x.toString());
        return out.toByteArray();
    }

    private static String fontRef(PdfFont f) {
        return "F" + (f.ordinal() + 1);
    }

    private static String color(int[] rgb) {
        return num(rgb[0] / 255.0) + " " + num(rgb[1] / 255.0) + " " + num(rgb[2] / 255.0);
    }

    static String num(double v) {
        String s = String.format(Locale.ROOT, "%.3f", v);
        s = s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
        return s.equals("-0") ? "0" : s;
    }

    /** PDF literal-string escaping of encoded bytes (backslash, parentheses, and non-printable bytes as octal). */
    static String escape(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            int c = b & 0xff;
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append((char) c);
            } else if (c < 32 || c > 126) {
                sb.append(String.format("\\%03o", c));
            } else {
                sb.append((char) c);
            }
        }
        return sb.toString();
    }

    private static byte[] deflate(byte[] in) {
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(in);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!d.finished()) {
            out.write(buf, 0, d.deflate(buf));
        }
        d.end();
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String s) {
        out.writeBytes(s.getBytes(StandardCharsets.ISO_8859_1));
    }
}
