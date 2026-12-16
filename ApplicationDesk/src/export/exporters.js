const stripMd = s => String(s || "").replace(/\*\*/g, "");
function blocksToText(B) {
  const out = [];
  B.forEach(b => {
    if (b.t === "name") out.push(stripMd(b.text).toUpperCase());
    else if (b.t === "h") out.push("", stripMd(b.text).toUpperCase(), "-".repeat(Math.min(60, b.text.length)));
    else if (b.t === "h3") out.push("", stripMd(b.text) + (b.right ? " | " + b.right : ""));
    else if (b.t === "li") out.push("- " + stripMd(b.text));
    else if (b.t === "gap") out.push("");
    else out.push(stripMd(b.text));
  });
  return out.join("\r\n").replace(/(\r\n){3,}/g, "\r\n\r\n") + "\r\n";
}
const mdRuns = s => String(s || "").split("**").map((t, i) => ({ t, b: i % 2 === 1 })).filter(r => r.t);
function blocksToDocx(D, B) {
  const { Document, Paragraph, TextRun, BorderStyle, TabStopType } = D;
  const NAVY = "2E3A4F", TEAL = "4A9B9C";
  const runs = (s, o) => mdRuns(s).map(r => new TextRun(Object.assign({ text: r.t, bold: r.b, size: 21 }, o || {})));
  const kids = [];
  B.forEach(b => {
    if (b.t === "name") kids.push(new Paragraph({ children: [new TextRun({ text: b.text, size: 40, color: NAVY })] }));
    else if (b.t === "sub") kids.push(new Paragraph({ spacing: { after: 40 }, children: [new TextRun({ text: b.text, size: 24, color: TEAL })] }));
    else if (b.t === "contact") kids.push(new Paragraph({ spacing: { after: 120 }, children: [new TextRun({ text: b.text, size: 18, color: "444444" })] }));
    else if (b.t === "h") kids.push(new Paragraph({ spacing: { before: 240, after: 80 }, border: { bottom: { style: BorderStyle.SINGLE, size: 6, color: TEAL, space: 2 } }, children: [new TextRun({ text: b.text.toUpperCase(), bold: true, size: 24, color: NAVY })] }));
    else if (b.t === "h3") kids.push(new Paragraph({ spacing: { before: 140 }, tabStops: [{ type: TabStopType.RIGHT, position: 9638 }], children: [new TextRun({ text: b.text, bold: true, size: 22, color: NAVY })].concat(b.right ? [new TextRun({ text: "\t" + b.right, size: 18, color: "555555" })] : []) }));
    else if (b.t === "meta") kids.push(new Paragraph({ children: [new TextRun({ text: b.text, italics: true, size: 18, color: "666666" })] }));
    else if (b.t === "li") kids.push(new Paragraph({ bullet: { level: 0 }, spacing: { after: 40 }, children: runs(b.text) }));
    else if (b.t === "gap") kids.push(new Paragraph({ children: [] }));
    else kids.push(new Paragraph({ spacing: { after: 100 }, children: runs(b.text) }));
  });
  return new Document({ creator: "Application Desk", styles: { default: { document: { run: { font: "Calibri" } } } },
    sections: [{ properties: { page: { size: { width: 11906, height: 16838 }, margin: { top: 964, bottom: 964, left: 1134, right: 1134 } } }, children: kids }] });
}
const xmlEsc = s => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
function odtSpans(s) { return mdRuns(s).map(r => r.b ? `<text:span text:style-name="B">${xmlEsc(r.t)}</text:span>` : xmlEsc(r.t)).join(""); }
async function blocksToOdt(JSZip, B) {
  let body = "", inList = false;
  const closeList = () => { if (inList) { body += "</text:list>"; inList = false; } };
  B.forEach(b => {
    if (b.t === "li") { if (!inList) { body += '<text:list text:style-name="L1">'; inList = true; } body += `<text:list-item><text:p text:style-name="LI">${odtSpans(b.text)}</text:p></text:list-item>`; return; }
    closeList();
    const st = { name: "Name", sub: "Sub", contact: "Contact", h: "H", h3: "H3", meta: "Meta", gap: "P", p: "P" }[b.t] || "P";
    if (b.t === "h") body += `<text:h text:style-name="H" text:outline-level="1">${xmlEsc(b.text.toUpperCase())}</text:h>`;
    else if (b.t === "h3") body += `<text:p text:style-name="H3">${xmlEsc(b.text)}${b.right ? '<text:tab/><text:span text:style-name="Gray">' + xmlEsc(b.right) + "</text:span>" : ""}</text:p>`;
    else body += `<text:p text:style-name="${st}">${b.t === "gap" ? "" : odtSpans(b.text)}</text:p>`;
  });
  closeList();
  const ns = 'xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0" xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0" xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0" xmlns:svg="urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0"';
  const ps = (n, p, t) => `<style:style style:name="${n}" style:family="paragraph"><style:paragraph-properties ${p || ""}/><style:text-properties ${t || ""}/></style:style>`;
  const styles = ps("P", 'fo:margin-bottom="0.12cm"', 'fo:font-size="10.5pt"') + ps("Name", "", 'fo:font-size="22pt" fo:color="#2E3A4F"') + ps("Sub", "", 'fo:font-size="12pt" fo:color="#4A9B9C"') + ps("Contact", 'fo:margin-bottom="0.3cm"', 'fo:font-size="9pt" fo:color="#444444"') +
    ps("H", 'fo:margin-top="0.4cm" fo:margin-bottom="0.15cm" fo:border-bottom="0.5pt solid #4A9B9C" fo:padding-bottom="0.05cm"', 'fo:font-size="12pt" fo:font-weight="bold" fo:color="#2E3A4F"') +
    `<style:style style:name="H3" style:family="paragraph"><style:paragraph-properties fo:margin-top="0.25cm"><style:tab-stops><style:tab-stop style:position="17cm" style:type="right"/></style:tab-stops></style:paragraph-properties><style:text-properties fo:font-size="11pt" fo:font-weight="bold" fo:color="#2E3A4F"/></style:style>` +
    ps("Meta", "", 'fo:font-size="9pt" fo:font-style="italic" fo:color="#666666"') + ps("LI", 'fo:margin-bottom="0.08cm"', 'fo:font-size="10.5pt"') +
    '<style:style style:name="B" style:family="text"><style:text-properties fo:font-weight="bold"/></style:style><style:style style:name="Gray" style:family="text"><style:text-properties fo:font-weight="normal" fo:font-size="9pt" fo:color="#555555"/></style:style>' +
    '<text:list-style style:name="L1"><text:list-level-style-bullet text:level="1" text:bullet-char="•"><style:list-level-properties text:list-level-position-and-space-mode="label-alignment"><style:list-level-label-alignment text:label-followed-by="listtab" text:list-tab-stop-position="0.6cm" fo:text-indent="-0.4cm" fo:margin-left="0.6cm"/></style:list-level-properties></text:list-level-style-bullet></text:list-style>';
  const content = `<?xml version="1.0" encoding="UTF-8"?><office:document-content ${ns} office:version="1.3"><office:automatic-styles>${styles}</office:automatic-styles><office:body><office:text>${body}</office:text></office:body></office:document-content>`;
  const st = `<?xml version="1.0" encoding="UTF-8"?><office:document-styles ${ns} office:version="1.3"><office:font-face-decls/><office:styles><style:default-style style:family="paragraph"><style:text-properties style:font-name="Calibri" fo:font-family="Calibri, Carlito, Arial, sans-serif" fo:font-size="10.5pt"/></style:default-style></office:styles><office:automatic-styles><style:page-layout style:name="pm1"><style:page-layout-properties fo:page-width="21cm" fo:page-height="29.7cm" fo:margin-top="1.7cm" fo:margin-bottom="1.7cm" fo:margin-left="2cm" fo:margin-right="2cm"/></style:page-layout></office:automatic-styles><office:master-styles><style:master-page style:name="Standard" style:page-layout-name="pm1"/></office:master-styles></office:document-styles>`;
  const manifest = `<?xml version="1.0" encoding="UTF-8"?><manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.3"><manifest:file-entry manifest:full-path="/" manifest:media-type="application/vnd.oasis.opendocument.text"/><manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/><manifest:file-entry manifest:full-path="styles.xml" manifest:media-type="text/xml"/></manifest:manifest>`;
  const z = new JSZip();
  z.file("mimetype", "application/vnd.oasis.opendocument.text", { compression: "STORE" });
  z.file("content.xml", content); z.file("styles.xml", st); z.file("META-INF/manifest.xml", manifest);
  return z.generateAsync({ type: "blob", mimeType: "application/vnd.oasis.opendocument.text", compression: "DEFLATE" });
}


