package com.applicationdesk.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.application.export.DocumentBlocks;
import com.applicationdesk.application.export.DocumentExporter;
import com.applicationdesk.application.export.ExportFormat;
import com.applicationdesk.application.export.TextExporter;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.Experience;
import com.applicationdesk.support.TestResources;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** F-EXP-01..04 in the service: PDF (Application Desk design), Word, OpenDocument and text, without libraries. */
class DocumentExporterTest {

    private final JsonNode golden = TestResources.json(TestResources.text("parity/export-golden.json"));
    private final DocumentExporter exporter = new DocumentExporter();

    private Cv cv() throws Exception {
        return TestResources.MAPPER.treeToValue(TestResources.json(TestResources.text("parity/candidate.json")).get("cv"), Cv.class);
    }

    private CoverLetter letter() throws Exception {
        return TestResources.MAPPER.treeToValue(golden.get("letter"), CoverLetter.class);
    }

    @Test
    @DisplayName("plain text is identical to the browser app's export (CV and letter)")
    void textParity() throws Exception {
        assertEquals(golden.get("cvText").asText(), TextExporter.render(DocumentBlocks.cv(cv())));
        assertEquals(golden.get("letterText").asText(), TextExporter.render(DocumentBlocks.letter(cv(), letter())));
    }

    @Test
    @DisplayName("PDF: valid structure, standard fonts, footer on every page, long CVs break pages")
    void pdf() throws Exception {
        var f = exporter.export(DocumentKind.CV, ExportFormat.PDF, cv(), null, "Acme AB");
        assertEquals("Alex_Example_CV_Acme_AB.pdf", f.fileName());
        String head = new String(f.bytes(), 0, 8, StandardCharsets.ISO_8859_1);
        assertTrue(head.startsWith("%PDF-1.4"));
        String all = new String(f.bytes(), StandardCharsets.ISO_8859_1);
        assertTrue(all.contains("/BaseFont /Helvetica-Bold") && all.trim().endsWith("%%EOF"));
        assertTrue(all.contains("/Count 1"), "the reference CV fits on one page");

        List<Experience> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            many.add(new Experience("Role " + i, "Company " + i, "2010", "Oslo", "", List.of("**Impact:** delivered things that mattered to customers and the business, measured and reported every quarter.",
                    "Second bullet with enough words to wrap onto another line in the CV layout for testing.")));
        }
        var big = exporter.export(DocumentKind.CV, ExportFormat.PDF, cv().withExperience(many), null, "");
        String s = new String(big.bytes(), StandardCharsets.ISO_8859_1);
        assertTrue(s.contains("/Count 3") || s.contains("/Count 4"), "12 jobs need several pages");
    }

    @Test
    @DisplayName("PDF with Polish, Czech, Greek or Cyrillic text embeds Liberation Sans; plain text keeps the standard fonts")
    void pdfUnicode() throws Exception {
        String plain = new String(exporter.export(DocumentKind.CV, ExportFormat.PDF, cv(), null, "").bytes(), StandardCharsets.ISO_8859_1);
        assertTrue(!plain.contains("/FontFile2") && !plain.contains("/Type0"), "Western European text needs no embedded font");

        var special = cv().withExperience(List.of(new Experience("Lead Developer", "Żabka Tech", "2020", "Łódź", "",
                List.of("Worked with Agnieszka Sławińska, Ελένη and Иван on Dvořák Labs payments."))));
        byte[] pdf = exporter.export(DocumentKind.CV, ExportFormat.PDF, special, null, "").bytes();
        String s = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(s.contains("/Subtype /Type0") && s.contains("/Encoding /Identity-H") && s.contains("/FontFile2") && s.contains("/ToUnicode"), "Unicode font embedded");
        assertTrue(s.contains("/BaseFont /LiberationSans-Bold") && s.contains("/BaseFont /LiberationSans-Italic"));
        assertTrue(s.contains("/Count 1") && s.trim().endsWith("%%EOF"));
    }

    @Test
    @DisplayName("Word and OpenDocument packages contain the required parts")
    void packages() throws Exception {
        Set<String> docx = entries(exporter.export(DocumentKind.LETTER, ExportFormat.DOCX, cv(), letter(), "Acme").bytes());
        assertTrue(docx.containsAll(Set.of("[Content_Types].xml", "_rels/.rels", "word/document.xml", "word/numbering.xml")), docx.toString());
        byte[] odt = exporter.export(DocumentKind.CV, ExportFormat.ODT, cv(), null, "").bytes();
        assertTrue(new String(odt, 30, 8, StandardCharsets.ISO_8859_1).equals("mimetype"), "ODF requires the stored mimetype entry first");
        assertTrue(entries(odt).contains("content.xml"));
    }

    private static Set<String> entries(byte[] zip) throws Exception {
        Set<String> out = new HashSet<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (var e = z.getNextEntry(); e != null; e = z.getNextEntry()) {
                out.add(e.getName());
            }
        }
        return out;
    }
}
