package com.applicationdesk.application.export;

import java.io.ByteArrayOutputStream;
import java.text.Normalizer;
import java.util.Map;

/**
 * Maps Unicode text to WinAnsi (cp1252) bytes for the standard PDF fonts, with the same fallbacks as the browser
 * renderer's {@code clean()}: arrows and math signs become ASCII, accented letters outside Latin-1 lose the accent
 * (ő → o), anything else becomes "?". Nordic letters (å ä ö æ ø) are Latin-1 and print as they are.
 */
final class WinAnsi {
    private WinAnsi() {
    }

    private static final Map<Integer, String> MAP = Map.ofEntries(Map.entry((int) '→', "->"), Map.entry((int) '←', "<-"), Map.entry((int) '≈', "~"),
            Map.entry((int) '−', "-"), Map.entry((int) '‑', "-"), Map.entry((int) '‐', "-"), Map.entry((int) '≥', ">="), Map.entry((int) '≤', "<="),
            Map.entry((int) '×', "x"), Map.entry((int) '✓', ""), Map.entry((int) '★', "*"), Map.entry(0x00A0, " "), Map.entry(0x202F, " "), Map.entry(0x2009, " "),
            // Letters with a stroke that NFD does not decompose (same list as desk-pdf.js): "Sławińska" → "Slawinska", not "S?awinska".
            Map.entry((int) 'ł', "l"), Map.entry((int) 'Ł', "L"), Map.entry((int) 'đ', "d"), Map.entry((int) 'Đ', "D"), Map.entry((int) 'ħ', "h"),
            Map.entry((int) 'Ħ', "H"), Map.entry((int) 'ı', "i"), Map.entry((int) 'ŀ', "l"), Map.entry((int) 'Ŀ', "L"), Map.entry((int) 'ŧ', "t"),
            Map.entry((int) 'Ŧ', "T"), Map.entry((int) 'ŋ', "n"), Map.entry((int) 'Ŋ', "N"), Map.entry((int) 'ĸ', "k"), Map.entry((int) 'ſ', "s"),
            Map.entry((int) 'ƀ', "b"), Map.entry((int) 'ɨ', "i"));

    /** Symbols the standard font path simplifies on purpose (same list as desk-pdf.js needsUnicode). */
    private static final String SIMPLIFIED = "\u00A0\u202F\u2009\u2010\u2011\u2212\u2192\u2190\u2248\u2265\u2264\u00D7\u2713\u2605\u00AD";

    /** True when some character would not print exactly with the standard font (then a Unicode font is embedded). */
    static boolean needsUnicode(String s) {
        if (s == null) {
            return false;
        }
        return s.codePoints().anyMatch(c -> !(c < 256 || (c < 0x10000 && HelveticaMetrics.WIN_ANSI_EXTRAS.containsKey((char) c))
                || SIMPLIFIED.indexOf(c) >= 0 || Character.isWhitespace(c)));
    }

    /** Text for the embedded Unicode font: every letter kept; only invisible and unsupported symbols simplified. */
    static String cleanUnicode(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder o = new StringBuilder();
        s.codePoints().forEach(c -> {
            if (c == 0xAD || c == 0x2713) {
                return;
            }
            if (c == 0x202F || c == 0x2009) {
                o.append(' ');
            } else if (c == 0x2605) {
                o.append('*');
            } else {
                o.appendCodePoint(c);
            }
        });
        return o.toString();
    }

    static byte[] encode(String s) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String text = s == null ? "" : s;
        text.codePoints().forEach(c -> {
            if (c < 256 && c != 0xAD) {
                out.write(c);
            } else if (c < 0x10000 && HelveticaMetrics.WIN_ANSI_EXTRAS.containsKey((char) c)) {
                out.write(HelveticaMetrics.WIN_ANSI_EXTRAS.get((char) c));
            } else if (MAP.containsKey(c)) {
                out.writeBytes(MAP.get(c).getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
            } else if (c == 0xAD) {
                // soft hyphen: drop
            } else {
                String base = Normalizer.normalize(new String(Character.toChars(c)), Normalizer.Form.NFD);
                int b = base.isEmpty() ? '?' : base.codePointAt(0);
                out.write(b < 256 ? b : '?');
            }
        });
        return out.toByteArray();
    }
}
