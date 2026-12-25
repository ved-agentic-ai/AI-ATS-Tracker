package com.applicationdesk.application.export;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.Deflater;

/**
 * A small, dependency-free PDF 1.4 writer: A4 pages, the four standard Helvetica fonts with WinAnsiEncoding, text,
 * filled rectangles and circles, lines and URI link annotations. That is exactly the vocabulary of the Application
 * Desk design, so the service needs no PDF library (no licence or CVE surface) and output is deterministic.
 *
 * <p>Unicode (F-EXP-UNICODE): text the standard fonts can't print (Polish ł, Greek, Cyrillic, ...) is flagged
 * ({@link #sawUnicode()}); the renderer then draws the document again with {@link #UNICODE} set, and this writer
 * embeds Liberation Sans as CID TrueType fonts (Identity-H, glyph ids as text, a ToUnicode map so text can be copied
 * and searched). Liberation Sans has Helvetica's widths, so the layout is the same. The browser renderer does the same.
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

    /** Set by the renderer for the duration of a Unicode render; read by {@link #width} and the constructor. */
    static final ThreadLocal<UnicodeFonts> UNICODE = new ThreadLocal<>();

    private final List<Page> pages = new ArrayList<>();
    private Page current;
    private final String title;
    private final UnicodeFonts uni;
    private boolean sawUnicode;
    /** Per embedded face: glyph id → code point, for the widths array and the ToUnicode map. */
    private final List<Map<Integer, Integer>> usedGlyphs = List.of(new TreeMap<>(), new TreeMap<>(), new TreeMap<>());

    public PdfDocument(String title) {
        this.title = title == null ? "" : title;
        this.uni = UNICODE.get();
        addPage();
    }

    /** True when some text needed characters the standard fonts lack (only tracked in standard mode). */
    public boolean sawUnicode() {
        return sawUnicode;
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
        if (uni != null) {
            int slot = UnicodeFonts.slot(font);
            TrueTypeFont face = uni.face(font);
            StringBuilder hex = new StringBuilder();
            WinAnsi.cleanUnicode(s).codePoints().forEach(cp -> {
                int g = face.glyph(cp);
                usedGlyphs.get(slot).putIfAbsent(g, cp);
                hex.append(String.format(Locale.ROOT, "%04X", g));
            });
            current.content.append("BT /U").append(slot + 1).append(' ').append(num(size)).append(" Tf ")
                    .append(color(rgb)).append(" rg ").append(num(x)).append(' ').append(num(HEIGHT - baselineY)).append(" Td <")
                    .append(hex).append("> Tj ET\n");
            return;
        }
        if (WinAnsi.needsUnicode(s)) {
            sawUnicode = true;
        }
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
        UnicodeFonts u = UNICODE.get();
        if (u != null) {
            return u.width(WinAnsi.cleanUnicode(s), font, size);
        }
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
        StringBuilder uniRefs = new StringBuilder();
        if (uni != null) {
            TrueTypeFont[] faces = uni.distinct();
            for (int i = 0; i < faces.length; i++) {
                uniRefs.append(" /U").append(i + 1).append(' ').append(embed(objects, streams, faces[i], usedGlyphs.get(i), i == 2)).append(" 0 R");
            }
        }
        String fonts = "/Font << /F1 " + fontBase + " 0 R /F2 " + (fontBase + 1) + " 0 R /F3 " + (fontBase + 2) + " 0 R /F4 " + (fontBase + 3) + " 0 R" + uniRefs + " >>";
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

    /** Adds the objects of one embedded CID TrueType font; returns the Type0 font's object number. */
    private static int embed(List<String> objects, List<byte[]> streams, TrueTypeFont f, Map<Integer, Integer> used, boolean italic) {
        byte[] packed = deflate(f.data);
        objects.add("<< /Length " + packed.length + " /Length1 " + f.data.length + " /Filter /FlateDecode >>");
        streams.add(packed);
        int file = objects.size();
        objects.add("<< /Type /FontDescriptor /FontName /" + f.postScriptName + " /Flags " + (32 + (italic ? 64 : 0)) + " /FontBBox [" + f.scale(f.bbox[0]) + " "
                + f.scale(f.bbox[1]) + " " + f.scale(f.bbox[2]) + " " + f.scale(f.bbox[3]) + "] /ItalicAngle " + f.italicAngle + " /Ascent " + f.scale(f.ascent)
                + " /Descent " + f.scale(f.descent) + " /CapHeight " + f.scale(f.capHeight) + " /StemV 80 /FontFile2 " + file + " 0 R >>");
        streams.add(null);
        int descriptor = objects.size();
        StringBuilder w = new StringBuilder();
        used.keySet().forEach(g -> w.append(g).append(" [").append(f.width1000(g)).append("] "));
        objects.add("<< /Type /Font /Subtype /CIDFontType2 /BaseFont /" + f.postScriptName + " /CIDSystemInfo << /Registry (Adobe) /Ordering (Identity) /Supplement 0 >>"
                + " /FontDescriptor " + descriptor + " 0 R /CIDToGIDMap /Identity /DW 1000 /W [" + w.toString().trim() + "] >>");
        streams.add(null);
        int cid = objects.size();
        byte[] cmap = deflate(toUnicode(used).getBytes(StandardCharsets.ISO_8859_1));
        objects.add("<< /Length " + cmap.length + " /Filter /FlateDecode >>");
        streams.add(cmap);
        int toUni = objects.size();
        objects.add("<< /Type /Font /Subtype /Type0 /BaseFont /" + f.postScriptName + " /Encoding /Identity-H /DescendantFonts [" + cid + " 0 R] /ToUnicode " + toUni + " 0 R >>");
        streams.add(null);
        return objects.size();
    }

    /** ToUnicode CMap: glyph id → UTF-16BE, so copied or searched text reads as typed. */
    private static String toUnicode(Map<Integer, Integer> used) {
        StringBuilder sb = new StringBuilder("/CIDInit /ProcSet findresource begin\n12 dict begin\nbegincmap\n"
                + "/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n/CMapName /Adobe-Identity-UCS def\n/CMapType 2 def\n"
                + "1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n");
        List<Map.Entry<Integer, Integer>> all = new ArrayList<>(used.entrySet());
        for (int i = 0; i < all.size(); i += 100) {
            List<Map.Entry<Integer, Integer>> block = all.subList(i, Math.min(all.size(), i + 100));
            sb.append(block.size()).append(" beginbfchar\n");
            for (Map.Entry<Integer, Integer> e : block) {
                StringBuilder u = new StringBuilder();
                for (char c : Character.toChars(e.getValue())) {
                    u.append(String.format(Locale.ROOT, "%04X", (int) c));
                }
                sb.append(String.format(Locale.ROOT, "<%04X> <", e.getKey())).append(u).append(">\n");
            }
            sb.append("endbfchar\n");
        }
        return sb.append("endcmap\nCMapName currentdict /CMap defineresource pop\nend\nend\n").toString();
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
