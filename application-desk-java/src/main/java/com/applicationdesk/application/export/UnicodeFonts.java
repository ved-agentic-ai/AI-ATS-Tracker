package com.applicationdesk.application.export;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Liberation Sans (regular, bold, italic) for PDFs whose text the standard Helvetica font can't print (Polish ł,
 * Czech ř, Greek, Cyrillic, ...), the same font files the browser app embeds (ApplicationDesk/fonts, SIL OFL 1.1).
 * Liberation Sans has Helvetica's widths, so the layout is unchanged. Loaded once, lazily; if the files are missing
 * the renderer falls back to the standard font with simplified letters.
 */
final class UnicodeFonts {

    private static volatile UnicodeFonts instance;
    private static volatile boolean tried;

    private final Map<PdfFont, TrueTypeFont> faces;

    private UnicodeFonts(TrueTypeFont regular, TrueTypeFont bold, TrueTypeFont italic) {
        faces = Map.of(PdfFont.REGULAR, regular, PdfFont.BOLD, bold, PdfFont.ITALIC, italic, PdfFont.BOLD_ITALIC, bold);
    }

    /** The fonts, or null when the font files are not available. */
    static UnicodeFonts get() {
        if (!tried) {
            synchronized (UnicodeFonts.class) {
                if (!tried) {
                    try {
                        instance = new UnicodeFonts(load("LiberationSans-Regular.ttf", "LiberationSans"),
                                load("LiberationSans-Bold.ttf", "LiberationSans-Bold"), load("LiberationSans-Italic.ttf", "LiberationSans-Italic"));
                    } catch (IOException | RuntimeException e) {
                        instance = null;
                    }
                    tried = true;
                }
            }
        }
        return instance;
    }

    TrueTypeFont face(PdfFont f) {
        return faces.get(f);
    }

    /** Distinct embedded faces in a fixed order (regular, bold, italic). */
    TrueTypeFont[] distinct() {
        return new TrueTypeFont[] {faces.get(PdfFont.REGULAR), faces.get(PdfFont.BOLD), faces.get(PdfFont.ITALIC)};
    }

    /** Index into {@link #distinct()} for a font style. */
    static int slot(PdfFont f) {
        return switch (f) {
            case REGULAR -> 0;
            case BOLD, BOLD_ITALIC -> 1;
            case ITALIC -> 2;
        };
    }

    double width(String s, PdfFont font, double size) {
        TrueTypeFont t = face(font);
        long total = 0;
        for (int cp : s.codePoints().toArray()) {
            total += t.width1000(t.glyph(cp));
        }
        return total * size / 1000.0;
    }

    private static TrueTypeFont load(String file, String psName) throws IOException {
        byte[] bytes;
        try (InputStream in = UnicodeFonts.class.getClassLoader().getResourceAsStream("fonts/" + file)) {
            if (in != null) {
                bytes = in.readAllBytes();
                return new TrueTypeFont(bytes, psName);
            }
        }
        // Running from the source tree without the Maven resource copy (IDE, plain javac): the shared folder, found
        // from the module directory or from the repository root.
        for (Path p : new Path[] {Path.of("..", "ApplicationDesk", "fonts", file), Path.of("ApplicationDesk", "fonts", file)}) {
            if (Files.isRegularFile(p)) {
                return new TrueTypeFont(Files.readAllBytes(p), psName);
            }
        }
        throw new IOException("Font file not found: " + file);
    }
}
