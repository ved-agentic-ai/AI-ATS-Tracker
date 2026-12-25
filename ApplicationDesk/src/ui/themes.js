// =====================================================================
// Themes (app colours only — CV and letter PDFs keep their own design)
// =====================================================================
const THEMES = [
  { id: "nordic", name: "Nordic", note: "Follows light or dark mode", sw: ["#EEF1F3", "#2E3A4F", "#4A9B9C"] },
  { id: "ocean", name: "Ocean", note: "Light · blue", sw: ["#EEF5FB", "#0A3D6E", "#1E88E5"] },
  { id: "sakura", name: "Sakura", note: "Light · rose", sw: ["#FBF4F6", "#7A2148", "#E05A8A"] },
  { id: "sunset", name: "Sunset", note: "Light · warm orange", sw: ["#FFF6EF", "#7C2D12", "#F97316"] },
  { id: "aurora", name: "Aurora", note: "Dark · northern lights", sw: ["#0B1622", "#3B5BA9", "#42D3A6"] },
  { id: "midnight", name: "Midnight", note: "Dark · violet", sw: ["#0E0C1A", "#6D4AE0", "#A78BFA"] },
  { id: "graphite", name: "Graphite", note: "Dark · neutral with gold", sw: ["#121315", "#3A3F46", "#F2B544"] }
];
const THEME_KEY = "application-desk-theme";
function applyTheme(id, save) {
  if (!THEMES.some(t => t.id === id)) id = "nordic";
  if (id === "nordic") delete document.documentElement.dataset.skin; else document.documentElement.dataset.skin = id;
  try { localStorage.setItem(THEME_KEY, id); } catch (e) {}
  if (save && S.prefs.theme !== id) { S.prefs.theme = id; savePrefs(); }
}
try { applyTheme(localStorage.getItem(THEME_KEY) || "nordic"); } catch (e) {}
const currentTheme = () => document.documentElement.dataset.skin || "nordic";

// Illustrated theme icons: white glyph on the theme's own gradient tile
const THEME_GLYPH = {
  nordic: '<circle cx="17" cy="6.8" r="1.8" fill="#fff" opacity=".9"/><path d="M2.5 19 8.6 9.6l3.6 5.2 2.4-3.2L21.5 19z" fill="#fff"/><path d="m8.6 9.6 1.7 2.5-1 .9-.7-1-1.2 1.4-.8-.7z" fill="#fff" opacity=".55"/>',
  ocean: '<path d="M3 8.5c1.6 0 2.2-1.4 4.5-1.4s2.9 1.4 4.5 1.4 2.2-1.4 4.5-1.4 2.9 1.4 4.5 1.4M3 13c1.6 0 2.2-1.4 4.5-1.4S10.4 13 12 13s2.2-1.4 4.5-1.4S19.4 13 21 13M5 17.5c1.3 0 1.9-1.2 3.7-1.2s2.4 1.2 3.3 1.2 1.6-1.2 3.4-1.2 2.3 1.2 3.6 1.2" fill="none" stroke="#fff" stroke-width="1.9" stroke-linecap="round"/>',
  sakura: '<g fill="#fff"><ellipse cx="12" cy="6.9" rx="2.7" ry="3.7"/><ellipse cx="12" cy="6.9" rx="2.7" ry="3.7" transform="rotate(72 12 12)"/><ellipse cx="12" cy="6.9" rx="2.7" ry="3.7" transform="rotate(144 12 12)"/><ellipse cx="12" cy="6.9" rx="2.7" ry="3.7" transform="rotate(216 12 12)"/><ellipse cx="12" cy="6.9" rx="2.7" ry="3.7" transform="rotate(288 12 12)"/></g><circle cx="12" cy="12" r="2.1" fill="#F7C6D6"/><circle cx="12" cy="12" r=".9" fill="#B8336A"/>',
  sunset: '<path d="M6.3 15a5.7 5.7 0 0 1 11.4 0z" fill="#fff"/><path d="M12 4.6v2M6.2 7.2l1.4 1.4M17.8 7.2l-1.4 1.4M3.6 11.6h2M18.4 11.6h2M3.5 15h17M7 18h10M9.5 21h5" fill="none" stroke="#fff" stroke-width="1.8" stroke-linecap="round"/>',
  aurora: '<path d="M3 16c2.5-5 5-7.5 8-4.5s5.5.5 10-6" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round"/><path d="M3 20c3-3.5 5.5-4.5 8.5-2.5s5.5.5 9.5-3.5" fill="none" stroke="#fff" stroke-width="1.6" stroke-linecap="round" opacity=".65"/><circle cx="6" cy="6" r="1" fill="#fff"/><circle cx="10.5" cy="4" r=".7" fill="#fff" opacity=".8"/><circle cx="15" cy="9" r=".6" fill="#fff" opacity=".7"/>',
  midnight: '<path d="M15.2 3.6a8.2 8.2 0 1 0 5.3 13.9 7.4 7.4 0 0 1-5.3-13.9z" fill="#fff"/><path d="m18.6 4.2.6 1.6 1.6.6-1.6.6-.6 1.6-.6-1.6-1.6-.6 1.6-.6z" fill="#fff"/><circle cx="21" cy="11" r=".7" fill="#fff" opacity=".8"/>',
  graphite: '<path d="M7.2 4.5h9.6l4.2 5.3L12 20.2 3 9.8z" fill="#fff"/><path d="M3 9.8h18M9.4 4.5 12 20.2l2.6-15.7M7.2 4.5l2.2 5.3M16.8 4.5l-2.2 5.3" fill="none" stroke="#3A3F46" stroke-width="1" stroke-linejoin="round" opacity=".45"/>'
};
function themeIcon(t, size) {
  size = size || 30;
  const sp = h("span", { class: "tico", "aria-hidden": "true", style: `width:${size}px;height:${size}px;background:linear-gradient(140deg, ${t.sw[2]}, ${t.sw[1]})` });
  const ns = "http://www.w3.org/2000/svg", s = document.createElementNS(ns, "svg");
  s.setAttribute("viewBox", "0 0 24 24"); s.setAttribute("width", Math.round(size * 0.62)); s.setAttribute("height", Math.round(size * 0.62));
  s.innerHTML = THEME_GLYPH[t.id] || "";
  sp.append(s); return sp;
}
function themeSwatch(t) {
  return h("span", { class: "tsw", "aria-hidden": "true", style: `background:${t.sw[0]}` }, h("span", { style: `background:${t.sw[1]}` }), h("span", { style: `background:${t.sw[2]}` }));
}
function themePanel() {
  const cur = currentTheme();
  return h("div", { class: "panel stack" },
    h("h2", { class: "h-ic", style: "margin:0" }, icon("palette", 20), "Appearance"),
    h("p", { class: "muted small", style: "margin:0", text: "Pick a theme for the app. Your CV and cover letter PDFs keep their own professional design." }),
    h("div", { class: "theme-grid", role: "radiogroup", "aria-label": "Theme" }, THEMES.map(t => h("button", { class: "theme-card", role: "radio", "aria-checked": String(cur === t.id), onclick: () => { applyTheme(t.id, true); render(); } },
      h("span", { class: "tprev", style: `background:${t.sw[0]}` },
        h("span", { class: "tp-side", style: `background:${t.sw[1]}` }),
        h("span", { class: "tp-body" }, h("span", { class: "tp-bar", style: `background:${t.sw[2]}` }), h("span", { class: "tp-line" }), h("span", { class: "tp-line s" }))),
      h("span", { class: "tname" }, themeIcon(t, 24), h("span", { text: t.name })), h("span", { class: "tnote", text: t.note })))));
}
function themeQuick() {
  const open = S.ui.themeOpen, cur = currentTheme();
  return h("div", { class: "tq" },
    h("button", { class: "tq-btn", "aria-label": "Change theme", "aria-expanded": String(!!open), title: "Theme", onclick: e => { e.stopPropagation(); S.ui.themeOpen = !open; renderRail(); } }, icon("palette", 18)),
    open ? h("div", { class: "tq-pop", role: "menu" }, THEMES.map(t => h("button", { role: "menuitemradio", "aria-checked": String(cur === t.id), onclick: e => { e.stopPropagation(); applyTheme(t.id, true); S.ui.themeOpen = false; render(); } }, themeIcon(t, 26), h("span", { class: "tq-n" }, h("strong", { text: t.name }), h("span", { text: t.note }))))) : null);
}
document.addEventListener("click", e => { if (S.ui.themeOpen && !e.target.closest(".tq")) { S.ui.themeOpen = false; renderRail(); } });
// Top bar with quick theme switcher
const VIEW_TITLES = { new: ["new", "New application"], apps: ["apps", "Applications"], app: ["apps", "Application"], replies: ["replies", "Replies"], history: ["history", "Ask your history"], work: ["work", "My work and projects"], master: ["master", "Master CV and letter"], settings: ["settings", "Settings"] };
function topBar() {
  const cur = currentTheme(), t = THEMES.find(x => x.id === cur) || THEMES[0];
  const [ic, title] = VIEW_TITLES[S.view] || VIEW_TITLES.new;
  const j = S.view === "app" ? activeJob() : null;
  return h("header", { class: "topbar" },
    h("div", { class: "tb-crumb" },
      h("span", { class: "tb-ic" }, icon(ic, 16)),
      h("span", { class: "tb-title", text: title }),
      j ? [h("span", { class: "tb-sep", "aria-hidden": "true", text: "/" }), h("span", { class: "tb-sub", text: [j.company, j.role].filter(Boolean).join(" · ") || "Untitled" })] : null),
    h("div", { class: "tb-right" }, storageChip(),
    h("div", { class: "tb-themes", role: "radiogroup", "aria-label": "Theme" },
      h("span", { class: "tb-tlabel" }, icon("palette", 15), h("span", { class: "tb-tname", text: t.name })),
      h("div", { class: "tb-dots" }, THEMES.map(x => h("button", { class: "tb-tile", role: "radio", "aria-checked": String(cur === x.id), "aria-label": x.name + " theme", "data-name": x.name,
        onclick: () => { applyTheme(x.id, true); render(); } }, themeIcon(x, 28)))))));
}

