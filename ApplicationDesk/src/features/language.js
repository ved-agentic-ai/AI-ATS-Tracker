// =====================================================================
// Posting language: detect, translate to English, use English for ATS
// =====================================================================
const EN_WORDS = new Set("the and of to in for with you we our will your are is be as on an or a this that have experience team work skills role".split(" "));
function englishRatio(text) {
  const w = String(text || "").toLowerCase().match(/\p{L}+/gu) || [];
  if (w.length < 15) return 1;
  return w.filter(x => EN_WORDS.has(x)).length / w.length;
}
const looksEnglish = t => englishRatio(t) >= 0.07;
const postingForATS = j => (j && j.postingEn && j.postLang && j.postLang.toLowerCase() !== "english") ? j.postingEn : (j && j.description) || "";
const LANG_NOTE = " The job posting may be written in any language (Swedish, Norwegian, Finnish, German, …): read it fully in its own language, but write your answer in English.";
async function translatePosting(text, signal) {
  const r = await AI.json("Identify the language of this job posting and translate it faithfully into English. Keep the structure, headings, bullet points, company and product names, and every requirement; translate nothing away and add nothing.\n\nReply with only JSON:\n{\"language\":\"name of the posting’s language in English, e.g. Swedish\",\"english\":\"the full English translation (or the original text if it is already English)\"}\n\nJob posting:\n\"\"\"\n" + String(text).slice(0, 30000) + "\n\"\"\"", { signal });
  if (!r || typeof r.english !== "string") throw { code: "invalid_json" };
  return { language: String(r.language || "Unknown"), english: r.english.trim() };
}
async function translateJob(j) {
  if (!AI.ready()) { toast(claudeErr({ code: "no_ai" })); return; }
  const ctl = new AbortController(); S.ui.busy = { key: "tr:" + j.id, ctl }; renderView();
  try { const t = await translatePosting(j.description || "", ctl.signal); j.postLang = t.language; j.postingEn = t.language.toLowerCase() === "english" ? "" : t.english; saveJob(j); S.ui.postView = "en"; toast(t.language.toLowerCase() === "english" ? "The posting is already in English." : "Translated from " + t.language + "."); }
  catch (e) { const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
function postingPanel(j, a) {
  const foreign = j.postLang && j.postLang.toLowerCase() !== "english" && j.postingEn;
  const needs = !foreign && !looksEnglish(j.description || "");
  const view = foreign ? (S.ui.postView || "en") : "orig";
  const head = h("div", { class: "post-head" },
    h("h2", { text: "The posting", style: "margin:0" }),
    foreign ? h("span", { class: "lang-badge", text: j.postLang + " → English" }) : null,
    foreign ? h("div", { class: "seg", role: "group", "aria-label": "Which text" }, [["en", "English"], ["orig", "Original"], ["both", "Side by side"]].map(([v, l]) => h("button", { "aria-pressed": String(view === v), onclick: () => { S.ui.postView = v; renderView(); } }, l))) : null);
  const parts = [head];
  if (needs) parts.push(h("div", { class: "notice info", style: "margin:0" }, "This posting doesn’t look like it’s in English. ",
    isBusy("tr:" + j.id) ? h("span", { class: "thinking", text: "Translating…" }) : h("button", { class: "btn small", disabled: !AI.ready(), onclick: () => translateJob(j) }, "Translate to English")));
  if (a) parts.push(h("div", { class: "legend" }, h("span", { class: "l-hit", text: "In this CV" }), h("span", { class: "l-miss", text: "Not in this CV" }), foreign ? h("span", { class: "muted", text: "Keywords are matched on the English text" }) : null));
  if (view === "both") parts.push(h("div", { class: "post-both" },
    h("div", null, h("div", { class: "mini-h", text: "English" }), a ? highlightPosting(j.postingEn, a) : h("div", { class: "posting", text: j.postingEn })),
    h("div", null, h("div", { class: "mini-h", text: j.postLang + " (original)" }), h("div", { class: "posting", text: j.description }))));
  else if (view === "en") parts.push(a ? highlightPosting(j.postingEn, a) : h("div", { class: "posting", text: j.postingEn }));
  else parts.push(a && !foreign ? highlightPosting(j.description, a) : h("div", { class: "posting", text: j.description || "No posting text saved." }));
  if (foreign) parts.push(h("div", { class: "actions" }, isBusy("tr:" + j.id) ? h("span", { class: "thinking", text: "Translating…" }) : h("button", { class: "btn small", disabled: !AI.ready(), onclick: () => translateJob(j) }, "Translate again")));
  return parts;
}

// Requirement-by-requirement checklist in the fit check
function reqChecklist(f) {
  const R = f.requirements || []; if (!R.length) return null;
  const must = R.filter(r => r.type !== "nice"), nice = R.filter(r => r.type === "nice");
  const met = arr => arr.filter(r => r.status === "met").length, part = arr => arr.filter(r => r.status === "partial").length;
  const row = r => h("li", { class: "req " + r.status },
    h("span", { class: "req-ic", "aria-hidden": "true", text: r.status === "met" ? "✓" : r.status === "partial" ? "◐" : "✕" }),
    h("div", null, h("div", null, h("strong", { text: r.requirement }), h("span", { class: "sr", text: " — " + r.status })), r.evidence ? h("div", { class: "muted small", text: r.evidence }) : null),
    h("span", { class: "req-st", text: r.status === "met" ? "Met" : r.status === "partial" ? "Partly" : "Missing" }));
  return h("div", { class: "panel req-panel" },
    h("h2", { text: "Every requirement in the posting" }),
    h("div", { class: "req-sum" },
      must.length ? h("div", { class: "req-card" }, h("div", { class: "stat-v", text: met(must) + " / " + must.length }), h("div", { class: "stat-l", text: "must-haves met" + (part(must) ? ", " + part(must) + " partly" : "") })) : null,
      nice.length ? h("div", { class: "req-card" }, h("div", { class: "stat-v", text: met(nice) + " / " + nice.length }), h("div", { class: "stat-l", text: "nice-to-haves met" + (part(nice) ? ", " + part(nice) + " partly" : "") })) : null),
    must.length ? [h("div", { class: "mini-h", text: "Must-have" }), h("ul", { class: "req-list" }, must.map(row))] : null,
    nice.length ? [h("div", { class: "mini-h", style: "margin-top:12px", text: "Nice to have" }), h("ul", { class: "req-list" }, nice.map(row))] : null);
}

