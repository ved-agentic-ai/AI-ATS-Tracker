// =====================================================================
// Fit check
// =====================================================================
function fitPrompt(cv, posting) {
  return withKB(renderPrompt("fit.assess", { truth: TRUTH, language_note: LANG_NOTE, notes: candidateNotes(), posting: posting.slice(0, 25000), cv: cvText(cv) }), posting, 8);
}
function normFit(r) {
  if (!r || typeof r !== "object") throw { code: "invalid_json" };
  return { verdict: String(r.verdict || "partial"), score: Math.max(0, Math.min(100, Math.round(+r.score || 0))), summary: String(r.summary || ""),
    fits: (r.fits || []).map(f => ({ point: String(f.point || f), evidence: String(f.evidence || "") })),
    gaps: (r.gaps || []).map(g => ({ point: String(g.point || g), severity: String(g.severity || "medium"), suggestion: String(g.suggestion || ""), answer: "" })),
    questions: (r.questions || []).map(String), dealbreakers: (r.dealbreakers || []).map(String), at: Date.now(), note: "",
    requirements: (r.requirements || []).map(x => ({ requirement: String(x.requirement || x), type: x.type === "nice" ? "nice" : "must", status: ["met", "partial", "missing"].includes(x.status) ? x.status : "partial", evidence: String(x.evidence || "") })) };
}
async function runFit(j) {
  if (!AI.ready()) { toast(claudeErr({ code: "no_ai" })); return; }
  const ctl = new AbortController();
  S.ui.busy = { key: "fit:" + j.id, ctl }; renderView();
  try { const old = j.fit; j.fit = normFit(await AIService.json("fit.assess", fitPrompt(j.cv, j.description || ""), { signal: ctl.signal })); if (old) j.fit.gaps.forEach(g => { const o = (old.gaps || []).find(x => x.point === g.point); if (o && o.answer) g.answer = o.answer; }); saveJob(j); }
  catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
async function suggestGapAnswer(j, gi) {
  const g = j.fit.gaps[gi]; if (!g || !AI.ready()) return;
  const key = "gap:" + j.id + ":" + gi, ctl = new AbortController();
  S.ui.busy = { key, ctl }; renderView();
  try {
    const prompt = renderPrompt("fit.gap-answer", { truth: TRUTH, gap: g.point, draft: g.answer || "(none)", posting: (j.description || "").slice(0, 12000), cv: cvText(j.cv) });
    const t = await AIService.text("fit.gap-answer", withKB(prompt, g.point + " " + (j.description || "").slice(0, 400), 6), { signal: ctl.signal });
    g.answer = t.trim(); saveJob(j);
  } catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
const isBusy = key => S.ui.busy && S.ui.busy.key === key;
const stopBtn = () => h("button", { class: "btn small", onclick: () => S.ui.busy && S.ui.busy.ctl.abort() }, "Stop");
function fitTab(main, j) {
  const f = j.fit, busy = isBusy("fit:" + j.id);
  if (!f) {
    main.append(h("div", { class: "empty" }, emptyArt("fit"), h("h2", { text: "Is this job a fit?" }), h("p", { text: "Claude goes through every requirement in the posting, checks it against this CV and your project notes, and lists what fits, what doesn’t and how to answer the gaps." }),
      busy ? h("div", { class: "actions" }, h("span", { class: "thinking", text: "Checking the fit…" }), stopBtn()) : h("button", { class: "btn primary", disabled: !AI.ready(), onclick: () => runFit(j) }, ibtn("fit", "Check fit"))));
    return;
  }
  const V = { strong: ["Strong fit", "hi"], good: ["Good fit", "hi"], partial: ["Partial fit", "mid"], weak: ["Weak fit", "lo"] }[f.verdict] || ["Fit", "mid"];
  main.append(h("div", { class: "fit-grid" },
    h("div", null,
      h("div", { class: "panel" },
        h("div", { class: "score-head" }, h("div", { class: "score-num " + V[1], text: String(f.score) }), h("div", null, h("div", { class: "score-lbl", text: V[0] }), h("div", { class: "muted small", text: "Checked " + new Date(f.at || Date.now()).toLocaleDateString("en-GB", { day: "numeric", month: "short" }) }))),
        h("p", { style: "margin:10px 0 0", text: f.summary }),
        f.dealbreakers.length ? h("div", { class: "notice warn", style: "margin:12px 0 0" }, h("strong", { text: "Check before applying: " }), f.dealbreakers.join("; ")) : null,
        h("div", { class: "actions", style: "margin-top:12px" }, busy ? [h("span", { class: "thinking", text: "Checking again…" }), stopBtn()] : h("button", { class: "btn small", disabled: !AI.ready(), onclick: () => runFit(j) }, "Check again"))),
      reqChecklist(f),
      h("div", { class: "panel" }, h("h2", { text: "What fits" }),
        h("ul", { class: "fit-list" }, f.fits.map(x => h("li", { class: "ok" }, h("strong", { text: x.point }), x.evidence ? h("div", { class: "muted small", text: x.evidence }) : null)))),
      f.questions.length ? h("div", { class: "panel" }, h("h2", { text: "Questions to ask them" }), h("ul", { class: "tips" }, f.questions.map(q => h("li", { text: q })))) : null,
      h("div", { class: "panel" }, h("label", { class: "field" }, "Your own notes on this fit", h("textarea", { rows: "3", value: f.note || "", placeholder: "e.g. Salary range, relocation thoughts, people to talk to", oninput: e => { f.note = e.target.value; saveJob(j); } })))),
    h("div", { class: "panel" }, h("h2", { text: "What doesn’t fit, and how to answer it" }),
      f.gaps.length ? h("div", { class: "stack" }, f.gaps.map((g, gi) => h("div", { class: "gap-card sev-" + g.severity },
        h("div", { class: "gap-head" }, h("strong", { text: g.point }), h("span", { class: "sev", text: g.severity })),
        g.suggestion ? h("div", { class: "muted small", text: g.suggestion }) : null,
        h("label", { class: "field" }, "Your answer", h("textarea", { rows: "4", value: g.answer || "", placeholder: "Write how you’d answer this if asked, or let Claude suggest it.", oninput: e => { g.answer = e.target.value; saveJob(j); } })),
        h("div", { class: "actions" }, isBusy("gap:" + j.id + ":" + gi) ? [h("span", { class: "thinking", text: "Writing…" }), stopBtn()] :
          h("button", { class: "btn small", disabled: !AI.ready() || !!S.ui.busy, onclick: () => suggestGapAnswer(j, gi) }, g.answer ? "Improve my answer" : "Suggest an answer"),
          g.answer ? copyBtn(() => g.answer) : null)))) : h("p", { class: "muted", text: "No gaps found." }))));
}
function copyBtn(get, label) {
  return h("button", { class: "btn small", onclick: async () => { try { await navigator.clipboard.writeText(get()); toast("Copied."); } catch (e) { toast("Select the text and copy it manually."); } } }, label || "Copy");
}

