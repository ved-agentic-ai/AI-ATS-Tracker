// ---------- Employer documents (F-JOB-DOCS) ----------
// Employers often send more than the posting: a role profile, a job description PDF, a company presentation, an
// interview brief. The user attaches them to an application (or to a new one before generating) and every AI step
// reads them as reference next to the posting: CV tailoring, cover letter, fit check and gap answers, replies,
// suggestions and chat. Only the extracted text is kept (no files), in the application document itself, so it
// syncs wherever the application syncs (Claude account, this browser, or the Application Desk service).
//
// One document can be marked "This is the job posting" (when the employer sent the description as a file): its
// text becomes the posting, and it is not repeated in the documents section. Unmarking puts back what the posting
// field held before, unless the user has edited the text since.
//
// The ATS score stays a keyword match against the posting, so scores are comparable across applications; a
// document the user marks "Count in ATS score" (a real job description, say) is added to the keyword source.

const EMPLOYER_DOCS = { maxFiles: 5, maxChars: 40000, accept: ".pdf,.docx,.txt,.md" };

const jobDocs = j => (j && Array.isArray(j.docs) ? j.docs.filter(d => d && typeof d.text === "string" && d.text.trim()) : []);

// Posting text plus the employer documents, within one character budget, for prompts. The posting keeps at least
// half of the budget; the documents share the rest evenly. A document identical to the posting is skipped.
function postingWithDocs(j, limit) {
  const base = String((j && j.description) || "");
  const docs = jobDocs(j).filter(d => !d.asPosting && d.text.trim() !== base.trim());
  if (!docs.length) return base.slice(0, limit);
  const head = "\n\nEMPLOYER DOCUMENTS (shared by the employer for this application; use them as reference together with the posting. They describe the employer and the role, not the candidate, so never present anything in them as the candidate's experience.)\n";
  const wrap = d => "\n--- Document: " + d.name + " ---\n";
  const fixed = head.length + docs.reduce((n, d) => n + wrap(d).length, 0);
  const docsWant = docs.reduce((n, d) => n + d.text.length, 0);
  const postingKeep = Math.min(base.length, Math.max(Math.floor(limit / 2), limit - fixed - docsWant));
  const per = Math.max(0, Math.floor((limit - postingKeep - fixed) / docs.length));
  return base.slice(0, postingKeep) + head + docs.map(d => wrap(d) + d.text.trim().slice(0, per)).join("\n");
}

// Text the ATS engine matches against: the posting (or its English translation) plus documents marked for ATS.
function atsDocsText(j) {
  return jobDocs(j).filter(d => d.ats && !d.asPosting).map(d => d.text).join("\n\n"); // the posting is counted already
}

async function attachEmployerDocs(target, files, onChange) {
  const list = Array.from(files || []);
  if (!list.length) return;
  target.docs = Array.isArray(target.docs) ? target.docs : [];
  for (const f of list) {
    if (target.docs.length >= EMPLOYER_DOCS.maxFiles) { toast("Up to " + EMPLOYER_DOCS.maxFiles + " documents per application."); break; }
    if (!/\.(pdf|docx|txt|md)$/i.test(f.name)) { toast(f.name + ": use PDF, Word (.docx), .txt or .md."); continue; }
    toast("Reading " + f.name + "…");
    try {
      const raw = String(await readFileText(f) || "").replace(/\r\n?/g, "\n").replace(/[ \t]+\n/g, "\n").replace(/\n{3,}/g, "\n\n").trim();
      if (!raw) { toast(f.name + " has no readable text (a scanned PDF?). Paste the text into the posting instead."); continue; }
      const text = raw.slice(0, EMPLOYER_DOCS.maxChars);
      target.docs.push({ id: "doc-" + uid(), name: f.name.slice(0, 120), chars: raw.length, text, ats: false, addedAt: Date.now() });
      toast(f.name + " attached" + (raw.length > text.length ? " (first " + EMPLOYER_DOCS.maxChars.toLocaleString() + " characters kept)" : "") + ".");
    } catch (e) { toast("Couldn’t read " + f.name + "."); }
  }
  onChange();
}

const postingDoc = target => (Array.isArray(target && target.docs) ? target.docs : []).find(d => d && d.asPosting) || null;

// Mark / unmark a document as the posting. `posting` reads and writes the posting text of the draft or the job.
function setDocAsPosting(target, d, on, posting) {
  const docs = target.docs || [];
  const current = postingDoc(target);
  if (on) {
    if (!current) target.postingBeforeDoc = posting.get();   // what was pasted before, to put back on unmark
    docs.forEach(x => { x.asPosting = x === d; });
    posting.set(d.text);
  } else {
    d.asPosting = false;
    if (posting.get().trim() === d.text.trim()) posting.set(target.postingBeforeDoc || "");
    delete target.postingBeforeDoc;
  }
}

// The documents panel: attach, see, use as the posting, mark for ATS, remove. `target` is a job, or the
// new-application draft; `onChange` saves and redraws; `opts.posting` = { get, set } for the posting text.
function employerDocsPanel(target, onChange, opts) {
  opts = opts || {};
  const docs = Array.isArray(target.docs) ? target.docs : [];
  const inputId = "edocs-" + (target.id || "draft");
  const input = h("input", { type: "file", id: inputId, class: "sr", multiple: true, accept: EMPLOYER_DOCS.accept, disabled: !!opts.disabled,
    onchange: e => { const fs = e.target.files; attachEmployerDocs(target, fs, onChange); e.target.value = ""; } });
  return h("div", { class: "edocs", "data-edocs": target.id || "draft" },
    h("div", { class: "edocs-head" },
      h("div", null, h("div", { class: "mini-h h-ic" }, icon("posting", 16), "Employer documents" + (docs.length ? " (" + docs.length + ")" : "")),
        h("div", { class: "muted small", text: "Role profile, job description PDF, company presentation… Claude uses them as reference for the CV, letter, fit check, replies and chat." })),
      h("label", { class: "btn small" + (opts.disabled ? " disabled" : ""), for: inputId }, ibtn("upload", "Attach documents")), input),
    docs.length ? h("ul", { class: "edocs-list" }, docs.map(d => {
      const edited = d.asPosting && opts.posting && opts.posting.get().trim() !== d.text.trim();
      return h("li", { class: "edoc" + (d.asPosting ? " is-posting" : ""), "data-doc": d.id },
        h("div", { class: "edoc-main" },
          h("strong", { text: d.name }),
          d.asPosting ? h("span", { class: "store-tag", text: edited ? "Job posting (edited)" : "Job posting" }) : h("span", { class: "store-tag ref", text: "Reference" }),
          h("span", { class: "muted small", text: " · " + (d.chars || d.text.length).toLocaleString() + " characters" + ((d.chars || 0) > d.text.length ? " (first " + d.text.length.toLocaleString() + " kept)" : "") })),
        h("p", { class: "muted small", style: "margin:0", text: d.asPosting
          ? "Used as the job posting: every step reads it as the posting itself, and the ATS score is measured against it."
          : "Used as reference next to the posting in every step." + (d.ats ? " Its keywords also count in the ATS score." : "") }),
        h("details", { class: "edoc-view" }, h("summary", { text: "View text" }), h("div", { class: "posting edoc-text", text: d.text })),
        h("div", { class: "edoc-actions" },
          opts.posting ? h("label", { class: "check small", title: "Use this document's text as the job posting (for a job description the employer sent as a file). Only one document can be the posting." },
            h("input", { type: "checkbox", checked: !!d.asPosting, disabled: !!opts.disabled, onchange: e => { setDocAsPosting(target, d, e.target.checked, opts.posting); onChange(); } }), " This is the job posting") : null,
          h("label", { class: "check small", title: d.asPosting ? "The posting is always in the ATS score" : "Add this document's keywords to the ATS score (use it for a real job description, not a company brochure)" },
            h("input", { type: "checkbox", checked: !!(d.ats || d.asPosting), disabled: !!opts.disabled || !!d.asPosting, onchange: e => { d.ats = e.target.checked; onChange(); } }), " Count in ATS score"),
          h("button", { class: "btn small ghost", disabled: !!opts.disabled, "aria-label": "Remove " + d.name,
            onclick: () => { if (d.asPosting && opts.posting) setDocAsPosting(target, d, false, opts.posting); target.docs = docs.filter(x => x.id !== d.id); onChange(); } }, "Remove")));
    })) : null);
}
