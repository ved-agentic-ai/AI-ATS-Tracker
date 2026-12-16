// =====================================================================
// Improve panel (CV and cover letter)
// =====================================================================
function improveKey(kind) { return kind === "letter" ? "improveL" : "improve"; }
async function suggestImprovements(j, kind) {
  const sc = scoreOf(j, kind); if (!sc) return;
  const a = sc.a, missing = a.hardMiss.concat(a.softMiss, a.genMiss);
  const doc = kind === "letter" ? letterText(j.letter) : cvText(j.cv);
  const ctl = new AbortController(); S.ui.busy = { key: "sugg:" + kind + ":" + j.id, ctl }; renderView();
  try {
    const r = await AI.json(withKB("Review this " + kindName(kind) + " against the job posting like an ATS expert and a recruiter. " + TRUTH + (kind === "letter" ? " A cover letter should use the posting’s key terms naturally in sentences, never as a list." : "") +
      "\n\nKeywords the ATS scanner reports as missing: " + (missing.join(", ") || "none") + ".\n\nReply with only JSON:\n{\"suggestions\":[{\"title\":\"short change\",\"detail\":\"exactly what to change and where\",\"evidence\":\"which CV line or project note proves it, or empty\"}],\"canAdd\":[\"missing keywords the candidate can honestly add because the evidence exists\"],\"cannotAdd\":[\"missing keywords with no evidence — do not add\"]}\nGive 3–7 suggestions, the ones that raise the score most first.\n\nJob posting:\n\"\"\"\n" + (j.description || "").slice(0, 20000) + "\n\"\"\"\n\n" + (kind === "letter" ? "Cover letter" : "CV") + ":\n\"\"\"\n" + doc + "\n\"\"\"" + (kind === "letter" ? "\n\nCandidate CV:\n\"\"\"\n" + cvText(j.cv) + "\n\"\"\"" : ""), (j.description || "") + " " + missing.join(" "), 10), { signal: ctl.signal });
    j[improveKey(kind)] = { at: Date.now(), suggestions: (r.suggestions || []).map(s => ({ title: String(s.title || ""), detail: String(s.detail || ""), evidence: String(s.evidence || "") })), canAdd: (r.canAdd || []).map(String), cannotAdd: (r.cannotAdd || []).map(String) };
    saveJob(j);
  } catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
async function reviseLetter(j, instruction, signal) {
  const res = await AI.json(letterPrompt(Object.assign({}, S.master, { cv: j.cv, styleLetter: (j.letter.paragraphs || []).join("\n\n") }), j.description || "", "Revise the current letter (shown as the example) with this change: " + instruction), { signal, modelTier: "default" });
  if (!res || !Array.isArray(res.paragraphs)) throw { code: "invalid_json" };
  const nl = letterFrom(res); nl.date = j.letter.date || nl.date; return nl;
}
async function applyImprovement(j, kind, instruction, key, label) {
  const before = (scoreOf(j, kind) || {}).score;
  const ctl = new AbortController(); S.ui.busy = { key, ctl }; renderView();
  try {
    if (kind === "letter") {
      const nl = await reviseLetter(j, instruction, ctl.signal);
      S.ui.prevDoc = { kind, data: clone(j.letter), score: before }; j.letter = nl;
    } else {
      const res = await AI.json(cvPrompt({ cv: j.cv }, j.description || "", instruction), { signal: ctl.signal });
      S.ui.prevDoc = { kind, data: clone(j.cv), score: before }; j.cv = mergeCV(j.cv, res);
    }
    logScore(j, kind, before, label); saveJob(j);
    const after = (scoreOf(j, kind) || {}).score;
    toast(`${kindName(kind)[0].toUpperCase() + kindName(kind).slice(1)} ATS score ${before} → ${after}.`);
  } catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
function scoreHistory(j, kind) {
  const L = (j.scoreLog || []).filter(x => x.kind === kind);
  if (!L.length) return null;
  const last = L[L.length - 1], first = L[0];
  const fresh = S.ui.flash && S.ui.flash.jobId === j.id && S.ui.flash.kind === kind && Date.now() - S.ui.flash.at < 4000;
  return h("div", { class: "score-change" + (fresh ? " fresh" : "") },
    h("div", { class: "sc-row" },
      h("div", { class: "sc-col" }, h("div", { class: "sc-lbl", text: "Before" }), h("div", { class: "sc-num muted-num", text: String(last.before) })),
      h("div", { class: "sc-arrow", "aria-hidden": "true", text: "→" }),
      h("div", { class: "sc-col" }, h("div", { class: "sc-lbl", text: "After" }), h("div", { class: "sc-num " + scoreClass(last.after), text: String(last.after) })),
      deltaChip(last.before, last.after),
      L.length > 1 ? h("div", { class: "sc-total muted small" }, "Since first change: ", h("strong", { text: first.before + " → " + last.after })) : null),
    h("div", { class: "sc-bars" },
      h("div", { class: "sc-bar" }, h("span", { class: "muted small", text: "Before" }), h("div", { class: "track" }, h("div", { class: "fill before", style: "width:" + last.before + "%" }))),
      h("div", { class: "sc-bar" }, h("span", { class: "muted small", text: "After" }), h("div", { class: "track" }, h("div", { class: "fill after " + scoreClass(last.after), style: "width:" + last.after + "%" })))),
    L.length > 1 ? h("details", { class: "sc-hist" }, h("summary", { text: `All ${L.length} changes` }),
      h("ol", null, L.slice().reverse().map(x => h("li", null, h("span", { class: "sc-h-n", text: x.before + " → " + x.after }), " ", deltaChip(x.before, x.after), " ", h("span", { class: "muted small", text: (x.label || "Change") + " · " + new Date(x.at).toLocaleString("en-GB", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" }) }))))) : null);
}
function improvePanel(j, kind) {
  kind = kind || "cv";
  const sc = scoreOf(j, kind);
  if (!sc) return h("div", { class: "panel improve" }, h("p", { class: "muted small", style: "margin:0", text: "Add the job posting text (Posting and match tab) to see the ATS score." }));
  const a = sc.a, I = j[improveKey(kind)], open = S.ui.improveOpen === kind;
  const kSug = "sugg:" + kind + ":" + j.id, kAuto = "auto:" + kind + ":" + j.id;
  const missing = a.hardMiss.concat(a.softMiss);
  const autoInstr = kind === "letter"
    ? "Raise the cover letter’s ATS keyword match for this posting: weave the posting’s exact key terms into the sentences wherever the CV or project notes truly support them, keep the same structure, voice and length."
    : "Raise the ATS score for this posting: work in the posting’s exact keywords wherever the CV or project notes truly support them, put the most relevant bullets and projects first, and keep the summary aligned to the role.";
  return h("div", { class: "panel improve" },
    h("div", { class: "imp-head" },
      ring(sc.score, 64, kind + ":" + j.id, kind === "letter" ? "Cover letter keyword match" : "ATS score"),
      h("div", { style: "flex:1;min-width:0" },
        h("div", { class: "imp-title" }, h("strong", { text: kind === "letter" ? "Cover letter ATS match" : "CV ATS score" }), h("span", { class: "muted small", text: " out of 100" })),
        h("div", { class: "muted small", text: missing.length ? "Missing: " + missing.slice(0, 6).join(", ") + (missing.length > 6 ? ` +${missing.length - 6} more` : "") : "Every skill the posting names is in your " + kindName(kind) + "." })),
      h("button", { class: "btn small" + (open ? "" : " primary"), "aria-expanded": String(open), onclick: () => { S.ui.improveOpen = open ? null : kind; renderView(); } }, open ? "Hide" : "Improve score")),
    scoreHistory(j, kind),
    open ? h("div", { class: "stack imp-body" },
      kind === "letter" ? h("p", { class: "muted small", style: "margin:0", text: "Letter score = how many of the posting’s skills and key terms the letter mentions. Scanners and recruiters both look for them." }) : null,
      AI.ready() ? h("div", { class: "actions" },
        isBusy(kAuto) ? [h("span", { class: "thinking", text: "Improving your " + kindName(kind) + "…" }), stopBtn()] :
          h("button", { class: "btn primary small", disabled: !!S.ui.busy, onclick: () => applyImprovement(j, kind, autoInstr + (I && I.canAdd.length ? " Keywords with evidence that can be added: " + I.canAdd.join(", ") + "." : "") + (I && I.cannotAdd.length ? " Do NOT add: " + I.cannotAdd.join(", ") + "." : ""), kAuto, "Improve score automatically") }, ibtn("wand", "Improve score automatically")),
        isBusy(kSug) ? [h("span", { class: "thinking", text: "Reviewing…" }), stopBtn()] : h("button", { class: "btn small", disabled: !!S.ui.busy, onclick: () => suggestImprovements(j, kind) }, ibtn("sparkle", I ? "Refresh suggestions" : "Get suggestions")),
        S.ui.prevDoc && S.ui.prevDoc.kind === kind && !S.ui.busy ? h("button", { class: "btn small", onclick: () => undoDoc(j, kind) }, ibtn("undo", "Undo last change")) : null)
        : h("p", { class: "muted small", text: "Connect an AI model in Settings for suggestions." }),
      (a.hardHit.length + a.softHit.length) ? h("div", null, h("div", { class: "mini-h", text: "Already matched" }), h("div", { class: "chips" }, a.hardHit.concat(a.softHit).map(k => h("span", { class: "chip hit", text: k })))) : null,
      I ? [
        I.canAdd.length ? h("div", null, h("div", { class: "mini-h", text: "Can be added truthfully" }), h("div", { class: "chips" }, I.canAdd.map(k => h("span", { class: "chip ok", text: k })))) : null,
        I.cannotAdd.length ? h("div", null, h("div", { class: "mini-h", text: "No evidence — left out on purpose" }), h("div", { class: "chips" }, I.cannotAdd.map(k => h("span", { class: "chip miss", text: k })))) : null,
        h("div", { class: "sugg-list" }, I.suggestions.map((sg, i) => h("div", { class: "sugg" },
          h("div", { class: "sugg-n", text: String(i + 1) }),
          h("div", null, h("strong", { text: sg.title }), h("div", { class: "small", text: sg.detail }), sg.evidence ? h("div", { class: "muted small", text: "Evidence: " + sg.evidence }) : null),
          isBusy("one:" + kind + ":" + j.id + ":" + i) ? h("span", { class: "thinking", text: "Applying…" }) : h("button", { class: "btn small", disabled: !!S.ui.busy || !AI.ready(), onclick: () => applyImprovement(j, kind, sg.title + ": " + sg.detail, "one:" + kind + ":" + j.id + ":" + i, sg.title) }, "Apply"))))] : null) : null);
}
function undoDoc(j, kind) {
  const p = S.ui.prevDoc; if (!p || p.kind !== kind) return;
  const before = (scoreOf(j, kind) || {}).score;
  const cur = kind === "cv" ? j.cv : j.letter;
  if (kind === "cv") j.cv = p.data; else j.letter = p.data;
  S.ui.prevDoc = { kind, data: cur, score: before };
  logScore(j, kind, before, "Undo"); saveJob(j); renderView();
}

