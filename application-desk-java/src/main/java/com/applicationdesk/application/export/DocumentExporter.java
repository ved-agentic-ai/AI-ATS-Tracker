package com.applicationdesk.application.export;

import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import java.nio.charset.StandardCharsets;

/**
 * One entry point for every download (Factory over the format writers, like {@code EXPORTERS} in the browser app).
 * Pure Java: PDF, Word, OpenDocument and text are written without third-party libraries.
 */
public final class DocumentExporter {

    public record ExportedFile(String fileName, String mediaType, byte[] bytes) {
    }

    public ExportedFile export(DocumentKind kind, ExportFormat format, Cv cv, CoverLetter letter, String company) {
        String base = safe(cv.name().isEmpty() ? "CV" : cv.name()) + (kind == DocumentKind.CV ? "_CV" : "_Cover_Letter")
                + (company == null || company.isBlank() ? "" : "_" + safe(company));
        var blocks = kind == DocumentKind.CV ? DocumentBlocks.cv(cv) : DocumentBlocks.letter(cv, letter);
        byte[] bytes = switch (format) {
            case PDF -> kind == DocumentKind.CV ? new DeskPdfRenderer().renderCv(cv) : new DeskPdfRenderer().renderLetter(cv, letter);
            case DOCX -> DocxExporter.render(blocks, base.replace('_', ' '));
            case ODT -> OdtExporter.render(blocks);
            case TXT -> TextExporter.render(blocks).getBytes(StandardCharsets.UTF_8);
        };
        return new ExportedFile(base + "." + format.extension, format.mediaType, bytes);
    }

    static String safe(String s) {
        return s.replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_+|_+$", "");
    }
}
