// =====================================================================
// Preview and download (PDF, Word, OpenDocument, plain text)
// =====================================================================
function openExport(kind, job) { S.ui.exportOf = { kind, jobId: job ? job.id : null }; renderView(); }
async function exportAs(fmt, kind, job) {
  const cv = job ? job.cv : S.master.cv, L = job ? job.letter : S.master.letter;
  const base = (safeName(cv.name) || "CV") + (kind === "cv" ? "_CV" : "_Cover_Letter") + (job && job.company ? "_" + safeName(job.company) : "");
  const B = kind === "cv" ? cvBlocks(cv) : letterBlocks(cv, L);
  try {
    if (fmt === "pdf") return downloadPdf(kind, job);
    if (fmt === "txt") return saveFile(base + ".txt", new Blob([blocksToText(B)], { type: "text/plain;charset=utf-8" }));
    if (fmt === "docx") { await loadScript(LIBS.docx); return saveFile(base + ".docx", await window.docx.Packer.toBlob(blocksToDocx(window.docx, B))); }
    if (fmt === "odt") {
      if (S.caps.downloads) { toast("Claude’s viewer can’t save .odt files. Use the self-hosted app, or download Word and open it in LibreOffice."); return; }
      await loadScript(LIBS.jszip); return saveFile(base + ".odt", await blocksToOdt(window.JSZip, B));
    }
  } catch (e) { toast("The file couldn’t be made: a library didn’t load. Check your connection and try again."); }
}
function exportModal() {
  const x = S.ui.exportOf; if (!x) return null;
  const job = x.jobId ? S.jobs.find(j => j.id === x.jobId) : null;
  const close = () => { S.ui.exportOf = null; renderView(); };
  const kindName = x.kind === "cv" ? "CV" : "cover letter";
  const odtBlocked = !!S.caps.downloads;
  return h("div", { class: "modal-bg", onclick: e => { if (e.target === e.currentTarget) close(); } },
    h("div", { class: "modal", role: "dialog", "aria-modal": "true", "aria-label": "Preview and download" },
      h("div", { class: "modal-head" }, h("h2", { text: "Preview your " + kindName }), h("button", { class: "icon-btn", "aria-label": "Close", onclick: close }, "×")),
      h("div", { class: "modal-body" },
        h("div", { id: "preview", class: "pdf-preview", "data-kind": x.kind, "data-src": job ? "job" : "master" }, h("p", { class: "muted small", text: "Rendering preview…" })),
        h("div", { class: "dl-side" },
          h("p", { class: "small", style: "margin:0", text: "Check the preview, then pick a format." }),
          h("button", { class: "btn primary", onclick: () => exportAs("pdf", x.kind, job) }, "PDF (as shown)"),
          h("button", { class: "btn", onclick: () => exportAs("docx", x.kind, job) }, "Word (.docx)"),
          h("button", { class: "btn", disabled: odtBlocked, title: odtBlocked ? "Available in the self-hosted app" : null, onclick: () => exportAs("odt", x.kind, job) }, "OpenDocument (.odt)"),
          h("button", { class: "btn", onclick: () => exportAs("txt", x.kind, job) }, "Plain text (.txt)"),
          copyBtn(() => blocksToText(x.kind === "cv" ? cvBlocks(job ? job.cv : S.master.cv) : letterBlocks(job ? job.cv : S.master.cv, job ? job.letter : S.master.letter)), "Copy as text"),
          h("p", { class: "muted small", style: "margin:0", text: "Word, ODT and text use a single-column ATS-safe layout with standard headings, so applicant tracking systems read every line." + (odtBlocked ? " ODT can’t be saved from inside Claude; it works in the self-hosted app." : "") })))));
}

