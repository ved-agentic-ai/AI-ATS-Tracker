package com.applicationdesk.application.export;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Reads what a PDF needs from a TrueType font file: character-to-glyph mapping (cmap formats 4 and 12), glyph
 * advance widths, and the metrics for the font descriptor. Read-only and dependency-free; the font file itself is
 * embedded unchanged (FontFile2), so no glyph outlines are parsed.
 */
final class TrueTypeFont {

    final byte[] data;
    final String postScriptName;
    final int unitsPerEm, ascent, descent, capHeight, italicAngle;
    final int[] bbox;
    private final int[] advances;
    private final Map<Integer, Integer> cmap = new HashMap<>();

    TrueTypeFont(byte[] data, String postScriptName) {
        this.data = data;
        this.postScriptName = postScriptName;
        ByteBuffer b = ByteBuffer.wrap(data);
        Map<String, Integer> tables = new HashMap<>();
        int numTables = b.getShort(4) & 0xffff;
        for (int i = 0; i < numTables; i++) {
            int rec = 12 + i * 16;
            String tag = new String(data, rec, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            tables.put(tag, b.getInt(rec + 8));
        }
        int head = req(tables, "head"), hhea = req(tables, "hhea"), hmtx = req(tables, "hmtx"), maxp = req(tables, "maxp");
        unitsPerEm = b.getShort(head + 18) & 0xffff;
        bbox = new int[] {b.getShort(head + 36), b.getShort(head + 38), b.getShort(head + 40), b.getShort(head + 42)};
        ascent = b.getShort(hhea + 4);
        descent = b.getShort(hhea + 6);
        int numHMetrics = b.getShort(hhea + 34) & 0xffff;
        int numGlyphs = b.getShort(maxp + 4) & 0xffff;
        advances = new int[numGlyphs];
        int last = 0;
        for (int g = 0; g < numGlyphs; g++) {
            if (g < numHMetrics) {
                last = b.getShort(hmtx + g * 4) & 0xffff;
            }
            advances[g] = last;
        }
        Integer os2 = tables.get("OS/2");
        capHeight = os2 != null && (b.getShort(os2) & 0xffff) >= 2 ? b.getShort(os2 + 88) : ascent;
        Integer post = tables.get("post");
        italicAngle = post != null ? b.getShort(post + 4) : 0;   // integer part of the Fixed value
        readCmap(b, req(tables, "cmap"));
    }

    private static int req(Map<String, Integer> t, String tag) {
        Integer o = t.get(tag);
        if (o == null) {
            throw new IllegalArgumentException("Not a usable TrueType font: no " + tag + " table");
        }
        return o;
    }

    private void readCmap(ByteBuffer b, int cmapOff) {
        int n = b.getShort(cmapOff + 2) & 0xffff;
        int f4 = -1, f12 = -1;
        for (int i = 0; i < n; i++) {
            int rec = cmapOff + 4 + i * 8;
            int platform = b.getShort(rec) & 0xffff, encoding = b.getShort(rec + 2) & 0xffff;
            int sub = cmapOff + b.getInt(rec + 4);
            int format = b.getShort(sub) & 0xffff;
            if (platform == 3 && encoding == 10 && format == 12) {
                f12 = sub;
            } else if (platform == 3 && encoding == 1 && format == 4) {
                f4 = sub;
            } else if (platform == 0 && format == 4 && f4 < 0) {
                f4 = sub;
            }
        }
        if (f12 >= 0) {
            long groups = b.getInt(f12 + 12) & 0xffffffffL;
            for (int g = 0; g < groups; g++) {
                int p = f12 + 16 + g * 12;
                int start = b.getInt(p), end = b.getInt(p + 4), glyph = b.getInt(p + 8);
                for (int c = start; c <= end && c - start < 0x10000; c++) {
                    cmap.put(c, glyph + (c - start));
                }
            }
        } else if (f4 >= 0) {
            int segX2 = b.getShort(f4 + 6) & 0xffff, segs = segX2 / 2;
            int ends = f4 + 14, starts = ends + segX2 + 2, deltas = starts + segX2, ranges = deltas + segX2;
            for (int s = 0; s < segs; s++) {
                int end = b.getShort(ends + s * 2) & 0xffff, start = b.getShort(starts + s * 2) & 0xffff;
                int delta = b.getShort(deltas + s * 2), rangeOff = b.getShort(ranges + s * 2) & 0xffff;
                for (int c = start; c <= end && c != 0xffff; c++) {
                    int glyph;
                    if (rangeOff == 0) {
                        glyph = (c + delta) & 0xffff;
                    } else {
                        int addr = ranges + s * 2 + rangeOff + (c - start) * 2;
                        int gi = b.getShort(addr) & 0xffff;
                        glyph = gi == 0 ? 0 : (gi + delta) & 0xffff;
                    }
                    if (glyph != 0) {
                        cmap.put(c, glyph);
                    }
                }
            }
        }
    }

    /** Glyph id for a code point (0 = .notdef when the font lacks it). */
    int glyph(int codePoint) {
        return cmap.getOrDefault(codePoint, 0);
    }

    /** Advance width of a glyph in PDF text-space units (1/1000 em). */
    int width1000(int glyph) {
        int adv = glyph >= 0 && glyph < advances.length ? advances[glyph] : 0;
        return Math.round(adv * 1000f / unitsPerEm);
    }

    int scale(int v) {
        return Math.round(v * 1000f / unitsPerEm);
    }
}
