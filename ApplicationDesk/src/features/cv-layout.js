// ---------- CV page layout (F-CV-LAYOUT) ----------
// The PDF design moves a whole block (an experience entry, the skills table) to the next page when it does not fit,
// which can leave a big empty space at the bottom of a page and push the CV onto an extra page. Two layout options
// fix that without touching the words, stored on the CV itself (cv.layout) so preview and every export agree:
//   flow    - sections and entries may continue on the next page
//   compact - tighter top and bottom margins on continuation pages
// "Fit to N pages" tries the options from the smallest change upwards and keeps the first that fits; if even the
// tightest layout is too long, it says so and offers to shorten the content with Claude.

const LAYOUT_TRIES = [{}, { flow: true }, { flow: true, compact: true }];
const layoutOf = cv => (cv && cv.layout) || {};
const cleanLayout = l => { const o = {}; if (l && l.flow) o.flow = true; if (l && l.compact) o.compact = true; return o; };

async function cvPageCount(cv) {
  await loadScript(LIBS.jspdf);
  return DESK.cvPages(window.jspdf.jsPDF, cv, await pdfOpts("cv", cv));
}

// The smallest layout change that fits the CV on `pages` pages (or the tightest one, with fits = false).
async function planFit(cv, pages) {
  let last = null;
  for (const t of LAYOUT_TRIES) {
    const n = await cvPageCount(Object.assign({}, cv, { layout: t }));
    last = { layout: t, pages: n, fits: n <= pages };
    if (last.fits) return last;
  }
  return last;
}

function setCvLayout(j, layout, label) {
  const before = (scoreOf(j, "cv") || {}).score;
  S.ui.prevDoc = { kind: "cv", data: clone(j.cv), score: before };
  const l = cleanLayout(layout);
  if (Object.keys(l).length) j.cv.layout = l; else delete j.cv.layout;
  logScore(j, "cv", before, label || "Layout");
  saveJob(j);
}

// Fit the CV on `pages` pages. Returns a sentence describing what happened (also used as the chat reply).
async function fitCvToPages(j, pages, opts) {
  opts = opts || {};
  const before = await cvPageCount(j.cv);
  const plan = await planFit(j.cv, pages);
  if (plan.fits) {
    const same = JSON.stringify(cleanLayout(plan.layout)) === JSON.stringify(cleanLayout(layoutOf(j.cv)));
    if (!same) setCvLayout(j, plan.layout, "Fit to " + pages + " page" + (pages > 1 ? "s" : ""));
    return before <= pages && same ? "The CV already fits on " + pages + " page" + (pages > 1 ? "s" : "") + "."
      : "Done: the CV now fits on " + plan.pages + " page" + (plan.pages > 1 ? "s" : "") + " (was " + before + ")" + describeLayout(plan.layout) + ". The words are unchanged.";
  }
  setCvLayout(j, plan.layout, "Tighter layout");
  if (opts.shorten && AI.ready()) {
    const instr = "Shorten the CV so it fits on " + pages + " A4 page" + (pages > 1 ? "s" : "") + " (it is " + plan.pages + " now with the tightest layout): tighten the summary, merge or remove the least relevant bullets for this posting, and keep every fact true. Do not remove the most relevant experience or the skills this posting asks for.";
    const res = await AIService.json("cv.tailor", cvPrompt({ cv: j.cv }, postingWithDocs(j, 30000), instr), { signal: opts.signal });
    const keepLayout = clone(j.cv.layout);
    j.cv = mergeCV(j.cv, res); if (keepLayout) j.cv.layout = keepLayout;
    saveJob(j);
    const after = await cvPageCount(j.cv);
    return "The tightest layout still gave " + plan.pages + " pages, so I shortened the content: the CV is now " + after + " page" + (after > 1 ? "s" : "") + ". Check the changes in the CV tab (Undo is there).";
  }
  return "Even with the tightest layout the CV is " + plan.pages + " pages. Shorten the content to reach " + pages + ": ask in Chat (for example “shorten the CV to " + pages + " pages”) or use Revise.";
}
function describeLayout(l) {
  const p = [];
  if (l.flow) p.push("sections now continue on the next page instead of leaving gaps");
  if (l.compact) p.push("tighter page margins");
  return p.length ? ": " + p.join(" and ") : "";
}

// Panel in the CV tab: page count, the two options, and Fit to N pages.
function layoutPanel(j) {
  const l = layoutOf(j.cv), open = S.ui.layoutOpen;
  const busy = isBusy("fit:" + j.id);
  const target = S.ui.fitPages || 2;
  const toggle = (key, on) => { const nl = Object.assign({}, l); nl[key] = on; setCvLayout(j, nl, on ? "Layout: " + key : "Layout: " + key + " off"); renderView(); };
  const runFit = async () => {
    const ctl = new AbortController(); S.ui.busy = { key: "fit:" + j.id, ctl }; renderView();
    try { toast(await fitCvToPages(j, target, { shorten: false })); } catch (e) { const m = claudeErr(e); if (m) toast(m); }
    S.ui.busy = null; renderView();
  };
  return h("details", { class: "panel layout-panel", open: !!open, ontoggle: e => { S.ui.layoutOpen = e.target.open; } },
    h("summary", null, h("strong", { text: "Page layout" }), h("span", { class: "muted small", id: "cv-pages", text: S.ui.pageCount ? " · " + S.ui.pageCount + " page" + (S.ui.pageCount > 1 ? "s" : "") : "" }),
      l.flow || l.compact ? h("span", { class: "store-tag", text: [l.flow ? "no gaps" : "", l.compact ? "tight margins" : ""].filter(Boolean).join(" · ") }) : null),
    h("div", { class: "stack", style: "gap:8px;margin-top:10px" },
      h("label", { class: "check small" }, h("input", { type: "checkbox", checked: !!l.flow, onchange: e => toggle("flow", e.target.checked) }),
        " Let sections continue on the next page (removes big empty gaps at the bottom of a page)"),
      h("label", { class: "check small" }, h("input", { type: "checkbox", checked: !!l.compact, onchange: e => toggle("compact", e.target.checked) }),
        " Tighter top and bottom margins"),
      h("div", { class: "actions" },
        h("span", { class: "small", text: "Fit to" }),
        h("select", { "aria-label": "Pages", onchange: e => { S.ui.fitPages = +e.target.value; } }, [1, 2, 3].map(n => { const o = h("option", { value: String(n), text: n + " page" + (n > 1 ? "s" : "") }); if (n === target) o.selected = true; return o; })),
        busy ? h("span", { class: "thinking", text: "Fitting…" }) : h("button", { class: "btn small", onclick: runFit }, "Fit"),
        S.ui.prevDoc && S.ui.prevDoc.kind === "cv" && !S.ui.busy ? h("button", { class: "btn small", onclick: () => undoDoc(j, "cv") }, ibtn("undo", "Undo")) : null),
      h("p", { class: "muted small", style: "margin:0", text: "Layout changes don’t change any words. You can also ask in Chat, for example “page 2 has a big gap, fix it” or “fit the CV on 2 pages”." })));
}
