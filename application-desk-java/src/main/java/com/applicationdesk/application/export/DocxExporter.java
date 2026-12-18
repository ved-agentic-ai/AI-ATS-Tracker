package com.applicationdesk.application.export;

import java.util.List;
import java.util.Locale;

/**
 * Word (.docx) without a library: WordprocessingML written directly (document, styles, numbering for bullets).
 * Same visual mapping as the browser app's docx export: navy name and headings, teal subtitle and heading rule,
 * right-aligned dates on role lines, Calibri, A4 with the same margins.
 */
public final class DocxExporter {
    private DocxExporter() {
    }

    private static final String NAVY = "2E3A4F", TEAL = "4A9B9C";
    private static final String W = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"";

    public static byte[] render(List<DocBlock> blocks, String title) {
        StringBuilder body = new StringBuilder();
        for (DocBlock b : blocks) {
            switch (b.type()) {
                case NAME -> body.append(p("", run(b.text(), false, false, 40, NAVY)));
                case SUB -> body.append(p("<w:spacing w:after=\"40\"/>", run(b.text(), false, false, 24, TEAL)));
                case CONTACT -> body.append(p("<w:spacing w:after=\"120\"/>", run(b.text(), false, false, 18, "444444")));
                case H -> body.append(p("<w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"2\" w:color=\"" + TEAL + "\"/></w:pBdr><w:spacing w:before=\"240\" w:after=\"80\"/>",
                        run(b.text().toUpperCase(Locale.ROOT), true, false, 24, NAVY)));
                case H3 -> body.append(p("<w:tabs><w:tab w:val=\"right\" w:pos=\"9638\"/></w:tabs><w:spacing w:before=\"140\"/>",
                        run(b.text(), true, false, 22, NAVY) + (b.right().isEmpty() ? "" : "<w:r><w:rPr><w:sz w:val=\"18\"/><w:color w:val=\"555555\"/></w:rPr><w:tab/><w:t xml:space=\"preserve\">"
                                + Zip.xml(b.right()) + "</w:t></w:r>")));
                case META -> body.append(p("", run(b.text(), false, true, 18, "666666")));
                case LI -> body.append(p("<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"1\"/></w:numPr><w:spacing w:after=\"40\"/>", runs(b.text())));
                case GAP -> body.append("<w:p/>");
                default -> body.append(p("<w:spacing w:after=\"100\"/>", runs(b.text())));
            }
        }
        String document = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document " + W + "><w:body>" + body
                + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"964\" w:right=\"1134\" w:bottom=\"964\" w:left=\"1134\" w:header=\"709\" w:footer=\"709\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>";
        String styles = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:styles " + W + "><w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\" w:cs=\"Calibri\"/><w:sz w:val=\"21\"/></w:rPr></w:rPrDefault></w:docDefaults>"
                + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style></w:styles>";
        String numbering = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:numbering " + W + "><w:abstractNum w:abstractNumId=\"0\"><w:lvl w:ilvl=\"0\"><w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/><w:lvlText w:val=\"•\"/><w:lvlJc w:val=\"left\"/>"
                + "<w:pPr><w:ind w:left=\"360\" w:hanging=\"360\"/></w:pPr><w:rPr><w:color w:val=\"" + TEAL + "\"/></w:rPr></w:lvl></w:abstractNum><w:num w:numId=\"1\"><w:abstractNumId w:val=\"0\"/></w:num></w:numbering>";
        String core = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\">"
                + "<dc:title>" + Zip.xml(title == null ? "" : title) + "</dc:title><dc:creator>Application Desk</dc:creator></cp:coreProperties>";
        return new Zip()
                .add("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                        + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                        + "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>"
                        + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/></Types>")
                .add("_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/></Relationships>")
                .add("word/_rels/document.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering\" Target=\"numbering.xml\"/></Relationships>")
                .add("word/document.xml", document)
                .add("word/styles.xml", styles)
                .add("word/numbering.xml", numbering)
                .add("docProps/core.xml", core)
                .bytes();
    }

    private static String p(String pPr, String runs) {
        return "<w:p>" + (pPr.isEmpty() ? "" : "<w:pPr>" + pPr + "</w:pPr>") + runs + "</w:p>";
    }

    private static String run(String text, boolean bold, boolean italic, int halfPoints, String color) {
        return "<w:r><w:rPr>" + (bold ? "<w:b/>" : "") + (italic ? "<w:i/>" : "") + "<w:color w:val=\"" + color + "\"/><w:sz w:val=\"" + halfPoints
                + "\"/></w:rPr><w:t xml:space=\"preserve\">" + Zip.xml(text) + "</w:t></w:r>";
    }

    /** {@code **bold**} runs at body size. */
    private static String runs(String md) {
        StringBuilder sb = new StringBuilder();
        String[] parts = md.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                sb.append("<w:r><w:rPr>").append(i % 2 == 1 ? "<w:b/>" : "").append("<w:sz w:val=\"21\"/></w:rPr><w:t xml:space=\"preserve\">")
                        .append(Zip.xml(parts[i])).append("</w:t></w:r>");
            }
        }
        return sb.toString();
    }
}
