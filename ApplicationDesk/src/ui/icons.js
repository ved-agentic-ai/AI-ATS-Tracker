// =====================================================================
// Icons, status summary, steps
// =====================================================================
// Duotone icon set: a soft tinted shape ("d") under crisp strokes ("l"). Hand-drawn on a 24px grid.
const ICONS = {
  new: '<rect class="d" x="3" y="3" width="18" height="18" rx="5.5"/><path class="l" d="M12 8v8M8 12h8"/>',
  apps: '<rect class="d" x="3" y="7" width="18" height="13" rx="3.5"/><path class="l" d="M8.5 7V5.6A1.6 1.6 0 0 1 10.1 4h3.8a1.6 1.6 0 0 1 1.6 1.6V7M3 12.5c5.5 2.2 12.5 2.2 18 0M12 12v2"/><rect class="l" x="3" y="7" width="18" height="13" rx="3.5"/>',
  replies: '<path class="d" d="M4 6.8A2.8 2.8 0 0 1 6.8 4h10.4A2.8 2.8 0 0 1 20 6.8v6.4a2.8 2.8 0 0 1-2.8 2.8H11l-4.6 3.8V16h0A2.4 2.4 0 0 1 4 13.6z"/><path class="l" d="M4 6.8A2.8 2.8 0 0 1 6.8 4h10.4A2.8 2.8 0 0 1 20 6.8v6.4a2.8 2.8 0 0 1-2.8 2.8H11l-4.6 3.8V16A2.4 2.4 0 0 1 4 13.6zM8.5 8.5h7M8.5 11.8h4.5"/>',
  history: '<circle class="d" cx="12" cy="12" r="8.5"/><path class="l" d="M3.5 12a8.5 8.5 0 1 0 2.5-6M3.5 4.5V8H7M12 7.5V12l3.2 2"/>',
  work: '<path class="d" d="M12 3.2 3.5 7.6 12 12l8.5-4.4z"/><path class="l" d="M12 3.2 3.5 7.6 12 12l8.5-4.4zM3.5 12 12 16.4l8.5-4.4M3.5 16.4 12 20.8l8.5-4.4"/>',
  master: '<path class="d" d="M7 3h7l5 5v11a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"/><path class="l" d="M7 3h7l5 5v11a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM14 3v3.5A1.5 1.5 0 0 0 15.5 8H19M9 13h6M9 16.5h4"/>',
  settings: '<circle class="d" cx="16" cy="7" r="2.6"/><circle class="d" cx="9" cy="17" r="2.6"/><path class="l" d="M4 7h9.4M18.6 7H20M4 17h2.4M11.6 17H20"/><circle class="l" cx="16" cy="7" r="2.6"/><circle class="l" cx="9" cy="17" r="2.6"/>',
  cv: '<rect class="d" x="4" y="3" width="16" height="18" rx="3"/><circle class="l" cx="9.5" cy="9" r="2.2"/><path class="l" d="M6.5 14c.6-1.6 1.7-2.4 3-2.4s2.4.8 3 2.4M14.5 8h2.5M14.5 11h2.5M7 17.5h10"/><rect class="l" x="4" y="3" width="16" height="18" rx="3"/>',
  letter: '<rect class="d" x="3" y="5" width="18" height="14" rx="3.5"/><path class="l" d="m4 7.5 6.6 5a2.4 2.4 0 0 0 2.8 0l6.6-5"/><rect class="l" x="3" y="5" width="18" height="14" rx="3.5"/>',
  fit: '<circle class="d" cx="12" cy="12" r="8.5"/><circle class="l" cx="12" cy="12" r="8.5"/><circle class="l" cx="12" cy="12" r="4.6"/><circle class="l f" cx="12" cy="12" r="1.3"/>',
  chat: '<path class="d" d="M11 3.5l1.7 4.6 4.6 1.7-4.6 1.7L11 16.1l-1.7-4.6-4.6-1.7 4.6-1.7z"/><path class="l" d="M11 3.5l1.7 4.6 4.6 1.7-4.6 1.7L11 16.1l-1.7-4.6-4.6-1.7 4.6-1.7zM18.5 14.5l.8 2 2 .8-2 .8-.8 2-.8-2-2-.8 2-.8z"/>',
  sparkle: '<path class="d" d="M10 3.5l1.8 5 5 1.8-5 1.8-1.8 5-1.8-5-5-1.8 5-1.8z"/><path class="l" d="M10 3.5l1.8 5 5 1.8-5 1.8-1.8 5-1.8-5-5-1.8 5-1.8zM18 14l.8 2.2L21 17l-2.2.8L18 20l-.8-2.2L15 17l2.2-.8z"/>',
  posting: '<circle class="d" cx="10.5" cy="10.5" r="6.5"/><circle class="l" cx="10.5" cy="10.5" r="6.5"/><path class="l" d="m15.4 15.4 4.6 4.6M8 9h5M8 12h3"/>',
  download: '<path class="d" d="M5 15v2.5A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5V15z"/><path class="l" d="M12 4v10.5M7.8 10.5 12 14.7l4.2-4.2M5 15v2.5A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5V15"/>',
  send: '<path class="d" d="M20.5 3.5 3.5 10.6l6.8 3.1 3.1 6.8z"/><path class="l" d="M20.5 3.5 3.5 10.6l6.8 3.1 3.1 6.8zM20.5 3.5l-10.2 10.2"/>',
  users: '<circle class="d" cx="9" cy="8.5" r="3.6"/><path class="l" d="M3.5 19.5a5.5 5.5 0 0 1 11 0M15.5 5a3.6 3.6 0 0 1 0 7M17.5 14.2a5.5 5.5 0 0 1 3 5.3"/><circle class="l" cx="9" cy="8.5" r="3.6"/>',
  trophy: '<path class="d" d="M7 4h10v5a5 5 0 0 1-10 0z"/><path class="l" d="M7 4h10v5a5 5 0 0 1-10 0zM7 6H4.5v1.5A3 3 0 0 0 7.5 10.5M17 6h2.5v1.5a3 3 0 0 1-3 3M12 14v3.5M8.5 20.5h7M9.5 17.5h5v3h-5z"/>',
  gauge: '<path class="d" d="M3.5 16a8.5 8.5 0 1 1 17 0z"/><path class="l" d="M3.5 16a8.5 8.5 0 1 1 17 0M12 16l3.5-4.5M7 11.5l-1-.8M12 9V7.8M17 11.5l1-.8"/><circle class="l f" cx="12" cy="16" r="1.4"/>',
  inbox: '<path class="d" d="M3.5 13.5h5l1.5 2.5h4l1.5-2.5h5V18a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2z"/><path class="l" d="M3.5 13.5 6 5.5A2 2 0 0 1 7.9 4h8.2A2 2 0 0 1 18 5.5l2.5 8V18a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2zM3.5 13.5h5l1.5 2.5h4l1.5-2.5h5"/>',
  copy: '<rect class="d" x="8" y="8" width="12" height="12" rx="3"/><rect class="l" x="8" y="8" width="12" height="12" rx="3"/><path class="l" d="M16 8V6.5A2.5 2.5 0 0 0 13.5 4h-7A2.5 2.5 0 0 0 4 6.5v7A2.5 2.5 0 0 0 6.5 16H8"/>',
  shield: '<path class="d" d="M12 3.5 5 6v5.5c0 4.2 3 7.6 7 9 4-1.4 7-4.8 7-9V6z"/><path class="l" d="M12 3.5 5 6v5.5c0 4.2 3 7.6 7 9 4-1.4 7-4.8 7-9V6zM9 12l2.2 2.2L15.5 10"/>',
  key: '<circle class="d" cx="8" cy="15" r="4.5"/><circle class="l" cx="8" cy="15" r="4.5"/><path class="l" d="m11.2 11.8 8.3-8.3M16.5 6.5l2.5 2.5M14 9l2 2"/>',
  upload: '<path class="d" d="M5 15v2.5A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5V15z"/><path class="l" d="M12 15V4.5M7.8 8.7 12 4.5l4.2 4.2M5 15v2.5A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5V15"/>',
  undo: '<path class="l" d="M9 14 4.5 9.5 9 5M4.5 9.5h9a5.5 5.5 0 0 1 0 11H11"/>',
  palette: '<path class="d" d="M12 3.5a8.5 8.5 0 0 0 0 17c1.2 0 1.8-.8 1.8-1.7 0-1-.8-1.4-.8-2.4 0-1 .8-1.7 1.8-1.7h2A3.7 3.7 0 0 0 20.5 11C20.5 6.8 16.7 3.5 12 3.5z"/><path class="l" d="M12 3.5a8.5 8.5 0 0 0 0 17c1.2 0 1.8-.8 1.8-1.7 0-1-.8-1.4-.8-2.4 0-1 .8-1.7 1.8-1.7h2A3.7 3.7 0 0 0 20.5 11C20.5 6.8 16.7 3.5 12 3.5z"/><circle class="l f" cx="7.8" cy="11" r="1.1"/><circle class="l f" cx="10.5" cy="7.3" r="1.1"/><circle class="l f" cx="15" cy="7.6" r="1.1"/>',
  database: '<path class="d" d="M5 6.5v11c0 1.7 3.1 3 7 3s7-1.3 7-3v-11z"/><ellipse class="l" cx="12" cy="6.5" rx="7" ry="3"/><path class="l" d="M5 6.5v11c0 1.7 3.1 3 7 3s7-1.3 7-3v-11M5 12c0 1.7 3.1 3 7 3s7-1.3 7-3"/>',
  wand: '<path class="d" d="m14.5 5.5 4 4L8 20l-4-4z"/><path class="l" d="m14.5 5.5 4 4L8 20l-4-4zM12 8l4 4M19 3v3M17.5 4.5h3M20 13v2M19 14h2"/>'
};
const NAV_ICON = { new: "new", apps: "apps", replies: "replies", history: "history", work: "work", master: "master", settings: "settings" };
function icon(name, size) {
  const ns = "http://www.w3.org/2000/svg", s = document.createElementNS(ns, "svg");
  s.setAttribute("viewBox", "0 0 24 24"); s.setAttribute("width", size || 18); s.setAttribute("height", size || 18); s.setAttribute("aria-hidden", "true"); s.setAttribute("class", "ico");
  s.innerHTML = ICONS[NAV_ICON[name] || name] || "";
  return s;
}
const ibtn = (name, label) => [icon(name, 16), h("span", { text: label })];
function emptyArt(name) { return h("div", { class: "empty-art" }, icon(name, 34)); }
function statsStrip() {
  const n = st => S.jobs.filter(j => (j.status || "saved") === st).length;
  const scores = S.jobs.map(jobScore).filter(x => x != null);
  const avg = scores.length ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) : null;
  const waiting = S.jobs.filter(j => { const r = j.replies || []; return r.length && r[r.length - 1].from !== "me"; }).length;
  const card = (label, val, cls, go, ic) => h(go ? "button" : "div", { class: "stat " + (cls || ""), onclick: go || null }, h("div", { class: "stat-top" }, h("div", { class: "stat-v", text: val }), h("span", { class: "stat-ic" }, icon(ic, 20))), h("div", { class: "stat-l", text: label }));
  return h("div", { class: "stats" },
    card("Applications", String(S.jobs.length), "", () => { S.ui.filter = "all"; renderView(); }, "apps"),
    card("Applied", String(n("applied")), "st-a", () => { S.ui.filter = "applied"; renderView(); }, "send"),
    card("Interviews", String(n("interview")), "st-i", () => { S.ui.filter = "interview"; renderView(); }, "users"),
    card("Offers", String(n("offer")), "st-o", () => { S.ui.filter = "offer"; renderView(); }, "trophy"),
    card("Replies waiting", String(waiting), waiting ? "st-w" : "", () => { location.hash = "replies"; }, "inbox"),
    card("Average CV match", avg == null ? "–" : avg + "%", avg == null ? "" : "sc-" + scoreClass(avg), null, "gauge"));
}
function steps(active) {
  const L = ["Paste the job posting", "Claude writes CV, letter and fit check", "Review, improve, download", "Track replies"];
  return h("ol", { class: "steps" }, L.map((t, i) => h("li", { class: i < active ? "done" : i === active ? "now" : "" }, h("span", { class: "step-n", text: i < active ? "✓" : String(i + 1) }), h("span", { text: t }))));
}

