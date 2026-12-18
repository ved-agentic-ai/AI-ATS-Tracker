package com.applicationdesk.application.export;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** OpenDocument text (.odt), port of {@code blocksToOdt}: same styles, bullet list and package layout. */
public final class OdtExporter {
    private OdtExporter() {
    }

    private static final String NS = "xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\" xmlns:style=\"urn:oasis:names:tc:opendocument:xmlns:style:1.0\" "
            + "xmlns:text=\"urn:oasis:names:tc:opendocument:xmlns:text:1.0\" xmlns:fo=\"urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0\" "
            + "xmlns:svg=\"urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0\"";
    private static final Map<DocBlock.Type, String> STYLE = Map.of(DocBlock.Type.NAME, "Name", DocBlock.Type.SUB, "Sub", DocBlock.Type.CONTACT, "Contact",
            DocBlock.Type.META, "Meta", DocBlock.Type.GAP, "P", DocBlock.Type.P, "P");

    public static byte[] render(List<DocBlock> blocks) {
        StringBuilder body = new StringBuilder();
        boolean inList = false;
        for (DocBlock b : blocks) {
            if (b.type() == DocBlock.Type.LI) {
                if (!inList) {
                    body.append("<text:list text:style-name=\"L1\">");
                    inList = true;
                }
                body.append("<text:list-item><text:p text:style-name=\"LI\">").append(spans(b.text())).append("</text:p></text:list-item>");
                continue;
            }
            if (inList) {
                body.append("</text:list>");
                inList = false;
            }
            switch (b.type()) {
                case H -> body.append("<text:h text:style-name=\"H\" text:outline-level=\"1\">").append(Zip.xml(b.text().toUpperCase(Locale.ROOT))).append("</text:h>");
                case H3 -> body.append("<text:p text:style-name=\"H3\">").append(Zip.xml(b.text()))
                        .append(b.right().isEmpty() ? "" : "<text:tab/><text:span text:style-name=\"Gray\">" + Zip.xml(b.right()) + "</text:span>").append("</text:p>");
                default -> body.append("<text:p text:style-name=\"").append(STYLE.getOrDefault(b.type(), "P")).append("\">")
                        .append(b.type() == DocBlock.Type.GAP ? "" : spans(b.text())).append("</text:p>");
            }
        }
        if (inList) {
            body.append("</text:list>");
        }
        String styles = ps("P", "fo:margin-bottom=\"0.12cm\"", "fo:font-size=\"10.5pt\"") + ps("Name", "", "fo:font-size=\"22pt\" fo:color=\"#2E3A4F\"")
                + ps("Sub", "", "fo:font-size=\"12pt\" fo:color=\"#4A9B9C\"") + ps("Contact", "fo:margin-bottom=\"0.3cm\"", "fo:font-size=\"9pt\" fo:color=\"#444444\"")
                + ps("H", "fo:margin-top=\"0.4cm\" fo:margin-bottom=\"0.15cm\" fo:border-bottom=\"0.5pt solid #4A9B9C\" fo:padding-bottom=\"0.05cm\"",
                        "fo:font-size=\"12pt\" fo:font-weight=\"bold\" fo:color=\"#2E3A4F\"")
                + "<style:style style:name=\"H3\" style:family=\"paragraph\"><style:paragraph-properties fo:margin-top=\"0.25cm\"><style:tab-stops><style:tab-stop style:position=\"17cm\" style:type=\"right\"/></style:tab-stops></style:paragraph-properties><style:text-properties fo:font-size=\"11pt\" fo:font-weight=\"bold\" fo:color=\"#2E3A4F\"/></style:style>"
                + ps("Meta", "", "fo:font-size=\"9pt\" fo:font-style=\"italic\" fo:color=\"#666666\"") + ps("LI", "fo:margin-bottom=\"0.08cm\"", "fo:font-size=\"10.5pt\"")
                + "<style:style style:name=\"B\" style:family=\"text\"><style:text-properties fo:font-weight=\"bold\"/></style:style><style:style style:name=\"Gray\" style:family=\"text\"><style:text-properties fo:font-weight=\"normal\" fo:font-size=\"9pt\" fo:color=\"#555555\"/></style:style>"
                + "<text:list-style style:name=\"L1\"><text:list-level-style-bullet text:level=\"1\" text:bullet-char=\"•\"><style:list-level-properties text:list-level-position-and-space-mode=\"label-alignment\"><style:list-level-label-alignment text:label-followed-by=\"listtab\" text:list-tab-stop-position=\"0.6cm\" fo:text-indent=\"-0.4cm\" fo:margin-left=\"0.6cm\"/></style:list-level-properties></text:list-level-style-bullet></text:list-style>";
        String content = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><office:document-content " + NS + " office:version=\"1.3\"><office:automatic-styles>" + styles
                + "</office:automatic-styles><office:body><office:text>" + body + "</office:text></office:body></office:document-content>";
        String st = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><office:document-styles " + NS + " office:version=\"1.3\"><office:font-face-decls/><office:styles><style:default-style style:family=\"paragraph\"><style:text-properties style:font-name=\"Calibri\" fo:font-family=\"Calibri, Carlito, Arial, sans-serif\" fo:font-size=\"10.5pt\"/></style:default-style></office:styles>"
                + "<office:automatic-styles><style:page-layout style:name=\"pm1\"><style:page-layout-properties fo:page-width=\"21cm\" fo:page-height=\"29.7cm\" fo:margin-top=\"1.7cm\" fo:margin-bottom=\"1.7cm\" fo:margin-left=\"2cm\" fo:margin-right=\"2cm\"/></style:page-layout></office:automatic-styles><office:master-styles><style:master-page style:name=\"Standard\" style:page-layout-name=\"pm1\"/></office:master-styles></office:document-styles>";
        String manifest = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><manifest:manifest xmlns:manifest=\"urn:oasis:names:tc:opendocument:xmlns:manifest:1.0\" manifest:version=\"1.3\"><manifest:file-entry manifest:full-path=\"/\" manifest:media-type=\"application/vnd.oasis.opendocument.text\"/><manifest:file-entry manifest:full-path=\"content.xml\" manifest:media-type=\"text/xml\"/><manifest:file-entry manifest:full-path=\"styles.xml\" manifest:media-type=\"text/xml\"/></manifest:manifest>";
        return new Zip().stored("mimetype", "application/vnd.oasis.opendocument.text").add("content.xml", content).add("styles.xml", st)
                .add("META-INF/manifest.xml", manifest).bytes();
    }

    private static String ps(String n, String p, String t) {
        return "<style:style style:name=\"" + n + "\" style:family=\"paragraph\"><style:paragraph-properties " + p + "/><style:text-properties " + t + "/></style:style>";
    }

    private static String spans(String md) {
        StringBuilder sb = new StringBuilder();
        String[] parts = md.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            sb.append(i % 2 == 1 ? "<text:span text:style-name=\"B\">" + Zip.xml(parts[i]) + "</text:span>" : Zip.xml(parts[i]));
        }
        return sb.toString();
    }
}
