// ---------- Master CV ----------
function seedMasterLetter(m) {
  const paras = String((m && m.styleLetter) || "").split(/\n\s*\n/).map(x => x.trim()).filter(Boolean);
  return normLetter({ date: todayLong(), toLabel: "Hiring Team", toLine: "", re: "Re: Application for ", salutation: "Dear Hiring Team,", paragraphs: paras.length ? paras : [""], closing: "Sincerely," });
}
function viewMaster(main) {
  const m = S.master, isL = S.ui.mdoc === "letter";
  main.append(h("div", { class: "page-head" },
    h("div", null, h("h1", { text: isL ? "Master cover letter" : "Master CV" }), h("div", { class: "sub", text: isL ? "Your base cover letter. Claude copies its structure and voice for every new application, and you can download it as it is." : "The full, true version of your CV. Each new application starts from a copy of it, so changes here don’t touch applications you’ve already made." })),
    h("div", { class: "actions" },
      h("input", { type: "file", id: "import-file", accept: ".pdf,.docx,.txt,.md", class: "sr", onchange: e => { const f = e.target.files && e.target.files[0]; e.target.value = ""; if (f) importCV(f); } }),
      !isL && AI.ready() ? h("button", { class: "btn", onclick: () => $("#import-file").click() }, "Import from PDF or Word") : null,
      (isL ? (m.letter.paragraphs || []).some(x => x.trim()) : !cvEmpty(m.cv)) ? h("button", { class: "btn primary", onclick: () => openExport(isL ? "letter" : "cv", null) }, ibtn("download", "Preview and download")) : null)));
  main.append(h("div", { class: "seg big-seg", role: "tablist" }, [["cv", "CV", "cv"], ["letter", "Cover letter", "letter"]].map(([v, l, ic]) => h("button", { role: "tab", "aria-pressed": String((S.ui.mdoc || "cv") === v), onclick: () => { S.ui.mdoc = v; renderView(); } }, icon(ic, 16), h("span", { text: l })))));
  if (S.ui.importing && !isL) main.append(importPanel());
  if (isL) {
    main.append(h("div", { class: "split" },
      h("div", null,
        h("div", { class: "panel stack", style: "margin-bottom:14px" },
          h("label", { class: "field" }, "Facts Claude may use that aren’t in your CV", h("textarea", { rows: "3", value: m.letterFacts || "", placeholder: "e.g. Based in Stockholm. Notice period three months.", oninput: e => { m.letterFacts = e.target.value; saveMaster(); } })),
          h("p", { class: "muted small", style: "margin:0", text: "For each new application Claude writes a fresh letter in the same structure and voice as this one, using facts from your CV, your projects and these notes." })),
        letterEditor(null, m.letter, saveMaster)),
      h("div", { class: "preview-wrap" }, h("div", { id: "preview", class: "pdf-preview", "data-kind": "letter", "data-src": "master" }, h("p", { class: "muted small", text: "Rendering preview…" })))));
    return;
  }
  main.append(h("div", { class: "split" },
    h("div", null, cvEditor(m.cv, "mtab", () => { saveMaster(); schedulePreview(); })),
    h("div", { class: "preview-wrap" }, h("div", { id: "preview", class: "pdf-preview", "data-kind": "cv", "data-src": "master" }, h("p", { class: "muted small", text: "Rendering preview…" })))));
}
async function readFileText(file) {
  const name = file.name.toLowerCase();
  if (name.endsWith(".pdf")) {
    await loadScript(LIBS.pdfjs); try { await loadScript(LIBS.pdfworker); } catch (e) {}
    window.pdfjsLib.GlobalWorkerOptions.workerSrc = LIBS.pdfworker;
    const pdf = await window.pdfjsLib.getDocument({ data: new Uint8Array(await file.arrayBuffer()) }).promise;
    let out = "";
    for (let i = 1; i <= pdf.numPages; i++) {
      const c = await (await pdf.getPage(i)).getTextContent();
      let line = "", lastY = null;
      c.items.forEach(it => {
        const y = it.transform ? Math.round(it.transform[5]) : null;
        if (lastY !== null && y !== null && Math.abs(y - lastY) > 2) { out += line.trim() + "\n"; line = ""; }
        line += it.str + " "; lastY = y;
      });
      out += line.trim() + "\n\n";
    }
    return out;
  }
  if (name.endsWith(".docx")) { await loadScript(LIBS.mammoth); return (await window.mammoth.extractRawText({ arrayBuffer: await file.arrayBuffer() })).value || ""; }
  return file.text();
}
async function importCV(file) {
  S.ui.importing = { state: "busy", name: file.name }; renderView();
  try {
    const text = await readFileText(file);
    if (!text.trim()) throw { msg: "No text found in " + file.name + ". If it’s a scanned PDF, export it as Word first." };
    const shape = JSON.stringify({ name: "", title: "", contacts: [{ label: "Email", value: "" }], summary: "", experience: [{ role: "", company: "", dates: "", location: "", blurb: "one-line company description if present", bullets: ["**Label:** text"] }], liveProjects: { title: "", intro: "", tech: "", links: [""] }, projects: [{ name: "", client: "", tech: "", bullets: [""] }], skills: [{ category: "", items: "comma-separated" }], certifications: [{ name: "", issuer: "", date: "" }], education: [{ degree: "", school: "" }], languages: [{ name: "", level: "" }] });
    const res = await AI.json("Convert this CV text into JSON of exactly this shape:\n" + shape + "\n\nRules: copy the text faithfully; only fix broken line wraps. Use only what is in the text; leave fields empty or arrays empty when missing; set liveProjects to null if there is no such section. If a bullet starts with a short label followed by a colon, wrap the label and colon in ** like \"**Label:** text\". Reply with only the JSON.\n\nCV text:\n\"\"\"\n" + text.slice(0, 60000) + "\n\"\"\"", { modelTier: "default" });
    if (!res || typeof res !== "object") throw { code: "invalid_json" };
    S.ui.importing = { state: "review", cv: normCV(res), name: file.name };
  } catch (e) {
    S.ui.importing = { state: "error", msg: e && e.msg ? e.msg : (claudeErr(e) || "Import stopped.") };
  }
  renderView();
}
function importPanel() {
  const im = S.ui.importing;
  if (im.state === "busy") return h("div", { class: "review" }, h("span", { class: "thinking", text: "Reading " + im.name + " and sorting it into sections… this can take a minute." }));
  if (im.state === "error") return h("div", { class: "notice err" }, im.msg, " ", h("button", { class: "btn link", onclick: () => { S.ui.importing = null; renderView(); } }, "Dismiss"));
  const c = im.cv;
  return h("div", { class: "review" },
    h("h2", { text: "Imported from " + im.name }),
    h("p", { class: "muted small", text: `Found ${c.name || "no name"}, ${c.experience.length} roles, ${c.projects.length} projects and ${c.skills.length} skill categories. Replace your master CV with it? Applications you already made keep their own copies.` }),
    h("div", { class: "actions" },
      h("button", { class: "btn primary", onclick: () => { S.master.cv = c; S.ui.importing = null; saveMaster(); render(); toast("Master CV replaced."); } }, "Replace master CV"),
      h("button", { class: "btn", onclick: () => { S.ui.importing = null; renderView(); } }, "Cancel")));
}

