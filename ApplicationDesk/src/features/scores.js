// =====================================================================
// ATS scores for CV and cover letter, with a before → after log
// =====================================================================
function letterText(L) { return L ? [L.re, L.salutation].concat(L.paragraphs || []).map(stripMd).join("\n") : ""; }
function scoreOf(j, kind) {
  if (!j || !(j.description || "").trim()) return null;
  if (kind === "letter") {
    const a = analyzeATS(letterText(j.letter), postingForATS(j));
    return a ? { score: a.keywordScore, a } : null;
  }
  const a = analyzeATS(cvText(j.cv), postingForATS(j));
  return a ? { score: a.overallScore, a } : null;
}
function logScore(j, kind, before, label) {
  const now = scoreOf(j, kind); if (!now || before == null) return;
  j.scoreLog = (j.scoreLog || []).concat({ kind, before, after: now.score, label: String(label || "").slice(0, 90), at: Date.now() }).slice(-30);
  S.ui.flash = { jobId: j.id, kind, at: Date.now() };
}
const kindName = k => k === "letter" ? "cover letter" : "CV";

// Ring gauge (SVG) — the number animates in from the previous value
const ringMemory = {};
function ring(score, size, key, label) {
  const ns = "http://www.w3.org/2000/svg", r = size / 2 - 5, C = 2 * Math.PI * r;
  const cls = scoreClass(score);
  const s = document.createElementNS(ns, "svg");
  s.setAttribute("viewBox", `0 0 ${size} ${size}`); s.setAttribute("width", size); s.setAttribute("height", size); s.setAttribute("class", "ring " + cls);
  s.setAttribute("role", "img"); s.setAttribute("aria-label", (label || "Score") + " " + score + " out of 100");
  const bg = document.createElementNS(ns, "circle"); bg.setAttribute("cx", size / 2); bg.setAttribute("cy", size / 2); bg.setAttribute("r", r); bg.setAttribute("class", "ring-bg");
  const fg = document.createElementNS(ns, "circle"); fg.setAttribute("cx", size / 2); fg.setAttribute("cy", size / 2); fg.setAttribute("r", r); fg.setAttribute("class", "ring-fg");
  fg.setAttribute("stroke-dasharray", C.toFixed(1)); fg.setAttribute("transform", `rotate(-90 ${size / 2} ${size / 2})`);
  const t = document.createElementNS(ns, "text"); t.setAttribute("x", "50%"); t.setAttribute("y", "50%"); t.setAttribute("dominant-baseline", "central"); t.setAttribute("text-anchor", "middle"); t.setAttribute("class", "ring-txt"); t.setAttribute("font-size", Math.round(size * 0.32));
  s.append(bg, fg, t);
  const from = key && ringMemory[key] != null ? ringMemory[key] : 0;
  if (key) ringMemory[key] = score;
  const set = v => { fg.setAttribute("stroke-dashoffset", (C * (1 - v / 100)).toFixed(1)); t.textContent = String(Math.round(v)); };
  set(from);
  if (from !== score && !matchMedia("(prefers-reduced-motion: reduce)").matches) {
    const t0 = performance.now(), dur = 700;
    const step = now => { const p = Math.min(1, (now - t0) / dur), e = 1 - Math.pow(1 - p, 3); set(from + (score - from) * e); if (p < 1) requestAnimationFrame(step); };
    requestAnimationFrame(step);
  } else set(score);
  return s;
}
function deltaChip(before, after) {
  const d = after - before;
  return h("span", { class: "delta " + (d > 0 ? "up" : d < 0 ? "down" : "same"), text: d > 0 ? "+" + d : d < 0 ? String(d) : "±0" });
}

