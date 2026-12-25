# ADR-J010: PDF, DOCX and ODT exports written in plain Java

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

The browser app renders its PDF with jsPDF (standard Helvetica, its own layout code in `desk-pdf.js`) and its DOCX/ODT as zipped XML. The service must produce the same documents. Libraries such as OpenPDF, Apache PDFBox, Apache POI or ODF Toolkit would work, but each adds megabytes, its own CVE stream and a layout engine that would not match the browser's line breaks.

## Decision

Write a minimal PDF 1.4 writer (`PdfDocument`: the 14 standard fonts only, WinAnsi encoding, Flate-compressed content streams) and port `desk-pdf.js` line by line onto it (`DeskPdfRenderer`), using Helvetica widths extracted from jsPDF (`HelveticaMetrics`). DOCX and ODT are the same XML parts the browser writes, zipped by `Zip`. The JS build records an export golden that the Java tests compare against.

## Consequences

- Same wrapping and page breaks as the browser export; no dependency to patch; output checked with `qpdf --check`, `pdftotext` and LibreOffice while building.
- Standard fonts cover WinAnsi (Western European languages). Since 2.3.0, text with other characters (Polish, Czech, Greek, Cyrillic…) is rendered again with Liberation Sans embedded as a CID TrueType font (`TrueTypeFont` reads cmap and widths; the font file is embedded unchanged), still without a PDF library. Liberation Sans has Helvetica's widths, so layout is identical. The full font files are embedded (about 600 kB per PDF that needs them); subsetting would shrink that and is a possible later step.
- No images in the documents (the design has none today).
