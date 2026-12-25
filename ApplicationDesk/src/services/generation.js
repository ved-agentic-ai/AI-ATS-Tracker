async function generateApplication() {
  const draftDocs = (S.ui.draft.docs || []).slice();
  // No posting pasted but the employer sent the description as a document: use the first document as the posting.
  if (!S.ui.draft.posting.trim() && draftDocs[0] && !postingDoc(S.ui.draft)) draftDocs[0].asPosting = true; // shown as "Job posting"
  const posting = S.ui.draft.posting.trim() || (draftDocs[0] ? draftDocs[0].text.trim() : "");
  if (!posting) { toast("Paste the job posting or attach the employer's documents first."); return; }
  const ctx = postingWithDocs({ description: posting, docs: draftDocs }, 30000); // posting + employer documents
  if (!AI.ready()) { toast("Claude isn’t connected. Open Settings to connect it."); return; }
  const ctl = new AbortController();
  S.ui.gen = { cv: "busy", letter: "busy", fit: "busy", ctl }; renderView();
  const opts = { signal: ctl.signal, modelTier: "default" };
  const pCV = AIService.json("cv.tailor", cvPrompt(S.master, ctx), opts).then(r => { S.ui.gen.cv = "done"; renderGenStatus(); return r; });
  const pL = AIService.json("letter.write", letterPrompt(S.master, ctx), opts).then(r => { S.ui.gen.letter = "done"; renderGenStatus(); return r; });
  const foreign = !looksEnglish(posting);
  if (foreign) S.ui.gen.tr = "busy";
  const pT = foreign ? translatePosting(posting, ctl.signal).then(r => { S.ui.gen.tr = "done"; renderGenStatus(); return r; }).catch(e => { if (e && e.code === "cancelled") throw e; S.ui.gen.tr = "done"; renderGenStatus(); return null; }) : Promise.resolve(null);
  const pF = AIService.json("fit.assess", fitPrompt(S.master.cv, postingWithDocs({ description: posting, docs: draftDocs }, 25000)), opts).then(r => { S.ui.gen.fit = "done"; renderGenStatus(); return normFit(r); }).catch(e => { if (e && e.code === "cancelled") throw e; S.ui.gen.fit = "done"; renderGenStatus(); return null; });
  try {
    const [rc, rl, rf, rt] = await Promise.all([pCV, pL, pF, pT]);
    if (!rl || !Array.isArray(rl.paragraphs)) throw { code: "invalid_json" };
    const job = {
      id: "job-" + uid(), kind: "job", status: "saved", createdAt: Date.now(),
      company: String(rl.company || "").trim(), role: String(rl.role || "").trim(), location: String(rl.location || "").trim(),
      hiringManager: String(rl.hiringManager || "").trim(), url: S.ui.draft.url.trim(), description: posting, notes: "", docs: clone(draftDocs),
      cv: mergeCV(S.master.cv, rc), letter: letterFrom(rl), fit: rf, replies: [], chat: [],
      prompts: { cv: promptRef("cv.tailor"), letter: promptRef("letter.write"), fit: promptRef("fit.assess"), translate: rt ? promptRef("posting.translate") : "" },
      postLang: rt ? rt.language : "English", postingEn: rt && rt.language.toLowerCase() !== "english" ? rt.english : ""
    };
    S.jobs.push(job); S.prefs.activeJobId = job.id; delete S.prefs.collapsed[folderKey(job)]; saveJob(job); savePrefs();
    S.ui.gen = null; S.ui.draft = { posting: "", url: "", docs: [] }; S.ui.tab = "cv";
    location.hash = "app"; render();
    toast("CV and cover letter ready. Read them through before sending.");
  } catch (e) {
    ctl.abort();
    const msg = claudeErr(e);
    S.ui.gen = msg ? { error: msg } : null; renderView();
  }
}
function renderGenStatus() {
  const g = S.ui.gen, el = $("#gen-status"); if (!el || !g) return;
  el.textContent = "";
  append(el, [
    h("div", { class: g.cv === "done" ? "step done" : "step thinking" }, g.cv === "done" ? "CV tailored" : "Tailoring your CV…"),
    h("div", { class: g.letter === "done" ? "step done" : "step thinking" }, g.letter === "done" ? "Cover letter written" : "Writing the cover letter…"),
    h("div", { class: g.fit === "done" ? "step done" : "step thinking" }, g.fit === "done" ? "Every requirement checked" : "Checking every requirement in the posting…"),
    g.tr ? h("div", { class: g.tr === "done" ? "step done" : "step thinking" }, g.tr === "done" ? "Posting translated to English" : "Translating the posting to English…") : null]);
}
async function reviseWithClaude(job, kind) {
  const text = S.ui.reviseText.trim(); if (!text || !AI.ready()) return;
  const ctl = new AbortController();
  const before = (scoreOf(job, kind) || {}).score;
  S.ui.revise = { kind, ctl }; renderView();
  try {
    if (kind === "cv") {
      const res = await AIService.json("cv.tailor", cvPrompt({ cv: job.cv }, postingWithDocs(job, 30000), text), { signal: ctl.signal, modelTier: "default" });
      S.ui.prevDoc = { kind, data: clone(job.cv) };
      job.cv = mergeCV(job.cv, res);
    } else {
      const res = await AIService.json("letter.write", letterPrompt(Object.assign({}, S.master, { cv: job.cv, styleLetter: (job.letter.paragraphs || []).join("\n\n") }), postingWithDocs(job, 30000), "Revise the current letter (shown as the example) with this change: " + text), { signal: ctl.signal, modelTier: "default" });
      if (!res || !Array.isArray(res.paragraphs)) throw { code: "invalid_json" };
      S.ui.prevDoc = { kind, data: clone(job.letter) };
      const nl = letterFrom(res); nl.date = job.letter.date || nl.date; job.letter = nl;
    }
    logScore(job, kind, before, "Revise: " + text); saveJob(job); S.ui.reviseText = "";
    const after = (scoreOf(job, kind) || {}).score;
    toast(before != null && after != null ? `Updated. ATS score ${before} → ${after}. Use Undo if you preferred the previous version.` : "Updated. Use Undo if you preferred the previous version.");
  } catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.revise = null; renderView();
}

