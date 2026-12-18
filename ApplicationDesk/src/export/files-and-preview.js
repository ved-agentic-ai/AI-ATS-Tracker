// ---------- files ----------
async function saveFile(filename, blob) {
  const dl = S.caps.downloads;
  if (dl) {
    try { await dl.save({ filename, data: blob }); }
    catch (e) {
      if (e && e.code === "declined") return;
      toast(e && e.code === "host_unavailable" ? "This app can’t save files. Open the page in a browser to download." : "The file couldn’t be saved. Try again.");
    }
    return;
  }
  const a = h("a", { href: URL.createObjectURL(blob), download: filename });
  document.body.append(a); a.click(); setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 4000);
}
const safeName = s => String(s || "").trim().replace(/[^\p{L}\p{N}]+/gu, "_").replace(/^_|_$/g, "");
// F-EXP-UNICODE: Unicode font files for the PDF, loaded once and only when a document needs them (see fonts/README.md).
let pdfFontsPromise = null;
function pdfFontBase() {
  const m = document.querySelector('meta[name="appdesk-server"]');
  return m ? "/fonts/" : new URL("fonts/", location.href).href;
}
function loadPdfFonts() {
  if (!pdfFontsPromise) {
    const b64 = buf => { const u = new Uint8Array(buf); let s = ""; for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode.apply(null, u.subarray(i, i + 0x8000)); return btoa(s); };
    const get = f => fetch(pdfFontBase() + f).then(r => { if (!r.ok) throw new Error(f + " " + r.status); return r.arrayBuffer(); }).then(b64);
    pdfFontsPromise = Promise.all(["LiberationSans-Regular.ttf", "LiberationSans-Bold.ttf", "LiberationSans-Italic.ttf"].map(get))
      .then(([regular, bold, italic]) => ({ regular, bold, italic }))
      .catch(e => { pdfFontsPromise = null; console.warn("PDF fonts unavailable; special characters fall back to the closest letter.", e); return null; });
  }
  return pdfFontsPromise;
}
// Options for one PDF: fonts only if this CV / letter has characters the standard font lacks.
async function pdfOpts(kind, cv, letter) {
  const text = JSON.stringify(kind === "cv" ? cv : [cv && cv.name, cv && cv.title, cv && cv.contacts, letter]);
  if (!DESK.needsUnicode(text)) return {};
  const fonts = await loadPdfFonts();
  S.ui.pdfFontMissing = !fonts;
  return fonts ? { fonts } : {};
}
async function buildPdf(kind, cv, letter) {
  await loadScript(LIBS.jspdf);
  const opts = await pdfOpts(kind, cv, letter);
  return kind === "cv" ? DESK.renderCV(window.jspdf.jsPDF, cv, opts) : DESK.renderLetter(window.jspdf.jsPDF, cv, letter, opts);
}
async function downloadPdf(kind, job) {
  const cv = job ? job.cv : S.master.cv;
  try {
    const doc = await buildPdf(kind, cv, job ? job.letter : S.master.letter);
    const base = safeName(cv.name) || "CV";
    const name = kind === "cv" ? base + "_CV" : base + "_Cover_Letter";
    await saveFile(name + (job && job.company ? "_" + safeName(job.company) : "") + ".pdf", doc.output("blob"));
  } catch (e) { toast("The PDF couldn’t be made: the PDF library didn’t load. Check your connection and try again."); }
}

// Live PDF preview rendered with pdf.js
let previewTimer = null, previewSeq = 0;
function schedulePreview(delay) { clearTimeout(previewTimer); previewTimer = setTimeout(renderPreview, delay == null ? 450 : delay); }
async function renderPreview() {
  const all = document.querySelectorAll("#preview"); const box = all[all.length - 1]; if (!box) return;
  const kind = box.dataset.kind, job = activeJob();
  const isM = box.dataset.src === "master";
  const cv = isM ? S.master.cv : job && job.cv, letter = isM ? S.master.letter : job && job.letter;
  if (!cv) return;
  const seq = ++previewSeq;
  try {
    const doc = await buildPdf(kind, cv, letter);
    await loadScript(LIBS.pdfjs);
    try { await loadScript(LIBS.pdfworker); } catch (e) {}
    window.pdfjsLib.GlobalWorkerOptions.workerSrc = LIBS.pdfworker;
    const pdf = await window.pdfjsLib.getDocument({ data: new Uint8Array(doc.output("arraybuffer")) }).promise;
    if (seq !== previewSeq) return;
    const width = Math.max(280, box.clientWidth || 600), dpr = Math.min(window.devicePixelRatio || 1, 2);
    const pages = [];
    for (let i = 1; i <= pdf.numPages; i++) {
      const page = await pdf.getPage(i);
      const vp1 = page.getViewport({ scale: 1 });
      const vp = page.getViewport({ scale: (width / vp1.width) * dpr });
      const c = h("canvas", { class: "pdf-page", width: String(Math.floor(vp.width)), height: String(Math.floor(vp.height)), "aria-label": `Page ${i} of ${pdf.numPages}` });
      await page.render({ canvasContext: c.getContext("2d"), viewport: vp }).promise;
      pages.push(c);
    }
    if (seq !== previewSeq || !document.body.contains(box)) return;
    box.textContent = ""; pages.forEach(c => box.append(c));
    if (kind === "cv" && !isM) { S.ui.pageCount = pdf.numPages; const pc = $("#cv-pages"); if (pc) pc.textContent = " · " + pdf.numPages + " page" + (pdf.numPages > 1 ? "s" : ""); }
  } catch (e) {
    if (seq === previewSeq) { box.textContent = ""; box.append(h("p", { class: "muted small", text: "The preview couldn’t load. You can still download the PDF." })); }
  }
}

