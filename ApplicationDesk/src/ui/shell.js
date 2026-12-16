// ---------- shell ----------
const brandSvg = () => {
  const ns = "http://www.w3.org/2000/svg", s = document.createElementNS(ns, "svg");
  s.setAttribute("width", "32"); s.setAttribute("height", "32"); s.setAttribute("viewBox", "0 0 32 32"); s.setAttribute("aria-hidden", "true"); s.setAttribute("class", "brand-mark");
  s.innerHTML = '<defs><linearGradient id="bg-g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" style="stop-color:var(--teal)"/><stop offset="1" style="stop-color:var(--navy)"/></linearGradient></defs><rect width="32" height="32" rx="9" fill="url(#bg-g)"/><path d="M10 8.5h8l4 4V22a1.5 1.5 0 0 1-1.5 1.5h-10.5A1.5 1.5 0 0 1 8.5 22V10A1.5 1.5 0 0 1 10 8.5z" fill="#fff" fill-opacity=".95"/><path d="M12 15.5h6M12 18.5h4" style="stroke:var(--navy)" stroke-width="1.6" stroke-linecap="round"/><path d="M23.5 5.5l.9 2.3 2.3.9-2.3.9-.9 2.3-.9-2.3-2.3-.9 2.3-.9z" fill="#fff"/>';
  return s;
};
function jobScore(j) { if (!j || !(j.description || "").trim() || !j.cv) return null; const a = analyzeATS(DESK.cvToText(j.cv), postingForATS(j)); return a ? a.overallScore : null; }
function render() { renderRail(); renderView(); }
